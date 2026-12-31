package dev.neonlyrics.lyrics;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.compat.Compat;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.config.Storage;
import dev.neonlyrics.hud.Cover;
import dev.neonlyrics.hud.CoverChoice;
import dev.neonlyrics.hud.Island;
import dev.neonlyrics.sky.SkyPreset;
import dev.neonlyrics.util.Fx;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;

public final class SpotifyClient {
   public static final int PORT = 8789;
   public static final String REDIRECT = "http://127.0.0.1:8789/callback";
   public static final String DASHBOARD = "https://developer.spotify.com/dashboard";
   private static final String SCOPES = "user-read-currently-playing user-read-playback-state user-modify-playback-state playlist-read-private playlist-read-collaborative";
   private static Tokens tokens = new Tokens();
   private static volatile Status status;
   private static volatile String lastError;
   private static volatile NowPlaying now;
   private static final ArrayDeque<Played> HISTORY;
   private static volatile long backoffUntil;
   private static String coverKey;
   private static ScheduledExecutorService exec;
   private static volatile ServerSocket loginServer;
   private static long demoStart;
   private static List<NowPlaying.Line> demoLines;

   private SpotifyClient() {
   }

   private static synchronized void remember(String title, String artist) {
      if (title != null && !title.isBlank()) {
         Played first = (Played)HISTORY.peekFirst();
         if (first == null || !first.title().equals(title) || !first.artist().equals(String.valueOf(artist))) {
            HISTORY.addFirst(new Played(title, String.valueOf(artist), System.currentTimeMillis()));

            while(HISTORY.size() > 12) {
               HISTORY.removeLast();
            }

         }
      }
   }

   private static void coverFallback(String title, String artist) {
      long songAt = System.currentTimeMillis();
      if (exec != null) {
         exec.schedule(() -> {
            try {
               if (Cover.loadedAt() >= songAt) {
                  return;
               }

               NowPlaying cur = now;
               if (cur.title == null || !cur.title.equals(title)) {
                  return;
               }

               String clean = title.replaceAll("\\s*[\\(\\[](feat|ft|with)[^\\)\\]]*[\\)\\]]", "").trim();
               String term = URLEncoder.encode(artist + " " + clean, StandardCharsets.UTF_8);
               Http.Response r = Http.get("https://itunes.apple.com/search?media=music&entity=song&limit=1&term=" + term, Map.of());
               if (r.code() != 200) {
                  return;
               }

               JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
               JsonArray res = o.getAsJsonArray("results");
               if (res == null || res.isEmpty()) {
                  return;
               }

               JsonObject first = res.get(0).getAsJsonObject();
               if (!first.has("artworkUrl100")) {
                  return;
               }

               String url = first.get("artworkUrl100").getAsString().replace("100x100bb", "600x600bb");
               if (Cover.loadedAt() >= songAt) {
                  return;
               }

               Cover.load(Http.getBytes(url));
            } catch (Throwable var12) {
            }

         }, 2500L, TimeUnit.MILLISECONDS);
      }
   }

   public static synchronized void clearHistory() { HISTORY.clear(); }

   public static synchronized List<Played> history() {
      return new ArrayList(HISTORY);
   }

   public static void init() {
      tokens = (Tokens)Storage.load("spotify.json", Tokens.class, Tokens::new);
      status = tokens.refresh != null && !tokens.refresh.isBlank() ? SpotifyClient.Status.CONNECTED : SpotifyClient.Status.DISCONNECTED;
      exec = Executors.newSingleThreadScheduledExecutor((r) -> {
         Thread t = new Thread(r, "NeonLyrics-Spotify");
         t.setDaemon(true);
         return t;
      });
      exec.scheduleWithFixedDelay(SpotifyClient::poll, 2L, 2L, TimeUnit.SECONDS);
      Runtime.getRuntime().addShutdownHook(new Thread(LocalMedia::stop, "NeonLyrics-MediaStop"));
   }

