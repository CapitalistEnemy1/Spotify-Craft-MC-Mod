package dev.neonlyrics.compat;

import dev.neonlyrics.NeonLyrics;
import java.util.Locale;

public final class Compat {
   private Compat() {
   }

   public static void openUri(String url) {
      try {
         String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
         ProcessBuilder pb = os.contains("win") ? new ProcessBuilder(new String[]{"rundll32", "url.dll,FileProtocolHandler", url}) : (os.contains("mac") ? new ProcessBuilder(new String[]{"open", url}) : new ProcessBuilder(new String[]{"xdg-open", url}));
         pb.start();
      } catch (Exception e) {
         NeonLyrics.LOG.warn("Link konnte nicht geoeffnet werden: {}", url, e);
      }

   }
}
