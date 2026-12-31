package dev.neonlyrics.gui;

import dev.neonlyrics.hud.Finish;
import dev.neonlyrics.hud.Gfx;
import dev.neonlyrics.hud.Theme;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import net.anonbot.radiomod.RadioHistoryScreen;
import net.anonbot.radiomod.RadioModClient;
import net.anonbot.radiomod.RadioSettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class RadioPanel {
   private static final Map<LyricsScreen, RadioPanel> instances = new WeakHashMap();
   private final ArrayList<Station> stations = new ArrayList();
   private final RadioModClient modClient = RadioModClient.getInstance();
   private final AtomicInteger searchGeneration = new AtomicInteger();
   private int countryIndex;
   private int genreIndex;
   private int page;
   private String query = "";
   private long due;
   private boolean editing;
   private boolean saved;
   private long saveAt;
   private static final FilterOption[] COUNTRIES = new FilterOption[]{new FilterOption(RadioModClient.t("Caly Swiat", "Worldwide"), ""), new FilterOption(RadioModClient.t("Polska", "Poland"), "PL"), new FilterOption("USA", "US"), new FilterOption(RadioModClient.t("W. Brytania", "UK"), "GB"), new FilterOption(RadioModClient.t("Niemcy", "Germany"), "DE"), new FilterOption(RadioModClient.t("Francja", "France"), "FR"), new FilterOption(RadioModClient.t("Wlochy", "Italy"), "IT"), new FilterOption(RadioModClient.t("Japonia", "Japan"), "JP")};
   private static final FilterOption[] GENRES = new FilterOption[]{new FilterOption(RadioModClient.t("Wszystkie", "All"), ""), new FilterOption("Pop", "pop"), new FilterOption("Rock", "rock"), new FilterOption("Hip Hop", "hiphop"), new FilterOption("Electronic", "electronic"), new FilterOption("Jazz", "jazz"), new FilterOption("Classical", "classical"), new FilterOption("News", "news")};
   private String status = "";

   private RadioPanel() {
      this.performSearch("");
   }

   private void clearStations() {
      this.stations.clear();
      this.page = 0;
   }

   private void addStation(String var1, String var2, String var3) {
      this.stations.add(new Station(var1, var2, var3));
   }

   static void partySearch(LyricsScreen ui,String name) {
      RadioPanel panel=instances.computeIfAbsent(ui,key->new RadioPanel());
      panel.countryIndex=0;
      panel.genreIndex=0;
      panel.query=name;
      panel.performSearch(name);
   }

   static void draw(LyricsScreen var0) {
      ((RadioPanel)instances.computeIfAbsent(var0, (var0x) -> new RadioPanel())).render(var0);
   }

   static void blur(LyricsScreen var0) {
      RadioPanel var1 = (RadioPanel)instances.get(var0);
      if (var1 != null) {
         var1.editing = false;
      }

   }

   static boolean character(LyricsScreen var0, CharacterEvent var1) {
      RadioPanel var2 = (RadioPanel)instances.get(var0);
      if (var2 != null && var2.editing) {
         if (var1.isAllowedChatCharacter() && var2.query.length() < 90) {
            String var10001 = var2.query;
            var2.query = var10001 + var1.codepointAsString();
            var2.changed();
         }

         return true;
      } else {
         return false;
      }
   }

   private void changed() {
      this.searchGeneration.incrementAndGet();
      this.due = System.currentTimeMillis() + 380L;
   }

   static boolean key(LyricsScreen var0, KeyEvent var1) {
      RadioPanel var2 = (RadioPanel)instances.get(var0);
      if (var2 != null && var2.editing) {
         switch (var1.key()) {
            case 256:
               var2.editing = false;
               break;
            case 257:
            case 335:
               var2.editing = false;
               var2.performSearch(var2.query);
               break;
            case 259:
               if (!var2.query.isEmpty()) {
                  var2.query = var2.query.substring(0, var2.query.offsetByCodePoints(var2.query.length(), -1));
                  var2.changed();
               }
               break;
            case 261:
               var2.query = "";
               var2.changed();
         }

         return true;
      } else {
         return false;
      }
   }

   private void filter(boolean var1, int var2) {
      if (var1) {
         this.countryIndex = Math.floorMod(this.countryIndex + var2, COUNTRIES.length);
      } else {
         this.genreIndex = Math.floorMod(this.genreIndex + var2, GENRES.length);
      }

      this.changed();
   }

   private void render(LyricsScreen var1) {
      if (this.due > 0L && System.currentTimeMillis() >= this.due) {
         this.performSearch(this.query);
      }

      Minecraft var2 = Minecraft.getInstance();
      boolean var3 = this.modClient.isRadioPlaying();
      String var4 = this.modClient.getCurrentStationName();
      var1.gStart("Playback", var3 ? "LIVE" : null);
      if (var3) {
         String var10001 = var4 == null ? "Radio" : var4;
         RadioModClient var10003 = this.modClient;
         Objects.requireNonNull(var10003);
         var1.linkRow(var10001, "Click to stop", var10003::stopRadio);
      }

      float var5 = this.modClient.getVolume();
      int var10004 = Math.round(var5 * 100.0F);
      var1.sliderRow("radioVolume", "Volume", var5, var10004 + "%", (var2x) -> {
         this.modClient.setVolume(var2x);
         long revision = ++this.saveAt;
         CompletableFuture.delayedExecutor(400L, TimeUnit.MILLISECONDS).execute(() -> var2.execute(() -> {
               if (this.saveAt == revision) {
                  this.modClient.saveConfig();
               }

            }));
      });
      var1.gEnd();
      var1.gStart("Stations", (String)null);
      var1.segRow("radioSource", "Show", (String)null, new String[]{"Browse", "Saved"}, this.saved ? 1 : 0, (var1x) -> {
         this.saved = var1x == 1;
         if (this.saved) {
            this.loadFavorites();
         } else {
            this.performSearch(this.query);
         }

      });
      if (!this.saved) {
         String var15;
         if (this.query.length() > 22) {
            var15 = this.query;
            String var16 = this.query;
            var15 = "..." + var15.substring(var16.offsetByCodePoints(this.query.length(), -10));
         } else {
            var15 = this.query;
         }

         String var6 = var15;
         var1.linkRow(this.editing ? var6 + "|" : (this.query.isEmpty() ? "Search stations" : this.query), this.editing ? "Enter to search, Delete to clear" : null, () -> this.editing = true);
         var1.pickerRow("radioCountry", "Country", (String)null, COUNTRIES[this.countryIndex].name(), -1, () -> this.filter(true, -1), () -> this.filter(true, 1));
         var1.pickerRow("radioGenre", "Genre", (String)null, GENRES[this.genreIndex].name(), -1, () -> this.filter(false, -1), () -> this.filter(false, 1));
      }

      var1.gEnd();
      var1.gStart(this.saved ? "Saved stations" : (this.query.isBlank() && this.countryIndex == 0 && this.genreIndex == 0 ? "Recommended" : "Results"), this.saved ? null : this.status);
      int var14 = (this.stations.size() + 5) / 6;
      if (!this.saved && this.stations.isEmpty()) {
         var1.note(this.status);
      }

      if (var14 > 1) {
         var1.pickerRow("radioPage", "Page", (String)null, this.page + 1 + " / " + var14, -1, () -> this.page = Math.floorMod(this.page - 1, var14), () -> this.page = (this.page + 1) % var14);
      }

      for(Station var8 : this.stations.subList(this.page * 6, Math.min(this.page * 6 + 6, this.stations.size()))) {
         if (var8.url.isEmpty()) {
            var1.linkRow(var8.name, this.saved ? null : "Click to retry", () -> {
               if (!this.saved) {
                  this.performSearch(this.query);
               }

            });
         } else {
            int var9 = var1.rowStart(32);
            if (var9 != Integer.MIN_VALUE) {
               int var10 = var1.vx + var1.vw;
               boolean var11 = var3 && var8.name.equals(var4);
               boolean var12 = this.modClient.isFavorite(var8.url);
               String var17 = var8.url;
               var1.rowBg(var9, 32, "radio" + var17);
               var1.labels(var9, 32, var8.name, var11 ? "Playing" : null, var1.vw - 69);
               Identifier var13 = var8.favicon != null && !var8.favicon.isBlank() ? RadioModClient.getIcon(var8.favicon) : null;
               var1.gfx.blit(RenderPipelines.GUI_TEXTURED, var13 == null ? RadioModClient.FALLBACK_ICON : var13, var10 - 51, var9 + 7, 0.0F, 0.0F, 18, 18, 18, 18);
               Gfx.center(var1.gfx, var12 ? "★" : "☆", var10 - 17, var9 + 12, var12 ? Theme.accent() : Finish.surface(8826011), 1.0F, false);
               var1.hit(var1.vx, var9, var1.vw - 32, 32, () -> this.modClient.playStation(var8.name, var8.url, var8.favicon));
               var1.hit(var10 - 32, var9, 32, 32, () -> {
                  this.modClient.toggleFavorite(var8.name, var8.url, var8.favicon);
                  if (this.saved) {
                     this.loadFavorites();
                  }

               });
            }

            var1.rowEnd();
         }
      }

      var1.gEnd();
      var1.gStart("Radio options", (String)null);
      var1.linkRow("History", (String)null, () -> RadioCompat.setScreen(var2, new RadioHistoryScreen(this.modClient, var1)));
      var1.linkRow("Settings", (String)null, () -> RadioCompat.setScreen(var2, new RadioSettingsScreen(this.modClient, var1)));
      var1.gEnd();
   }

   private void performSearch(String var1) {
      this.due = 0L;
      int var2 = this.searchGeneration.incrementAndGet();
      String var3 = COUNTRIES[this.countryIndex].value();
      String var4 = GENRES[this.genreIndex].value();
      this.clearStations();

      for(Directory.Entry var6 : Directory.lookup(var1, var3, var4)) {
         this.addStation(var6.name(), var6.url(), var6.icon());
      }

      this.status = this.stations.isEmpty() ? "Searching..." : "Local list";
      CompletableFuture.runAsync(() -> {
         List<Directory.Entry> var5 = null;
         Iterator var6 = List.of("fi1", "de1", "all").iterator();

         while(true) {
            if (var6.hasNext()) {
               String var7 = (String)var6.next();
               if (var2 != this.searchGeneration.get()) {
                  return;
               }

               try {
                  var5 = Directory.fetch(RadioModClient.HTTP_CLIENT, var7, var1, var3, var4);
               } catch (InterruptedException var9) {
                  Thread.currentThread().interrupt();
                  return;
               } catch (Exception var10) {
                  continue;
               }
            }

            var results = var5;

            Minecraft.getInstance().execute(() -> {
               if (var2 == this.searchGeneration.get()) {
                  if (results != null && !results.isEmpty()) {
                     int oldPage = this.page;
                     this.clearStations();

                     for(Directory.Entry var5x : results) {
                        this.addStation(var5x.name(), var5x.url(), var5x.icon());
                     }

                     this.page = Math.min(oldPage, (this.stations.size() - 1) / 6);
                     this.status = "Live list";
                  } else if (this.stations.isEmpty()) {
                     this.status = "";
                     this.addStation(results == null ? "Directory unavailable" : "No matches", "", "");
                  } else {
                     this.status = "Local list";
                  }

               }
            });
            return;
         }
      });
   }

   private void loadFavorites() {
      this.due = 0L;
      this.searchGeneration.incrementAndGet();
      this.clearStations();
      var var1 = this.modClient.getFavorites();
      if (var1.isEmpty()) {
         this.addStation(RadioModClient.t("Brak ulubionych.", "No favorites yet."), "", "");
         this.addStation(RadioModClient.t("Kliknij gwiazdke przy stacji, aby ja dodac.", "Star a station to add it here."), "", "");
      } else {
         for(RadioModClient.FavoriteStation var3 : var1) {
            this.addStation(var3.name, var3.url, var3.favicon);
         }

      }
   }

   private static record Station(String name, String url, String favicon) {
   }

   private static record FilterOption(String name, String value) {
   }
}