   public static Status status() {
      return NeonLyrics.cfg().spotifyClientId.isBlank() && status != SpotifyClient.Status.CONNECTED ? SpotifyClient.Status.NOT_CONFIGURED : status;
   }

   public static String lastError() {
      return lastError;
   }

   public static NowPlaying now() {
      if (NeonLyrics.cfg().demoLyrics) {
         return demo();
      } else {
         NowPlaying var0 = now;
         if (var0 != null && (var0.playing || (var0.hasTrack() && RadioModBridge.now()==null))) {
            return var0;
         } else {
            NowPlaying var10000 = RadioModBridge.now();
            NowPlaying var1;
            if (var10000 != null) {
               var1 = var10000;
            } else {
               var1 = LocalMedia.WINDOWS ? SystemMediaClient.now() : null;
            }

            return var1 != null ? var1 : var0;
         }
      }
   }

   private static NowPlaying demo() {
      if (demoLines == null) {
         demoLines = LyricsProvider.demo();
      }

      long len = ((NowPlaying.Line)demoLines.get(demoLines.size() - 1)).timeMs() + 1500L;
      if (demoStart == 0L) {
         demoStart = System.currentTimeMillis();
      }

      long p = (System.currentTimeMillis() - demoStart) % len;
      return new NowPlaying("demo", "Neon Nights (Demo)", "SpotifyCraft", len, true, p, System.currentTimeMillis(), demoLines, NowPlaying.LyricsState.SYNCED);
   }

   public static void restartDemo() {
      demoStart = System.currentTimeMillis();
   }

   public static void login() {
      String clientId = NeonLyrics.cfg().spotifyClientId.trim();
      if (clientId.isEmpty()) {
         Fx.error(Fx.t("neonlyrics.spotify.needid"));
      } else {
         closeLoginServer();

         try {
            byte[] rnd = new byte[48];
            (new SecureRandom()).nextBytes(rnd);
            String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(rnd);
            String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            byte[] st = new byte[12];
            (new SecureRandom()).nextBytes(st);
            String state = Base64.getUrlEncoder().withoutPadding().encodeToString(st);
            ServerSocket ss = new ServerSocket(8789, 4, InetAddress.getByName("127.0.0.1"));
            ss.setSoTimeout(180000);
            loginServer = ss;
            status = SpotifyClient.Status.WAITING_LOGIN;
            String url = "https://accounts.spotify.com/authorize?response_type=code&client_id=" + LyricsProvider.enc(clientId) + "&scope=" + LyricsProvider.enc("user-read-currently-playing user-read-playback-state user-modify-playback-state playlist-read-private playlist-read-collaborative") + "&redirect_uri=" + LyricsProvider.enc("http://127.0.0.1:8789/callback") + "&code_challenge_method=S256&code_challenge=" + challenge + "&state=" + state;
            Compat.openUri(url);
            Thread t = new Thread(() -> waitForCallback(ss, clientId, verifier, state), "NeonLyrics-SpotifyLogin");
            t.setDaemon(true);
            t.start();
         } catch (Exception e) {
            fail(e);
         }

      }
   }

