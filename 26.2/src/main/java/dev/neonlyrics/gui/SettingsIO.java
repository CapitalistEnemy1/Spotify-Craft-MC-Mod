package dev.neonlyrics.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Config;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.minecraft.client.Minecraft;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

final class SettingsIO {
   private static final Gson JSON;
   static final List<Field> fields;
   private static boolean busy;
   private static String status;

   static void rows(LyricsScreen var0) {
      var0.gStart("Settings files", (String)null);
      var0.linkRow("Export settings", "Save a JSON file", () -> start(true));
      var0.linkRow("Import settings", "Open a JSON file", () -> start(false));
      if (!status.isEmpty()) {
         var0.note(status);
      }

      var0.gEnd();
   }

   static String encode(Config var0) throws Exception {
      JsonObject var1 = new JsonObject();
      JsonObject var2 = new JsonObject();

      for(Field var4 : fields) {
         if (var4.get(var0) != null) {
            var1.add(var4.getName(), JSON.toJsonTree(var4.get(var0)));
         }
      }

      var2.addProperty("format", "SpotifyCraft/1");
      var2.add("settings", var1);
      return JSON.toJson(var2);
   }

   static Map<Field, Object> decode(String var0) throws Exception {
      JsonObject var1 = (JsonObject)JSON.fromJson(var0, JsonObject.class);
      if (var1 != null && (new JsonPrimitive("SpotifyCraft/1")).equals(var1.get("format"))) {
         JsonObject var2 = var1.getAsJsonObject("settings");
         // Accept backups from the release with independent space toggles.
         JsonPrimitive enabled = new JsonPrimitive(true);
         if (enabled.equals(var2.get("spaceBackground")) || enabled.equals(var2.get("spaceBanner"))) {
            var2.addProperty("palette", dev.neonlyrics.hud.Finish.STARLIGHT);
            var2.addProperty("rgbAccent", false);
         }
         LinkedHashMap var3 = new LinkedHashMap();

         for(Field var5 : fields) {
            if (var2.has(var5.getName())) {
               JsonPrimitive var6 = var2.getAsJsonPrimitive(var5.getName());
               Class var7 = var5.getType();
               if (var7 != Boolean.TYPE || !var6.isBoolean()) {
                  if (var7 != Integer.TYPE || !var6.isNumber() || !var6.getAsString().matches("-?[0-9]{1,10}")) {
                     if (var7 != Float.TYPE || !var6.isNumber() || !Float.isFinite(var6.getAsFloat())) {
                        if (var7 != String.class || !var6.isString() || !var6.getAsString().matches("[a-zA-Z0-9_-]{0,24}")) {
                           throw new IOException();
                        }

                        var3.put(var5, var6.getAsString());
                     } else {
                        var3.put(var5, var6.getAsFloat());
                     }
                  } else {
                     var3.put(var5, Integer.parseInt(var6.getAsString()));
                  }
               } else {
                  var3.put(var5, var6.getAsBoolean());
               }
            }
         }

         if (var3.isEmpty()) {
            throw new IOException();
         } else {
            return var3;
         }
      } else {
         throw new IOException();
      }
   }

   static void apply(Config var0, Map<Field, Object> var1) throws Exception {
      Config var2 = new Config();

      for(Field var4 : fields) {
         var4.set(var2, var4.get(var0));
      }

      for(Map.Entry var7 : var1.entrySet()) {
         ((Field)var7.getKey()).set(var2, var7.getValue());
      }

      var2.clamp();

      for(Field var8 : var1.keySet()) {
         var8.set(var0, var8.get(var2));
      }

   }

   static String pick(boolean var0) {
      MemoryStack var1 = MemoryStack.stackPush();

      String var3;
      try {
         PointerBuffer var2 = var1.pointers(var1.UTF8("*.json"));
         var3 = var0 ? TinyFileDialogs.tinyfd_saveFileDialog("Export SpotifyCraft settings", "SpotifyCraft-settings.json", var2, "JSON settings") : TinyFileDialogs.tinyfd_openFileDialog("Import SpotifyCraft settings", "", var2, "JSON settings", false);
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

      return var3;
   }

   static void write(Path var0, String var1) throws Exception {
      Path var2 = Files.createTempFile(var0.toAbsolutePath().getParent(), ".spotifycraft-", ".tmp");

      try {
         Files.writeString(var2, var1);
         Files.move(var2, var0, StandardCopyOption.REPLACE_EXISTING);
      } finally {
         Files.deleteIfExists(var2);
      }

   }

   static Map<Field, Object> read(Path var0) throws Exception {
      if (Files.isRegularFile(var0, new LinkOption[0]) && Files.size(var0) <= 131072L) {
         return decode(Files.readString(var0));
      } else {
         throw new IOException();
      }
   }

   static void start(boolean var0) {
      if (!busy) {
         String var1;
         try {
            var1 = var0 ? encode(NeonLyrics.cfg()) : null;
         } catch (Exception var3) {
            status = "Cannot read settings.";
            return;
         }

         Minecraft var2 = Minecraft.getInstance();
         busy = true;
         status = "Choose a JSON file...";
         CompletableFuture.<Map<Field, Object>>supplyAsync(() -> {
            try {
               String filename = pick(var0);
               if (filename != null && !filename.isBlank()) {
                  if (!filename.toLowerCase(Locale.ROOT).endsWith(".json")) {
                     if (!var0) {
                        throw new IOException();
                     }

                     filename = filename + ".json";
                     if (Files.exists(Path.of(filename), new LinkOption[0])) {
                        boolean var3 = TinyFileDialogs.tinyfd_messageBox("SpotifyCraft", "Replace existing JSON file?", "yesno", "question", 0) == 1;
                        if (!var3) {
                           return null;
                        }
                     }
                  }

                  Path var5 = Path.of(filename);
                  if (!var0) {
                     return read(var5);
                  } else {
                     write(var5, var1);
                     return Map.of();
                  }
               } else {
                  return null;
               }
            } catch (Exception var4) {
               throw new CompletionException(var4);
            }
         }).whenComplete((var2x, var3x) -> var2.execute(() -> {
               busy = false;
               if (var3x != null) {
                  status = var0 ? "Could not save file." : "Cannot open this settings file.";
               } else if (var2x == null) {
                  status = "";
               } else if (var0) {
                  status = "Settings exported.";
               } else {
                  try {
                     apply(NeonLyrics.cfg(), var2x);
                     NeonLyrics.saveConfig();
                     status = "Settings imported.";
                  } catch (Exception var4) {
                     status = "Could not import settings.";
                  }

               }
            }));
      }
   }

   static {
      JSON = (new GsonBuilder()).setPrettyPrinting().setStrictness(Strictness.STRICT).create();
      fields = Arrays.stream(Config.class.getFields()).filter((var0) -> !Modifier.isStatic(var0.getModifiers()) && !Modifier.isFinal(var0.getModifiers())).filter((var0) -> (var0.getType().isPrimitive() || var0.getName().equals("translateTo")) && !Set.of("menuModeVer", "styleVersion", "spotifyTutorialSeen").contains(var0.getName())).toList();
      status = "";
   }
}
