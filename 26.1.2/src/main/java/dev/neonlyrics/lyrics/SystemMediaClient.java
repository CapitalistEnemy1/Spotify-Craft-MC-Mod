package dev.neonlyrics.lyrics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.neonlyrics.hud.Cover;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SystemMediaClient {
   private static volatile boolean started = false;
   private static ExecutorService exec;
   private static volatile NowPlaying now = null;
   private static volatile String lastKey = "";
   private static volatile String lastRawTitleLogged = "";

   private SystemMediaClient() {
   }

   public static NowPlaying now() {
      ensureStarted();
      return now;
   }

   private static Os detectOs() {
      String var0 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (var0.contains("win")) {
         return SystemMediaClient.Os.WINDOWS;
      } else if (!var0.contains("mac") && !var0.contains("darwin")) {
         return !var0.contains("nux") && !var0.contains("nix") ? SystemMediaClient.Os.OTHER : SystemMediaClient.Os.LINUX;
      } else {
         return SystemMediaClient.Os.MACOS;
      }
   }

   private static synchronized void ensureStarted() {
      if (!started) {
         started = true;
         exec = Executors.newCachedThreadPool((var0) -> {
            Thread var1 = new Thread(var0, "SpotifyCraft-SystemMedia");
            var1.setDaemon(true);
            return var1;
         });
         if (detectOs() != SystemMediaClient.Os.OTHER) {
            exec.execute(SystemMediaClient::runLoop);
         }
      }
   }

   private static void runLoop() {
      while(true) {
         try {
            runOnce();
         } catch (Exception var2) {
         }

         now = null;

         try {
            Thread.sleep(3000L);
         } catch (InterruptedException var1) {
            return;
         }
      }
   }

   private static void runOnce() throws IOException, InterruptedException {
      Os var0 = detectOs();
      String var1;
      ProcessBuilder var2;
      switch (var0.ordinal()) {
         case 0:
            var1 = "/dev/neonlyrics/nowplaying.ps1";
            var2 = new ProcessBuilder(new String[]{"powershell", "-NoProfile", "-NonInteractive", "-Command", "-"});
            break;
         case 1:
            var1 = "/dev/neonlyrics/nowplaying_macos.sh";
            var2 = new ProcessBuilder(new String[]{"bash", "-s"});
            break;
         case 2:
            var1 = "/dev/neonlyrics/nowplaying_linux.sh";
            var2 = new ProcessBuilder(new String[]{"bash", "-s"});
            break;
         default:
            return;
      }

      var2.redirectErrorStream(false);
      Process var3 = var2.start();
      OutputStream var4 = var3.getOutputStream();

      try {
         var4.write(loadScriptBytes(var1));
         var4.flush();
      } catch (Throwable var15) {
         if (var4 != null) {
            try {
               var4.close();
            } catch (Throwable var14) {
               var15.addSuppressed(var14);
            }
         }

         throw var15;
      }

      if (var4 != null) {
         var4.close();
      }

      try {
         BufferedReader var18 = new BufferedReader(new InputStreamReader(var3.getInputStream(), StandardCharsets.UTF_8));

         String var5;
         try {
            while((var5 = var18.readLine()) != null) {
               handleLine(var5);
            }
         } catch (Throwable var16) {
            try {
               var18.close();
            } catch (Throwable var13) {
               var16.addSuppressed(var13);
            }

            throw var16;
         }

         var18.close();
      } finally {
         var3.destroyForcibly();
      }

   }

   private static byte[] loadScriptBytes(String var0) throws IOException {
      InputStream var1 = SystemMediaClient.class.getResourceAsStream(var0);

      byte[] var2;
      try {
         if (var1 == null) {
            throw new IOException("bundled helper script is missing: " + var0);
         }

         var2 = var1.readAllBytes();
      } catch (Throwable var5) {
         if (var1 != null) {
            try {
               var1.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (var1 != null) {
         var1.close();
      }

      return var2;
   }

   private static void handleLine(String var0) {
      try {
         String var1 = var0 == null ? "" : var0.trim();
         if (var1.isEmpty()) {
            now = null;
            return;
         }

         JsonObject var2 = JsonParser.parseString(var1).getAsJsonObject();
         if (!bool(var2, "active")) {
            now = null;
            return;
         }

         String var3 = str(var2, "title");
         String var4 = str(var2, "artist");
         String var5 = str(var2, "album");
         String var6 = str(var2, "status");
         long var7 = lng(var2, "posMs");
         long var9 = lng(var2, "durMs");
         if (var3 == null || var3.isBlank()) {
            now = null;
            return;
         }

         String[] var11 = splitCombinedTitle(var3, var4, var5);
         String var12 = var11[0];
         String var13 = var11[1];
         String var14 = var11[2];
         boolean var15 = !var3.equals(lastRawTitleLogged);
         if (var15) {
            lastRawTitleLogged = var3;
            System.out.println("[SpotifyCraft] system-media: raw title=[" + var3 + "] raw artist=[" + var4 + "] raw album=[" + var5 + "] -> parsed title=[" + var12 + "] artist=[" + var13 + "] album=[" + var14 + "]");
         }

         boolean var16 = "Playing".equalsIgnoreCase(var6);
         String var17 = (var12 + "\u0000" + var13).toLowerCase(Locale.ROOT);
         NowPlaying var18 = now;
         boolean var19 = var18 != null && var17.equals(lastKey);
         long var20 = var7;
         long var22 = System.currentTimeMillis();
         if (var19 && var16 == var18.playing) {
            long var24 = var18.progressNow(0);
            if (Math.abs(var24 - var7) <= 2500L) {
               var20 = var18.progressMs;
               var22 = var18.fetchedAt;
            }
         }

         boolean var31 = var9 <= 0L;
         List var25 = var19 ? var18.lines : null;
         NowPlaying.LyricsState var26 = var31 ? NowPlaying.LyricsState.NOT_FOUND : (var19 ? var18.lyricsState : NowPlaying.LyricsState.LOADING);
         now = new NowPlaying(var17, var12, var13, var9, var16, var20, var22, var25, var26);
         if (!var19) {
            lastKey = var17;
            Cover.clear();
            String var27 = str(var2, "thumbB64");
            if (var27 != null && !var27.isEmpty()) {
               try {
                  Cover.load(Base64.getDecoder().decode(var27));
               } catch (Exception var29) {
               }
            }

            if (!var31) {
               fetchLyrics(var17, var12, var13, var14, var9);
            }
         }
      } catch (Exception var30) {
         now = null;
      }

   }

   private static String[] splitCombinedTitle(String var0, String var1, String var2) {
      String var3 = var0.trim();
      String var4 = var1 == null ? "" : var1.trim();
      String var5 = var2 == null ? "" : var2.trim();
      if (var4.isEmpty()) {
         String[] var6 = var3.split("[\\s\\u00A0]*[\\u00b7|][\\s\\u00A0]*", 2);
         if (var6.length == 2) {
            var3 = var6[0].trim();
            String var7 = var6[1].trim();
            String[] var8 = var7.split("[\\s\\u00A0]*[\\-\\u2013\\u2014][\\s\\u00A0]*", 2);
            if (var8.length == 2) {
               var4 = var8[0].trim();
               if (var5.isEmpty()) {
                  var5 = var8[1].trim();
               }
            } else {
               var4 = var7;
            }
         } else {
            String[] var12 = var3.split("[\\s\\u00A0]*[\\-\\u2013\\u2014][\\s\\u00A0]*", 2);
            if (var12.length == 2) {
               var3 = var12[0].trim();
               var4 = var12[1].trim();
            }
         }
      }

      var3 = stripNoise(var3);
      var4 = stripNoise(var4);
      var5 = stripReleaseType(stripNoise(var5));
      return new String[]{var3, var4, var5};
   }

   private static String stripNoise(String var0) {
      if (var0 == null) {
         return "";
      } else {
         var0 = var0.replaceAll("(?i)[\\(\\[]\\s*(official\\s*(music\\s*)?(video|audio)|lyrics?|visualizer|audio)\\s*[\\)\\]]", "");
         return var0.trim();
      }
   }

   private static String stripReleaseType(String var0) {
      return var0 == null ? "" : var0.replaceAll("(?i)\\s*[-–]\\s*(single|ep|album)\\s*$", "").trim();
   }

   private static void fetchLyrics(String var0, String var1, String var2, String var3, long var4) {
      System.out.println("[SpotifyCraft] system-media: looking up lyrics for title=[" + var1 + "] artist=[" + var2 + "] album=[" + var3 + "] durationMs=" + var4);
      exec.execute(() -> {
         List var6;
         NowPlaying.LyricsState var7;
         try {
            var6 = LyricsProvider.fetch(var0, var1, var2, var3, var4);
            var7 = var6 != null && !var6.isEmpty() ? NowPlaying.LyricsState.SYNCED : NowPlaying.LyricsState.NOT_FOUND;
            System.out.println("[SpotifyCraft] system-media: lyrics lookup for [" + var1 + "] -> " + (var6 == null ? "null" : var6.size() + " lines") + ", state=" + String.valueOf(var7));
         } catch (Exception var9) {
            var6 = null;
            var7 = NowPlaying.LyricsState.ERROR;
            System.out.println("[SpotifyCraft] system-media: lyrics lookup for [" + var1 + "] threw: " + String.valueOf(var9));
         }

         NowPlaying var8 = now;
         if (var8 != null && var0.equals(var8.trackId)) {
            now = var8.withLyrics(var6, var7);
         }

      });
   }

   private static String str(JsonObject var0, String var1) {
      if (!var0.has(var1)) {
         return null;
      } else {
         JsonElement var2 = var0.get(var1);
         return var2 != null && !var2.isJsonNull() ? var2.getAsString() : null;
      }
   }

   private static long lng(JsonObject var0, String var1) {
      if (!var0.has(var1)) {
         return 0L;
      } else {
         JsonElement var2 = var0.get(var1);
         if (var2 != null && !var2.isJsonNull()) {
            try {
               return var2.getAsLong();
            } catch (Exception var4) {
               return 0L;
            }
         } else {
            return 0L;
         }
      }
   }

   private static boolean bool(JsonObject var0, String var1) {
      if (!var0.has(var1)) {
         return false;
      } else {
         JsonElement var2 = var0.get(var1);
         if (var2 != null && !var2.isJsonNull()) {
            try {
               return var2.getAsBoolean();
            } catch (Exception var4) {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   private static enum Os {
      WINDOWS,
      MACOS,
      LINUX,
      OTHER;

      // $FF: synthetic method
      private static Os[] $values() {
         return new Os[]{WINDOWS, MACOS, LINUX, OTHER};
      }
   }
}