   private static void waitForCallback(ServerSocket ss, String clientId, String verifier, String state) {
      try {
         ServerSocket var4 = ss;

         try {
            while(true) {
               Socket s = ss.accept();

               label176: {
                  try {
                     s.setSoTimeout(5000);
                     BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                     String first = in.readLine();
                     if (first != null && first.startsWith("GET /callback")) {
                        String path = first.split(" ")[1];
                        Map<String, String> q = query(path.contains("?") ? path.substring(path.indexOf(63) + 1) : "");
                        if (q.containsKey("error") || !state.equals(q.get("state")) || !q.containsKey("code")) {
                           respond(s, 400, page(false));
                           throw new IllegalStateException("Spotify: " + (String)q.getOrDefault("error", "ungueltige Antwort"));
                        }

                        respond(s, 200, page(true));
                        exchange(clientId, verifier, (String)q.get("code"));
                        break label176;
                     }

                     respond(s, 404, "Not found");
                  } catch (Throwable var20) {
                     if (s != null) {
                        try {
                           s.close();
                        } catch (Throwable var19) {
                           var20.addSuppressed(var19);
                        }
                     }

                     throw var20;
                  }

                  if (s != null) {
                     s.close();
                  }
                  continue;
               }

               if (s != null) {
                  s.close();
               }
               break;
            }
         } catch (Throwable var21) {
            if (ss != null) {
               try {
                  var4.close();
               } catch (Throwable var18) {
                  var21.addSuppressed(var18);
               }
            }

            throw var21;
         }

         if (ss != null) {
            ss.close();
         }
      } catch (SocketTimeoutException var22) {
         status = SpotifyClient.Status.DISCONNECTED;
         return;
      } catch (Exception e) {
         if (status == SpotifyClient.Status.WAITING_LOGIN) {
            fail(e);
         }

         return;
      } finally {
         loginServer = null;
      }

   }

   private static void exchange(String clientId, String verifier, String code) throws Exception {
      String var10000 = LyricsProvider.enc(code);
      String form = "grant_type=authorization_code&code=" + var10000 + "&redirect_uri=" + LyricsProvider.enc("http://127.0.0.1:8789/callback") + "&client_id=" + LyricsProvider.enc(clientId) + "&code_verifier=" + LyricsProvider.enc(verifier);
      Http.Response r = Http.postForm("https://accounts.spotify.com/api/token", Map.of(), form);
      if (r.code() != 200) {
         int var10002 = r.code();
         throw new IllegalStateException("Token " + var10002 + ": " + r.body());
      } else {
         readTokens(r.body());
         status = SpotifyClient.Status.CONNECTED;
         lastError = "";
         Minecraft.getInstance().execute(() -> {
            Island.notify(Fx.t("neonlyrics.spotify.connected"), true);
            Fx.sound(Fx.Sfx.WIN);
         });
      }
   }

   private static void readTokens(String json) {
      JsonObject o = JsonParser.parseString(json).getAsJsonObject();
      tokens.access = o.get("access_token").getAsString();
      if (o.has("refresh_token") && !o.get("refresh_token").isJsonNull()) {
         tokens.refresh = o.get("refresh_token").getAsString();
      }

      tokens.expiresAt = System.currentTimeMillis() + (o.has("expires_in") ? o.get("expires_in").getAsLong() : 3600L) * 1000L - 30000L;
      Storage.save("spotify.json", tokens);
   }

   private static boolean refresh() {
      String clientId = NeonLyrics.cfg().spotifyClientId.trim();
      if (tokens.refresh != null && !tokens.refresh.isBlank() && !clientId.isEmpty()) {
         try {
            String var10000 = LyricsProvider.enc(tokens.refresh);
            String form = "grant_type=refresh_token&refresh_token=" + var10000 + "&client_id=" + LyricsProvider.enc(clientId);
            Http.Response r = Http.postForm("https://accounts.spotify.com/api/token", Map.of(), form);
            if (r.code() != 200) {
               if (r.code() == 400) {
                  logout();
               }

               lastError = "Refresh " + r.code();
               return false;
            } else {
               readTokens(r.body());
               return true;
            }
         } catch (Exception e) {
            lastError = String.valueOf(e.getMessage());
            return false;
         }
      } else {
         return false;
      }
   }

   static void libraryJob(Runnable job) { exec.execute(job); }

   static Map<String,String> libraryAuth() throws Exception {
      if (autoMode() || status != Status.CONNECTED) return null;
      if (System.currentTimeMillis() > tokens.expiresAt && !refresh()) return null;
      return Map.of("Authorization", "Bearer " + tokens.access);
   }

   public static void logout() {
      Library.reset();
      tokens = new Tokens();
      Storage.save("spotify.json", tokens);
      now = NowPlaying.EMPTY;
      status = SpotifyClient.Status.DISCONNECTED;
   }

