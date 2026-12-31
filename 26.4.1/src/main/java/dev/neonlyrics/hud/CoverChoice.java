package dev.neonlyrics.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public final class CoverChoice {
   public static int best(JsonArray var0) {
      int var1 = 0;
      int var2 = -1;

      for(int var3 = 0; var3 < var0.size(); ++var3) {
         try {
            JsonObject var4 = var0.get(var3).getAsJsonObject();
            if (!var4.get("url").getAsString().isBlank()) {
               int var5 = var4.has("width") && !var4.get("width").isJsonNull() ? var4.get("width").getAsInt() : 0;
               if (var5 > var2) {
                  var2 = var5;
                  var1 = var3;
               }
            }
         } catch (RuntimeException var6) {
         }
      }

      return var1 + 1;
   }
}
