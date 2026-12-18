package dev.neonlyrics.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.neonlyrics.NeonLyrics;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;

public final class Storage {
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().disableHtmlEscaping().create();

   private Storage() {
   }

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("neonlyrics");
   }

   public static void migrateFromAuction() {
      try {
         Path old = FabricLoader.getInstance().getConfigDir().resolve("neonauction");
         if (!Files.isDirectory(old, new LinkOption[0]) || Files.exists(dir().resolve("config.json"), new LinkOption[0])) {
            return;
         }

         Files.createDirectories(dir());
         Path oldCfg = Files.exists(old.resolve("config-v13-backup.json"), new LinkOption[0]) ? old.resolve("config-v13-backup.json") : old.resolve("config.json");
         if (Files.exists(oldCfg, new LinkOption[0])) {
            Files.copy(oldCfg, dir().resolve("config.json"));
         }

         for(String f : new String[]{"spotify.json", "favorites.json"}) {
            Path src = old.resolve(f);
            if (Files.exists(src, new LinkOption[0]) && !Files.exists(dir().resolve(f), new LinkOption[0])) {
               Files.copy(src, dir().resolve(f));
            }
         }

         NeonLyrics.LOG.info("Einstellungen aus config/neonauction uebernommen");
      } catch (Exception e) {
         NeonLyrics.LOG.warn("Konnte alte Einstellungen nicht uebernehmen", e);
      }

   }

   public static <T> T load(String file, Type type, Supplier<T> fallback) {
      Path p = dir().resolve(file);
      if (!Files.exists(p, new LinkOption[0])) {
         return (T)fallback.get();
      } else {
         try {
            Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8);

            Object var6;
            try {
               T t = (T)GSON.fromJson(r, type);
               var6 = t != null ? t : fallback.get();
            } catch (Throwable var8) {
               if (r != null) {
                  try {
                     r.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (r != null) {
               r.close();
            }

            return (T)var6;
         } catch (Exception e) {
            NeonLyrics.LOG.warn("Konnte {} nicht laden, nutze Standardwerte", file, e);
            return (T)fallback.get();
         }
      }
   }

   public static void save(String file, Object data) {
      try {
         Files.createDirectories(dir());
         Path p = dir().resolve(file);
         Path tmp = dir().resolve(file + ".tmp");
         Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8);

         try {
            GSON.toJson(data, w);
         } catch (Throwable var8) {
            if (w != null) {
               try {
                  w.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (w != null) {
            w.close();
         }

         Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception e) {
         NeonLyrics.LOG.warn("Konnte {} nicht speichern", file, e);
      }

   }
}