   private static void closeLoginServer() {
      ServerSocket s = loginServer;
      if (s != null) {
         try {
            s.close();
         } catch (Exception ignored) {}
      }

   }

   private static void poll() {
      try {
         if (NeonLyrics.cfg().demoLyrics) {
            return;
         }

         if (autoMode()) {
            LocalMedia.ensureRunning();
            return;
         }

         LocalMedia.stop();
         if (status != SpotifyClient.Status.CONNECTED) {
            return;
         }

         if (System.currentTimeMillis() < backoffUntil) {
            return;
         }

         if (Minecraft.getInstance().level == null) {
            return;
         }

         if (System.currentTimeMillis() > tokens.expiresAt && !refresh()) {
            return;
         }

         long pollAt = System.nanoTime();
         Http.Response var0 = Http.get("https://api.spotify.com/v1/me/player/currently-playing", Map.of("Authorization", "Bearer " + tokens.access));
         if (var0.code() == 401) {
            if (refresh()) {
               poll();
            }

            return;
         }

         if (var0.code() == 429) {
            backoffUntil = System.currentTimeMillis() + 15000L;
            return;
         }

         if (var0.code() == 204 || var0.body().isBlank()) {
            now = NowPlaying.EMPTY;
            return;
         }

         if (var0.code() != 200) {
            lastError = "Spotify " + var0.code();
            return;
         }

         JsonObject var1 = JsonParser.parseString(var0.body()).getAsJsonObject();
         if (!var1.has("item") || var1.get("item").isJsonNull()) {
            now = NowPlaying.EMPTY;
            return;
         }

         JsonObject var2 = var1.getAsJsonObject("item");
         String var3 = var2.has("id") && !var2.get("id").isJsonNull() ? var2.get("id").getAsString() : var2.get("name").getAsString();
         String var4 = var2.get("name").getAsString();
         StringBuilder var5 = new StringBuilder();
         if (var2.has("artists")) {
            JsonArray var6 = var2.getAsJsonArray("artists");

            for(int var7 = 0; var7 < var6.size(); ++var7) {
               if (var7 > 0) {
                  var5.append(", ");
               }

               var5.append(var6.get(var7).getAsJsonObject().get("name").getAsString());
            }
         }

         String var16 = var5.toString().split(", ")[0];
         String var17 = var2.has("album") ? var2.getAsJsonObject("album").get("name").getAsString() : "";
         long var8 = var2.has("duration_ms") ? var2.get("duration_ms").getAsLong() : 0L;
         long var10 = var1.has("progress_ms") && !var1.get("progress_ms").isJsonNull() ? var1.get("progress_ms").getAsLong() : 0L;
         boolean var12 = var1.has("is_playing") && var1.get("is_playing").getAsBoolean();
         if(var12) var10+=Math.clamp((System.nanoTime()-pollAt)/2000000L,0L,500L);
         publish(var3, var4, var5.toString(), var16, var17, var8, var10, var12);
         if (!var3.equals(coverKey)) {
            coverKey = var3;
            String var13 = null;
            if (var2.has("album") && var2.getAsJsonObject("album").has("images")) {
               JsonArray var14 = var2.getAsJsonObject("album").getAsJsonArray("images");
               if (!var14.isEmpty()) {
                  var13 = var14.get(CoverChoice.best(var14) - 1).getAsJsonObject().get("url").getAsString();
               }
            }

            if (var13 == null) {
               Cover.clear();
            } else {
               final String coverUrl = var13;
               exec.execute(() -> {
                  try {
                     Cover.load(Http.getBytes(coverUrl));
                  } catch (Exception ignored) {}

               });
            }
         }
      } catch (Exception var15) {
         lastError = String.valueOf(var15.getMessage());
      }

   }

