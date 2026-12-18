package dev.neonlyrics.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

final class Directory {
   static final List<Entry> local = load();

   static String norm(String var0) {
      return var0.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
   }

   static List<Entry> load() {
      try {
         InputStream var0 = Directory.class.getResourceAsStream("stations.tsv");

         List var1;
         try {
            var1 = (new BufferedReader(new InputStreamReader(var0, StandardCharsets.UTF_8))).lines().map((var0x) -> var0x.split("\t", -1)).map((var0x) -> new Entry(var0x[0], var0x[1], "", var0x[2], var0x[3])).toList();
         } catch (Throwable var4) {
            if (var0 != null) {
               try {
                  var0.close();
               } catch (Throwable var3) {
                  var4.addSuppressed(var3);
               }
            }

            throw var4;
         }

         if (var0 != null) {
            var0.close();
         }

         return var1;
      } catch (Exception var5) {
         return List.of();
      }
   }

   static List<Entry> lookup(String var0, String var1, String var2) {
      String var3 = norm(var0);
      return local.stream().filter((var3x) -> (var1.isEmpty() || var1.equals(var3x.country)) && (var2.isEmpty() || var3x.tags.contains(var2)) && (var3.isEmpty() || norm(var3x.name).contains(var3))).limit(60L).toList();
   }

   static String field(JsonObject var0, String var1) {
      JsonElement var2 = var0.get(var1);
      return var2 != null && var2.isJsonPrimitive() ? var2.getAsString().trim() : "";
   }

   static boolean valid(String var0) {
      try {
         URI var1 = URI.create(var0);
         return ("https".equals(var1.getScheme()) || "http".equals(var1.getScheme())) && var1.getHost() != null && var1.getUserInfo() == null;
      } catch (Exception var2) {
         return false;
      }
   }

   static List<Entry> parse(int var0, String var1) throws IOException {
      if (var0 == 200 && var1.stripLeading().startsWith("[")) {
         ArrayList var2 = new ArrayList();
         HashSet var3 = new HashSet();

         for(JsonElement var5 : JsonParser.parseString(var1).getAsJsonArray()) {
            if (var5.isJsonObject()) {
               JsonObject var6 = var5.getAsJsonObject();
               String var7 = field(var6, "name");
               String var8 = field(var6, "url_resolved");
               String var9 = field(var6, "favicon");
               if (!valid(var8)) {
                  var8 = field(var6, "url");
               }

               if (!var7.isEmpty() && valid(var8) && var3.add(var8)) {
                  var2.add(new Entry(var7, var8, valid(var9) ? var9 : "", "", ""));
               }
            }
         }

         return var2;
      } else {
         throw new IOException();
      }
   }

   static List<Entry> fetch(HttpClient var0, String var1, String var2, String var3, String var4) throws Exception {
      String var5 = "https://" + var1 + ".api.radio-browser.info/json/stations/search?limit=60&hidebroken=true&order=clickcount&reverse=true&codec=MP3";
      if (!var3.isEmpty()) {
         var5 = var5 + "&countrycode=" + var3;
      }

      if (!var4.isEmpty()) {
         var5 = var5 + "&tag=" + var4;
      }

      if (!var2.isBlank()) {
         var5 = var5 + "&name=" + URLEncoder.encode(var2.trim(), StandardCharsets.UTF_8);
      }

      HttpRequest var6 = HttpRequest.newBuilder(URI.create(var5)).timeout(Duration.ofSeconds(5L)).header("User-Agent", "SpotifyCraft/2.1").header("Accept", "application/json").build();
      HttpResponse var7 = var0.send(var6, BodyHandlers.ofString(StandardCharsets.UTF_8));
      return parse(var7.statusCode(), (String)var7.body());
   }

   static record Entry(String name, String url, String icon, String country, String tags) {
   }
}
