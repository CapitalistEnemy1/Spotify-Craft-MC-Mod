package dev.neonlyrics.lyrics;

import dev.neonlyrics.hud.Cover;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;
import java.util.Locale;
import net.anonbot.radiomod.RadioModClient;

public final class RadioModBridge {
   private static volatile String lastKey = "";
   private static volatile String lastArtworkUrl = "";

   private RadioModBridge() {
   }

   public static NowPlaying now() {
      RadioModClient var0;
      try {
         var0 = RadioModClient.getInstance();
      } catch (Throwable var7) {
         return null;
      }

      if (var0 != null && var0.isRadioPlaying()) {
         String var1 = var0.getCurrentStationName();
         if (var1 == null || var1.isBlank()) {
            var1 = "Radio";
         }

         String var2 = var0.getLastSongName();
         String var3 = var2 != null && !var2.isBlank() ? var2.trim() : "";
         String var4 = (var1 + "\u0000" + var3).toLowerCase(Locale.ROOT);
         boolean var5 = var4.equals(lastKey);
         lastKey = var4;
         String var6 = var0.getCurrentArtworkUrl();
         if (var6 != null && !var6.isBlank() && !var6.equals(lastArtworkUrl)) {
            lastArtworkUrl = var6;
            if (!var5) {
               Cover.clear();
            }

            loadArtwork(var6);
         }

         return new NowPlaying(var4, var1, var3, 0L, true, 0L, System.currentTimeMillis(), (List)null, NowPlaying.LyricsState.NOT_FOUND);
      } else {
         return null;
      }
   }

   private static void loadArtwork(String var0) {
      Thread var2 = new Thread(() -> {
         try {
            HttpRequest var1 = HttpRequest.newBuilder(URI.create(var0)).GET().build();
            HttpResponse response = RadioModClient.HTTP_CLIENT.send(var1, BodyHandlers.ofByteArray());
            if (response.statusCode() / 100 == 2) {
               byte[] var3 = (byte[])response.body();
               if (var3 != null && var3.length > 0) {
                  Cover.load(var3);
               }
            }
         } catch (Exception var4) {
         }

      }, "SpotifyCraft-RadioArt");
      var2.setDaemon(true);
      var2.start();
   }
}