   static synchronized void publish(String id, String title, String artists, String firstArtist, String album, long duration, long progress, boolean playing) {
      NowPlaying prev = now;
      boolean changed = !id.equals(prev.trackId);
      if (!changed && playing && prev.playing) {
         long predicted = prev.progressNow(0);
         long diff = progress - predicted;
         if (Math.abs(diff) < 350L) {
            progress = predicted + diff / 4L;
         }
      }

      List<NowPlaying.Line> lines = changed ? LyricsProvider.cached(id) : prev.lines;
      NowPlaying.LyricsState ls = changed ? (lines == null ? NowPlaying.LyricsState.LOADING : (lines.isEmpty() ? NowPlaying.LyricsState.NOT_FOUND : NowPlaying.LyricsState.SYNCED)) : prev.lyricsState;
      now = new NowPlaying(id, title, artists, duration, playing, progress, System.currentTimeMillis(), lines, ls);
      if (changed) {
         coverFallback(title, firstArtist);
         Minecraft.getInstance().execute(() -> {
            if (!NeonLyrics.cfg().titleCards) Island.notify("♪ " + title, true);
            remember(title, artists);
            Config cf = NeonLyrics.cfg();
            if (cf.skyShuffle && cf.sky >= 0) {
               SkyPreset.shuffle();
            }

         });
         long request=++lyricsGeneration;
         if(ls==NowPlaying.LyricsState.LOADING) lookup(request,id,title,firstArtist,album,duration,0);
      }
   }

   private static long lyricsGeneration;
   private static final java.util.concurrent.ScheduledExecutorService lyricsWorker =
       java.util.concurrent.Executors.newSingleThreadScheduledExecutor(job->{
           Thread t=new Thread(job,"SpotifyCraft-Lyrics"); t.setDaemon(true); return t;
       });

   private static void lookup(long generation,String id,String title,String artist,String album,long duration,int attempt) {
      lyricsWorker.schedule(()->{
         synchronized(SpotifyClient.class) {
            if(generation!=lyricsGeneration || !id.equals(now.trackId)) return;
         }
         List<NowPlaying.Line> found=null;
         boolean failed=false;
         try { found=LyricsProvider.fetch(id,title,artist,album,duration); }
         catch(Exception error){ failed=true; }
         synchronized(SpotifyClient.class) {
            if(generation!=lyricsGeneration || !id.equals(now.trackId)) return;
            if(found!=null) now=now.withLyrics(found,NowPlaying.LyricsState.SYNCED);
            else {
               now=now.withLyrics(null,failed?NowPlaying.LyricsState.ERROR:NowPlaying.LyricsState.NOT_FOUND);
               if(attempt==0) lookup(generation,id,now.title,now.artist,album,now.durationMs,1);
            }
         }
      },attempt==0?0:30,TimeUnit.SECONDS);
   }

   public static synchronized String pasteTimedLyrics(String data) {
      var song=now;
      if(!song.hasTrack() || NeonLyrics.cfg().demoLyrics) return "Play a song first";
      if(data==null || data.length()>65536) return "Use LRC text up to 64K characters";
      try {
         var lines=LyricsProvider.parse(data.replace("\ufeff","").strip());
         if(lines.isEmpty() || lines.stream().allMatch(line->line.text().isBlank())) return "Copy LRC text with timestamps";
         ++lyricsGeneration;
         now=song.withLyrics(List.copyOf(lines),NowPlaying.LyricsState.SYNCED);
         return "Applied "+lines.size()+" lines to this song";
      } catch(RuntimeException error) {return "Invalid LRC timestamps";}
   }

   public static synchronized boolean retryLyrics() {
      var song=now;
      if(!song.hasTrack() || NeonLyrics.cfg().demoLyrics || song.lyricsState==NowPlaying.LyricsState.LOADING) return false;
      LyricsProvider.forget(song.trackId);
      now=song.withLyrics(null,NowPlaying.LyricsState.LOADING);
      lookup(++lyricsGeneration,song.trackId,song.title,song.artist,"",song.durationMs,0);
      return true;
   }

   static synchronized void publishNothing() {
      lyricsGeneration++;
      now = NowPlaying.EMPTY;
   }

