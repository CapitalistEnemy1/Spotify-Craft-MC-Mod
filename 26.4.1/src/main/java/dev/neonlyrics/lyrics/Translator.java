package dev.neonlyrics.lyrics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.neonlyrics.NeonLyrics;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Translator {
   private static final Map<String, String> CACHE = Collections.synchronizedMap(new LinkedHashMap<String, String>(256, 0.75F, true) {
      protected boolean removeEldestEntry(Map.Entry<String, String> e) {
         return this.size() > 400;
      }
   });
   private static final Set<String> PENDING = Collections.synchronizedSet(new HashSet());
   private static final ExecutorService EXEC = Executors.newSingleThreadExecutor((r) -> {
      Thread t = new Thread(r, "NeonLyrics-Translate");
      t.setDaemon(true);
      return t;
   });
   private static volatile long blockedUntil = 0L;

   private Translator() {
   }

   public static String get(String line) {
      if (NeonLyrics.cfg().translate && line != null && !line.isBlank()) {
         String key = NeonLyrics.cfg().translateTo + "|" + line;
         String v = (String)CACHE.get(key);
         if (v != null) {
            return v.isEmpty() ? null : v;
         } else {
            request(line);
            return null;
         }
      } else {
         return null;
      }
   }

   public static void prefetch(String line) {
      if (NeonLyrics.cfg().translate && line != null && !line.isBlank()) {
         get(line);
      }

   }

   private static void request(String line) {
      String to = NeonLyrics.cfg().translateTo;
      String key = to + "|" + line;
      if (System.currentTimeMillis() >= blockedUntil && PENDING.add(key)) {
         EXEC.execute(() -> {
            try {
               String var10000 = LyricsProvider.enc(line);
               String url = "https://api.mymemory.translated.net/get?q=" + var10000 + "&langpair=en%7C" + LyricsProvider.enc(to);
               Http.Response r = Http.get(url, Map.of());
               if (r.code() != 429) {
                  String out = "";
                  if (r.code() == 200) {
                     JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
                     if (o.has("responseData") && o.get("responseData").isJsonObject()) {
                        JsonObject d = o.getAsJsonObject("responseData");
                        if (d.has("translatedText") && !d.get("translatedText").isJsonNull()) {
                           out = d.get("translatedText").getAsString().trim();
                        }
                     }
                  }

                  if (out.equalsIgnoreCase(line.trim()) || out.toUpperCase().contains("MYMEMORY WARNING")) {
                     out = "";
                  }

                  CACHE.put(key, out);
                  Thread.sleep(350L);
                  return;
               }

               blockedUntil = System.currentTimeMillis() + 60000L;
            } catch (Exception var11) {
               blockedUntil = System.currentTimeMillis() + 15000L;
               return;
            } finally {
               PENDING.remove(key);
            }

         });
      }
   }
}
