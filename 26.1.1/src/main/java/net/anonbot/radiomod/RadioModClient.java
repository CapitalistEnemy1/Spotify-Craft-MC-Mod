package net.anonbot.radiomod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.neonlyrics.lyrics.SpotifyClient;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class RadioModClient implements ClientModInitializer {
   private static RadioModClient INSTANCE;
   private static KeyMapping toggleRadioKey;
   private static final ExecutorService RADIO_EXECUTOR = Executors.newCachedThreadPool((r) -> {
      Thread t = new Thread(r, "RadioMod-Worker");
      t.setDaemon(true);
      return t;
   });
   public static final HttpClient HTTP_CLIENT;
   private RadioPlayer currentPlayer = null;
   private float globalVolume = 0.5F;
   private boolean showToast = true;
   private boolean showActionBar = true;
   private int toastDuration = 5;
   private int toastSize = 1;
   private boolean autoReconnect = true;
   private final LinkedList<String> songHistory = new LinkedList();
   private static final int MAX_HISTORY = 20;
   private final List<String> blacklist = new ArrayList();
   private String currentStationName = "";
   private String currentStationUrl = "";
   private String currentStationFavicon = "";
   private String lastSongName = "";
   private volatile String currentArtworkUrl = null;
   private int tickCounter = 0;
   public static final Identifier FALLBACK_ICON;
   private static final Map<String, Optional<Identifier>> iconCache;
   private static final Set<String> downloadingIcons;
   private static final Map<String, Integer> iconFailures;
   private static final Map<String, Long> iconFailureTime;
   private static final int MAX_ICON_RETRIES = 3;
   private static final long COOLDOWN_RETRY_MS = 60000L;
   private static final long COOLDOWN_MAXED_MS = 300000L;
   private final List<FavoriteStation> favorites = new ArrayList();

   public static String t(String pl, String en) {
      if (Minecraft.getInstance() != null && Minecraft.getInstance().options != null) {
         return Minecraft.getInstance().options.languageCode.equals("pl_pl") ? pl : en;
      } else {
         return en;
      }
   }

   public static Component tc(String pl, String en) {
      return Component.literal(t(pl, en));
   }

   public static Identifier getIcon(String urlStr) {
      if (urlStr != null && !urlStr.isEmpty()) {
         if (!urlStr.startsWith("http://") && !urlStr.startsWith("https://")) {
            return null;
         } else {
            Optional<Identifier> cached = (Optional)iconCache.get(urlStr);
            if (cached != null) {
               return (Identifier)cached.orElse(null);
            } else {
               Integer failCount = (Integer)iconFailures.get(urlStr);
               if (failCount != null) {
                  Long lastFail = (Long)iconFailureTime.get(urlStr);
                  long elapsed = System.currentTimeMillis() - (lastFail != null ? lastFail : 0L);
                  if (failCount >= 3) {
                     if (elapsed < 300000L) {
                        return null;
                     }

                     iconFailures.remove(urlStr);
                     iconFailureTime.remove(urlStr);
                  } else if (elapsed < 60000L) {
                     return null;
                  }
               }

               if (downloadingIcons.contains(urlStr)) {
                  return null;
               } else {
                  downloadingIcons.add(urlStr);
                  RADIO_EXECUTOR.submit(() -> {
                     try {
                        URL url = URI.create(urlStr).toURL();
                        HttpURLConnection conn = (HttpURLConnection)url.openConnection();
                        conn.setConnectTimeout(5000);
                        conn.setReadTimeout(5000);
                        conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                        int code = conn.getResponseCode();
                        InputStream is = conn.getInputStream();

                        label54: {
                           try {
                              BufferedImage buffered = ImageIO.read(is);
                              if (buffered == null) {
                                 iconCache.put(urlStr, Optional.empty());
                                 iconFailures.remove(urlStr);
                                 iconFailureTime.remove(urlStr);
                                 downloadingIcons.remove(urlStr);
                                 System.err.println("[RadioMod] ImageIO nie rozpoznal formatu: " + urlStr);
                                 break label54;
                              }

                              int w = buffered.getWidth();
                              int h = buffered.getHeight();
                              ByteArrayOutputStream baos = new ByteArrayOutputStream();
                              ImageIO.write(buffered, "png", baos);
                              NativeImage image = NativeImage.read(new ByteArrayInputStream(baos.toByteArray()));
                              Minecraft.getInstance().execute(() -> {
                                 DynamicTexture texture = new DynamicTexture(() -> "radiomod_icon", image);
                                 String safeHash = UUID.nameUUIDFromBytes(urlStr.getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");
                                 Identifier id = Identifier.fromNamespaceAndPath("radiomod", "icon_" + safeHash);
                                 Minecraft.getInstance().getTextureManager().register(id, texture);
                                 iconCache.put(urlStr, Optional.of(id));
                                 iconFailures.remove(urlStr);
                                 iconFailureTime.remove(urlStr);
                                 downloadingIcons.remove(urlStr);
                              });
                           } catch (Throwable var11) {
                              if (is != null) {
                                 try {
                                    is.close();
                                 } catch (Throwable x2) {
                                    var11.addSuppressed(x2);
                                 }
                              }

                              throw var11;
                           }

                           if (is != null) {
                              is.close();
                           }

                           return;
                        }

                        if (is != null) {
                           is.close();
                        }

                     } catch (Exception e) {
                        downloadingIcons.remove(urlStr);
                        iconFailures.merge(urlStr, 1, Integer::sum);
                        iconFailureTime.put(urlStr, System.currentTimeMillis());
                        System.err.println("[RadioMod] Blad pobierania obrazka [" + urlStr + "]: " + e.getMessage());
                     }
                  });
                  return null;
               }
            }
         }
      } else {
         return null;
      }
   }

   public static String fetchArtworkUrl(String songTitle) {
      if (songTitle != null && !songTitle.isBlank()) {
         try {
            int dashIdx = songTitle.indexOf(" - ");
            String query;
            if (dashIdx > 0) {
               String artist = songTitle.substring(0, dashIdx).trim();
               String title = songTitle.substring(dashIdx + 3).trim();
               query = artist + " " + title;
            } else {
               query = songTitle.trim();
            }

            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String apiUrl = "https://itunes.apple.com/search?term=" + encoded + "&media=music&limit=1";
            URL url = URI.create(apiUrl).toURL();
            HttpURLConnection conn = (HttpURLConnection)url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            int code = conn.getResponseCode();

            Object var26;
            try {
               InputStream is = conn.getInputStream();

               label179: {
                  label180: {
                     String var14;
                     try {
                        String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
                        JsonArray results = root.getAsJsonArray("results");
                        if (results == null || results.size() == 0) {
                           var26 = null;
                           break label179;
                        }

                        JsonObject track = results.get(0).getAsJsonObject();
                        if (!track.has("artworkUrl100")) {
                           break label180;
                        }

                        String artworkUrl = track.get("artworkUrl100").getAsString().replace("100x100bb", "600x600bb");
                        var14 = artworkUrl;
                     } catch (Throwable var21) {
                        if (is != null) {
                           try {
                              is.close();
                           } catch (Throwable var20) {
                              var21.addSuppressed(var20);
                           }
                        }

                        throw var21;
                     }

                     if (is != null) {
                        is.close();
                     }

                     return var14;
                  }

                  if (is != null) {
                     is.close();
                  }

                  return null;
               }

               if (is != null) {
                  is.close();
               }
            } finally {
               conn.disconnect();
            }

            return (String)var26;
         } catch (Exception e) {
            System.err.println("[RadioMod] Blad fetchArtworkUrl dla \"" + songTitle + "\": " + e.getMessage());
            return null;
         }
      } else {
         return null;
      }
   }

   public String getCurrentArtworkUrl() {
      return this.currentArtworkUrl;
   }

   public RadioModClient() {
      INSTANCE = this;
   }

   public static RadioModClient getInstance() {
      return INSTANCE;
   }

   public String getLastSongName() {
      return this.lastSongName;
   }

   public boolean isAutoReconnect() {
      return this.autoReconnect;
   }

   public void setAutoReconnect(boolean v) {
      this.autoReconnect = v;
      this.saveConfig();
   }

   public void onInitializeClient() {
      this.loadConfig();
      toggleRadioKey = new KeyMapping("Otwórz Menu Radia", Type.KEYSYM, 82, Category.MISC);
      ClientTickEvents.END_CLIENT_TICK.register((ClientTickEvents.EndTick)(client) -> {
         while(toggleRadioKey.consumeClick()) {
            if (client.screen == null) {
               client.setScreen(new RadioScreen(this));
            }
         }

         if (this.currentPlayer != null && this.currentPlayer.isPlaying()) {
            ++this.tickCounter;
            if (this.tickCounter >= 200) {
               this.tickCounter = 0;
               if (this.showToast || this.showActionBar) {
                  this.checkCurrentSong();
               }
            }
         }

      });
   }

   public void playStation(String name, String url, String favicon) {
      if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
         this.stopRadio();
         SpotifyClient.pauseForRadio();
         this.currentStationName = name;
         this.currentStationUrl = url;
         this.currentStationFavicon = favicon;
         this.lastSongName = null;
         this.currentArtworkUrl = null;
         this.tickCounter = 190;
         this.currentPlayer = new RadioPlayer(url);
         this.currentPlayer.setVolume(this.globalVolume);
         this.currentPlayer.setAutoReconnect(this.autoReconnect);
         RadioPlayer capturedPlayer = this.currentPlayer;
         this.currentPlayer.setOnDisconnected(() -> Minecraft.getInstance().execute(() -> {
               if (this.currentPlayer == capturedPlayer && !capturedPlayer.isPlaying()) {
                  this.currentStationUrl = "";
                  this.currentStationName = "";
                  this.currentStationFavicon = "";
                  this.lastSongName = "";
                  this.currentArtworkUrl = null;
                  if (Minecraft.getInstance().player != null) {
                     Minecraft.getInstance().gui.setOverlayMessage(tc("§cUtracono połączenie ze stacją", "§cLost connection to station"), false);
                  }
               }

            }));
         RADIO_EXECUTOR.submit(this.currentPlayer);
         if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().gui.setOverlayMessage(tc("§eŁączenie z nową stacją...", "§eConnecting to new station..."), false);
         }

      }
   }

   public void stopRadio() {
      if (this.currentPlayer != null && this.currentPlayer.isPlaying()) {
         this.currentPlayer.stopRadio();
         this.currentStationUrl = "";
         this.lastSongName = "";
         this.currentArtworkUrl = null;
         if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().gui.setOverlayMessage(tc("§cRadio wyłączone", "§cRadio stopped"), false);
         }
      }

   }

   public float getVolume() {
      return this.globalVolume;
   }

   public void setVolume(float v) {
      this.globalVolume = v;
      if (this.currentPlayer != null && this.currentPlayer.isPlaying()) {
         this.currentPlayer.setVolume(v);
      }

   }

   public boolean isShowToast() {
      return this.showToast;
   }

   public void setShowToast(boolean v) {
      this.showToast = v;
      this.saveConfig();
   }

   public boolean isShowActionBar() {
      return this.showActionBar;
   }

   public void setShowActionBar(boolean v) {
      this.showActionBar = v;
      this.saveConfig();
   }

   public int getToastDuration() {
      return this.toastDuration;
   }

   public void setToastDuration(int d) {
      this.toastDuration = d;
      this.saveConfig();
   }

   public int getToastSize() {
      return this.toastSize;
   }

   public void setToastSize(int size) {
      this.toastSize = size;
      this.saveConfig();
   }

   public LinkedList<String> getSongHistory() {
      return this.songHistory;
   }

   public List<String> getBlacklist() {
      return this.blacklist;
   }

   public boolean isFavorite(String url) {
      return this.favorites.stream().anyMatch((f) -> f.url.equals(url));
   }

   public void toggleFavorite(String name, String url, String favicon) {
      if (this.isFavorite(url)) {
         this.favorites.removeIf((f) -> f.url.equals(url));
      } else {
         this.favorites.add(new FavoriteStation(name, url, favicon));
      }

      this.saveConfig();
   }

   public List<FavoriteStation> getFavorites() {
      return this.favorites;
   }

   private boolean isBlacklisted(String song) {
      String lower = song.toLowerCase();
      return this.blacklist.stream().anyMatch((w) -> lower.contains(w.toLowerCase()));
   }

   private String formatSongTitle(String title) {
      if (title != null && !title.isEmpty()) {
         long up = title.chars().filter(Character::isUpperCase).count();
         long let = title.chars().filter(Character::isLetter).count();
         if (let > 0L && (double)up / (double)let > 0.6) {
            String[] words = title.toLowerCase().split(" ");
            StringBuilder sb = new StringBuilder();

            for(String w : words) {
               if (!w.isEmpty()) {
                  sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
               }
            }

            return sb.toString().trim();
         } else {
            return title;
         }
      } else {
         return title;
      }
   }

   private void checkCurrentSong() {
      String stationFavicon = this.currentStationFavicon;
      String stationName = this.currentStationName;
      String stationUrl = this.currentStationUrl;
      RADIO_EXECUTOR.submit(() -> {
         String fetched = RadioPlayer.fetchCurrentSong(stationUrl);
         if (fetched != null) {
            String raw = fetched.trim().isEmpty() ? t("Audycja na żywo / Reklama", "Live stream / AD") : fetched.trim();
            String newSong = this.formatSongTitle(raw);
            if (!newSong.equals(this.lastSongName)) {
               this.lastSongName = newSong;
               if (!newSong.equals(t("Audycja na żywo / Reklama", "Live stream / AD"))) {
                  this.songHistory.remove(newSong);
                  this.songHistory.addFirst(newSong);
                  if (this.songHistory.size() > 20) {
                     this.songHistory.removeLast();
                  }
               }

               if (this.isBlacklisted(newSong)) {
                  return;
               }

               this.currentArtworkUrl = null;
               RADIO_EXECUTOR.submit(() -> {
                  String artworkUrl = fetchArtworkUrl(newSong);
                  if (newSong.equals(this.lastSongName)) {
                     this.currentArtworkUrl = artworkUrl;
                     if (artworkUrl != null) {
                        getIcon(artworkUrl);
                     }
                  }

               });
               Minecraft.getInstance().execute(() -> {
                  if (this.showToast) {
                     Minecraft.getInstance().getToastManager().addToast(new RadioToast(stationName, newSong, this.toastDuration, stationFavicon, this, this.toastSize));
                  }

                  if (this.showActionBar && Minecraft.getInstance().player != null) {
                     Minecraft.getInstance().gui.setOverlayMessage(Component.literal("§b♪ " + newSong), false);
                  }

               });
            }
         }

      });
   }

   public void saveConfig() {
      try {
         Path p = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod.json");
         Files.createDirectories(p.getParent());
         JsonObject json = new JsonObject();
         json.addProperty("volume", this.globalVolume);
         json.addProperty("showToast", this.showToast);
         json.addProperty("showActionBar", this.showActionBar);
         json.addProperty("toastDuration", this.toastDuration);
         json.addProperty("toastSize", this.toastSize);
         json.addProperty("autoReconnect", this.autoReconnect);
         JsonArray fa = new JsonArray();

         for(FavoriteStation fs : this.favorites) {
            JsonObject o = new JsonObject();
            o.addProperty("name", fs.name);
            o.addProperty("url", fs.url);
            o.addProperty("favicon", fs.favicon);
            fa.add(o);
         }

         json.add("favorites", fa);
         JsonArray ba = new JsonArray();

         for(String w : this.blacklist) {
            ba.add(w);
         }

         json.add("blacklist", ba);
         Files.writeString(p, json.toString());
      } catch (Exception e) {
         System.err.println("[RadioMod] Blad zapisu konfiguracji: " + e.getMessage());
      }

   }

   private void loadConfig() {
      try {
         Path p = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod.json");
         if (Files.exists(p, new LinkOption[0])) {
            JsonObject json = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            if (json.has("volume")) {
               this.globalVolume = json.get("volume").getAsFloat();
            }

            if (json.has("showToast")) {
               this.showToast = json.get("showToast").getAsBoolean();
            }

            if (json.has("showActionBar")) {
               this.showActionBar = json.get("showActionBar").getAsBoolean();
            }

            if (json.has("toastDuration")) {
               this.toastDuration = json.get("toastDuration").getAsInt();
            }

            if (json.has("toastSize")) {
               this.toastSize = json.get("toastSize").getAsInt();
            }

            if (json.has("autoReconnect")) {
               this.autoReconnect = json.get("autoReconnect").getAsBoolean();
            }

            this.favorites.clear();
            if (json.has("favorites")) {
               for(JsonElement e : json.getAsJsonArray("favorites")) {
                  JsonObject o = e.getAsJsonObject();
                  String n = o.has("name") ? o.get("name").getAsString() : "Nieznana";
                  String u = o.has("url") ? o.get("url").getAsString() : "";
                  String f = o.has("favicon") ? o.get("favicon").getAsString() : "";
                  if (!u.isEmpty()) {
                     this.favorites.add(new FavoriteStation(n, u, f));
                  }
               }
            }

            this.blacklist.clear();
            if (json.has("blacklist")) {
               for(JsonElement e : json.getAsJsonArray("blacklist")) {
                  this.blacklist.add(e.getAsString());
               }
            } else {
               this.blacklist.add("reklama");
               this.blacklist.add("audycja na żywo");
               this.blacklist.add("ad");
            }
         }
      } catch (Exception e) {
         System.err.println("[RadioMod] Blad odczytu konfiguracji: " + e.getMessage());
      }

   }

   static {
      HTTP_CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).executor(RADIO_EXECUTOR).build();
      FALLBACK_ICON = Identifier.fromNamespaceAndPath("radio-mod", "icon.png");
      iconCache = new ConcurrentHashMap();
      downloadingIcons = Collections.newSetFromMap(new ConcurrentHashMap());
      iconFailures = new ConcurrentHashMap();
      iconFailureTime = new ConcurrentHashMap();
   }

   public String getCurrentStationName() {
      return this.currentStationName;
   }

   public boolean isRadioPlaying() {
      return this.currentPlayer != null ? this.currentPlayer.isPlaying() : false;
   }

   public static class FavoriteStation {
      public String name;
      public String url;
      public String favicon;

      public FavoriteStation(String name, String url, String favicon) {
         this.name = name;
         this.url = url;
         this.favicon = favicon;
      }
   }
}