   public static void syncHere() {
      NowPlaying np = now();
      Config c = NeonLyrics.cfg();
      if (np.hasTrack() && !np.lines.isEmpty()) {
         long raw = np.progressNow(0);
         long cur = raw + (long)c.lyricsOffsetMs;
         long best = Long.MAX_VALUE;
         long bestT = 0L;

         for(NowPlaying.Line l : np.lines) {
            if (!l.text().isBlank()) {
               long d = Math.abs(l.timeMs() - cur);
               if (d < best) {
                  best = d;
                  bestT = l.timeMs();
               }
            }
         }

         c.lyricsOffsetMs = (int)Math.max(-5000L, Math.min(5000L, bestT - raw));
         NeonLyrics.saveConfig();
         Object[] var10001 = new Object[1];
         String var10004 = c.lyricsOffsetMs > 0 ? "+" : "";
         var10001[0] = var10004 + c.lyricsOffsetMs;
         Island.notify(Fx.t("neonlyrics.media.synced", var10001), true);
      } else {
         Island.notify(Fx.t("neonlyrics.media.nolyrics"), false);
      }
   }

   public static void control(Cmd cmd) {
      if (NeonLyrics.cfg().demoLyrics) {
         restartDemo();
      } else {
         String var10000;
         switch (cmd.ordinal()) {
            case 0 -> var10000 = Fx.t("neonlyrics.media.next");
            case 1 -> var10000 = Fx.t("neonlyrics.media.prev");
            case 2 -> var10000 = now.playing ? Fx.t("neonlyrics.media.pause") : Fx.t("neonlyrics.media.play");
            default -> throw new MatchException((String)null, (Throwable)null);
         }

         String label = var10000;
         Island.notify(label, true);
         if (autoMode()) {
            LocalMedia.command(cmd.name().toLowerCase(Locale.ROOT));
         } else {
            exec.execute(() -> {
               try {
                  if (status != SpotifyClient.Status.CONNECTED) {
                     return;
                  }

                  if (System.currentTimeMillis() > tokens.expiresAt && !refresh()) {
                     return;
                  }

                  Map<String, String> h = Map.of("Authorization", "Bearer " + tokens.access);
                  Http.Response response;
                  switch (cmd.ordinal()) {
                     case 0 -> response = Http.empty("POST", "https://api.spotify.com/v1/me/player/next", h);
                     case 1 -> response = Http.empty("POST", "https://api.spotify.com/v1/me/player/previous", h);
                     case 2 -> response = Http.empty("PUT", "https://api.spotify.com/v1/me/player/" + (now.playing ? "pause" : "play"), h);
                     default -> throw new MatchException((String)null, (Throwable)null);
                  }

                  Http.Response r = response;
                  if (r.code() == 401 || r.code() == 403) {
                     Minecraft.getInstance().execute(() -> Island.notify(Fx.t("neonlyrics.media.noperm"), false));
                  }

                  backoffUntil = 0L;
                  Thread.sleep(400L);
                  poll();
               } catch (Exception e) {
                  lastError = String.valueOf(e.getMessage());
               }

            });
         }
      }
   }

   public static boolean autoMode() {
      return NeonLyrics.cfg().spotifyMode == 0;
   }

   public static void setMode(int mode) {
      if (NeonLyrics.cfg().spotifyMode != mode) {
         Library.reset();
         NeonLyrics.cfg().spotifyMode = mode;
         NeonLyrics.saveConfig();
         now = NowPlaying.EMPTY;
         if (mode != 0) {
            LocalMedia.stop();
         }

      }
   }

   private static void fail(Exception e) {
      status = SpotifyClient.Status.ERROR;
      lastError = String.valueOf(e.getMessage());
      NeonLyrics.LOG.warn("Spotify-Login fehlgeschlagen", e);
      Minecraft.getInstance().execute(() -> Fx.error(Fx.t("neonlyrics.spotify.failed", lastError)));
   }

   private static Map<String, String> query(String q) {
      Map<String, String> m = new HashMap();

      for(String p : q.split("&")) {
         int i = p.indexOf(61);
         if (i > 0) {
            m.put(URLDecoder.decode(p.substring(0, i), StandardCharsets.UTF_8), URLDecoder.decode(p.substring(i + 1), StandardCharsets.UTF_8));
         }
      }

      return m;
   }

   private static void respond(Socket s, int code, String html) throws Exception {
      byte[] b = html.getBytes(StandardCharsets.UTF_8);
      OutputStream out = s.getOutputStream();
      out.write(("HTTP/1.1 " + code + " OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + b.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
      out.write(b);
      out.flush();
   }

   private static String page(boolean ok) {
      return "<!doctype html><meta charset=utf-8><title>SpotifyCraft</title><body style=\"margin:0;height:100vh;display:grid;place-items:center;background:#08120e;color:#e3f6ec;font-family:system-ui,sans-serif\"><div style=\"text-align:center\"><div style=\"font-size:20px;font-weight:600\">" + (ok ? "Spotify ist verbunden" : "Verbindung fehlgeschlagen") + "</div><div style=\"margin-top:8px;color:#86ac9b\">" + (ok ? "Du kannst dieses Fenster schliessen und zurueck ins Spiel." : "Versuche es im Spiel noch einmal.") + "</div></div></body>";
   }

   static {
      status = SpotifyClient.Status.DISCONNECTED;
      lastError = "";
      now = NowPlaying.EMPTY;
      HISTORY = new ArrayDeque();
      backoffUntil = 0L;
      coverKey = "";
      demoStart = 0L;
   }

   private static void radioApi(Cmd cmd) {
      try {
         if (status != SpotifyClient.Status.CONNECTED) {
            return;
         }

         if (System.currentTimeMillis() > tokens.expiresAt && !refresh()) {
            return;
         }

         Map<String, String> h = Map.of("Authorization", "Bearer " + tokens.access);
         Http.Response var10000;
         switch (cmd.ordinal()) {
            case 0:
               var10000 = Http.empty("POST", "https://api.spotify.com/v1/me/player/next", h);
               break;
            case 1:
               var10000 = Http.empty("POST", "https://api.spotify.com/v1/me/player/previous", h);
               break;
            case 2:
               NowPlaying var10001 = now;
               var10000 = Http.empty("PUT", "https://api.spotify.com/v1/me/player/" + (true ? "pause" : "play"), h);
               break;
            default:
               throw new MatchException((String)null, (Throwable)null);
         }

         Http.Response r = var10000;
         if (r.code() == 401 || r.code() == 403) {
            Minecraft.getInstance().execute(() -> Island.notify(Fx.t("neonlyrics.media.noperm"), false));
         }

         backoffUntil = 0L;
         Thread.sleep(400L);
         poll();
      } catch (Exception e) {
         lastError = String.valueOf(e.getMessage());
      }

   }

   public static void pauseForRadio() {
      if (autoMode()) {
         LocalMedia.command("spotifypause");
      } else {
         if (exec != null && !exec.isShutdown()) {
            exec.execute(() -> radioApi(SpotifyClient.Cmd.PLAYPAUSE));
         }

      }
   }

   public static enum Status {
      NOT_CONFIGURED,
      DISCONNECTED,
      WAITING_LOGIN,
      CONNECTED,
      ERROR;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{NOT_CONFIGURED, DISCONNECTED, WAITING_LOGIN, CONNECTED, ERROR};
      }
   }

   private static final class Tokens {
      String access = "";
      String refresh = "";
      long expiresAt;
   }

   public static record Played(String title, String artist, long at) {
   }

   public static enum Cmd {
      NEXT,
      PREVIOUS,
      PLAYPAUSE;

      // $FF: synthetic method
      private static Cmd[] $values() {
         return new Cmd[]{NEXT, PREVIOUS, PLAYPAUSE};
      }
   }
}
