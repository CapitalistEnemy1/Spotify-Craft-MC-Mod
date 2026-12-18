package net.anonbot.radiomod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.neonlyrics.gui.LyricsScreen;
import dev.neonlyrics.gui.RadioCompat;
import java.io.PrintStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class RadioScreen extends Screen {
   final RadioModClient modClient;
   private StationListWidget listWidget;
   private StringWidget titleWidget;
   private EditBox searchBox;
   private Button searchButton;
   private DropdownWidget countryDropdown;
   private DropdownWidget genreDropdown;
   boolean showFavoritesMode = false;
   private final AtomicInteger searchGeneration = new AtomicInteger(0);
   private static final FilterOption[] COUNTRIES = new FilterOption[]{new FilterOption(RadioModClient.t("Cala Swiat", "Worldwide"), ""), new FilterOption(RadioModClient.t("Polska", "Poland"), "PL"), new FilterOption("USA", "US"), new FilterOption(RadioModClient.t("W. Brytania", "UK"), "GB"), new FilterOption(RadioModClient.t("Niemcy", "Germany"), "DE"), new FilterOption(RadioModClient.t("Francja", "France"), "FR"), new FilterOption(RadioModClient.t("Wlochy", "Italy"), "IT"), new FilterOption(RadioModClient.t("Japonia", "Japan"), "JP")};
   private static final FilterOption[] GENRES = new FilterOption[]{new FilterOption(RadioModClient.t("Wszystkie", "All"), ""), new FilterOption("Pop", "pop"), new FilterOption("Rock", "rock"), new FilterOption("Hip Hop", "hiphop"), new FilterOption("Electronic", "electronic"), new FilterOption("Jazz", "jazz"), new FilterOption("Classical", "classical"), new FilterOption("News", "news")};

   public RadioScreen(RadioModClient var1) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Menu Radia Internetowego", "Internet Radio Menu"));
      this.modClient = var1;
   }

   protected void init() {
      this.clearWidgets();
      this.rebuildUI();
   }

   protected void rebuildWidgets() {
      this.clearWidgets();
      this.rebuildUI();
   }

   private void rebuildUI() {
      int var1 = this.width / 2;
      String var2 = this.showFavoritesMode ? RadioModClient.t("Moje Ulubione Stacje", "My Favorite Stations") : RadioModClient.t("Menu Radia Internetowego", "Internet Radio Menu");
      this.titleWidget = new StringWidget(Component.literal(var2), this.font);
      this.titleWidget.setPosition((this.width - this.titleWidget.getWidth()) / 2, 10);
      this.addRenderableWidget(this.titleWidget);
      this.searchBox = new EditBox(this.font, var1 - 150, 30, 140, 20, RadioModClient.tc("Szukaj stacji...", "Search stations..."));
      this.addRenderableWidget(this.searchBox);
      this.searchButton = Button.builder(RadioModClient.tc("Szukaj", "Search"), (var1x) -> this.performSearch(this.searchBox.getValue())).bounds(var1 - 5, 30, 70, 20).build();
      this.addRenderableWidget(this.searchButton);
      this.addRenderableWidget(Button.builder(RadioModClient.tc("★ Ulubione", "★ Favorites"), (var1x) -> {
         this.showFavoritesMode = !this.showFavoritesMode;
         if (this.showFavoritesMode) {
            var1x.setMessage(RadioModClient.tc("\ud83d\udd0d Szukaj", "\ud83d\udd0d Search"));
            this.searchBox.visible = false;
            this.searchButton.visible = false;
            this.countryDropdown.visible = false;
            this.genreDropdown.visible = false;
            this.loadFavorites();
         } else {
            var1x.setMessage(RadioModClient.tc("★ Ulubione", "★ Favorites"));
            this.searchBox.visible = true;
            this.searchButton.visible = true;
            this.countryDropdown.visible = true;
            this.genreDropdown.visible = true;
            this.performSearch(this.searchBox.getValue());
         }

      }).bounds(var1 + 70, 30, 80, 20).build());
      this.countryDropdown = new DropdownWidget(var1 - 150, 55, 145, 20, RadioModClient.t("Kraj: ", "Country: "), COUNTRIES, 0, () -> this.performSearch(this.searchBox.getValue()));
      this.addRenderableWidget(this.countryDropdown);
      this.genreDropdown = new DropdownWidget(var1 + 5, 55, 145, 20, RadioModClient.t("Gatunek: ", "Genre: "), GENRES, 0, () -> this.performSearch(this.searchBox.getValue()));
      this.addRenderableWidget(this.genreDropdown);
      this.listWidget = new StationListWidget(this.minecraft, this.width, this.height - 165, 85, 25);
      this.addRenderableWidget(this.listWidget);
      this.performSearch("");
      int var3 = this.height - 52;
      byte var4 = 100;
      byte var5 = 5;
      int var6 = var4 * 3 + var5 * 2;
      int var7 = var1 - var6 / 2;
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⏹ Wylacz Radio", "⏹ Stop Radio"), (var1x) -> this.modClient.stopRadio()).bounds(var7, var3, var4, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("\ud83c\udfb5 Historia", "\ud83c\udfb5 History"), (var1x) -> {
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new RadioHistoryScreen(this.modClient, this));
         }

      }).bounds(var7 + var4 + var5, var3, var4, 20).build());
      this.addRenderableWidget(new VolumeSlider(var7 + (var4 + var5) * 2, var3, var4, 20, Component.empty(), (double)this.modClient.getVolume()));
      int var8 = (var6 - var5) / 2;
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⚙ Ustawienia", "⚙ Settings"), (var1x) -> {
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new RadioSettingsScreen(this.modClient, this));
         }

      }).bounds(var7, var3 + 25, var8, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Zamknij Menu", "Close Menu"), (var1x) -> {
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new LyricsScreen(LyricsScreen.Page.SKY));
         }

      }).bounds(var7 + var8 + var5, var3 + 25, var8, 20).build());
   }

   private void drawMarqueeText(GuiGraphicsExtractor var1, Component var2, int var3, int var4, int var5, boolean var6) {
      ActiveTextCollector var7 = var1.textRenderer();
      String var8 = var2.getString();
      int var9 = this.font.width(var8);
      if (var9 <= var5) {
         var7.accept(var3, var4, var2);
      } else if (var6) {
         long var10 = System.currentTimeMillis();
         double var12 = 0.08;
         int var14 = var9 - var5;
         int var15 = var14 + 100;
         int var16 = (int)((double)var10 * var12 % (double)(var15 * 2));
         int var17 = var16;
         if (var16 > var15) {
            var17 = var15 * 2 - var16;
         }

         var17 = Math.max(0, Math.min(var17, var14));
         ActiveTextCollector.Parameters var10000 = var7.defaultParameters();
         int var10003 = var3 + var5;
         Objects.requireNonNull(this.font);
         ActiveTextCollector.Parameters var18 = var10000.withScissor(var3, var4, var10003, var4 + 9);
         var7.accept(TextAlignment.LEFT, var3 - var17, var4, var18, var2);
      } else {
         String var21 = this.font.plainSubstrByWidth(var8, var5 - this.font.width("..."));
         String var19 = var21 + "...";
         var7.accept(var3, var4, Component.literal(var19));
      }

   }

   private void performSearch(String var1) {
      int var2 = this.searchGeneration.incrementAndGet();
      this.listWidget.clearStations();
      this.listWidget.addStation(RadioModClient.t("Pobieranie stacji...", "Downloading stations..."), "", "");
      CompletableFuture.runAsync(() -> {
         try {
            String var3 = "https://all.api.radio-browser.info/json/stations/search?limit=50&hidebroken=true&order=clickcount&reverse=true&codec=MP3";
            FilterOption var10 = this.countryDropdown != null ? this.countryDropdown.getSelected() : COUNTRIES[0];
            FilterOption var5 = this.genreDropdown != null ? this.genreDropdown.getSelected() : GENRES[0];
            if (!var10.value().isEmpty()) {
               var3 = var3 + "&countrycode=" + var10.value();
            }

            if (!var5.value().isEmpty()) {
               var3 = var3 + "&tag=" + URLEncoder.encode(var5.value(), StandardCharsets.UTF_8);
            }

            if (!var1.trim().isEmpty()) {
               var3 = var3 + "&name=" + URLEncoder.encode(var1, StandardCharsets.UTF_8);
            }

            HttpRequest var6 = HttpRequest.newBuilder().uri(URI.create(var3)).timeout(Duration.ofSeconds(10L)).header("User-Agent", "MinecraftRadioMod/1.0").GET().build();
            HttpResponse var7 = RadioModClient.HTTP_CLIENT.send(var6, BodyHandlers.ofString());
            JsonArray var8 = JsonParser.parseString((String)var7.body()).getAsJsonArray();
            Minecraft.getInstance().execute(() -> {
               if (var2 == this.searchGeneration.get()) {
                  this.listWidget.clearStations();
                  if (var8.isEmpty()) {
                     this.listWidget.addStation(RadioModClient.t("Brak wynikow.", "No results found."), "", "");
                  } else {
                     for(JsonElement var4 : var8) {
                        JsonObject entry = var4.getAsJsonObject();
                        String name = entry.has("name") && !entry.get("name").isJsonNull() ? entry.get("name").getAsString().trim() : "Nieznana Stacja";
                        String url = entry.has("url_resolved") && !entry.get("url_resolved").isJsonNull() ? entry.get("url_resolved").getAsString() : "";
                        String var8x = entry.has("favicon") && !entry.get("favicon").isJsonNull() ? entry.get("favicon").getAsString() : "";
                        if (!url.isEmpty()) {
                           this.listWidget.addStation(name, url, var8x);
                        }
                     }
                  }

               }
            });
         } catch (Exception var9) {
            PrintStream var10000 = System.err;
            String var10001 = var9.getClass().getSimpleName();
            var10000.println("[RadioMod] Blad wyszukiwania stacji: " + var10001 + " - " + var9.getMessage());
            String var4 = var9.getClass().getSimpleName();
            Minecraft.getInstance().execute(() -> {
               if (var2 == this.searchGeneration.get()) {
                  this.listWidget.clearStations();
                  this.listWidget.addStation(RadioModClient.t("Blad internetu: ", "Internet error: ") + var4, "", "");
               }
            });
         }

      });
   }

   void loadFavorites() {
      this.listWidget.clearStations();
      var var1 = this.modClient.getFavorites();
      if (var1.isEmpty()) {
         this.listWidget.addStation(RadioModClient.t("Brak ulubionych.", "No favorites yet."), "", "");
         this.listWidget.addStation(RadioModClient.t("Kliknij gwiazdke [☆] przy stacji, aby ja dodac!", "Click the star [☆] to add one!"), "", "");
      } else {
         for(RadioModClient.FavoriteStation var3 : var1) {
            this.listWidget.addStation(var3.name, var3.url, var3.favicon);
         }
      }

   }

   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      var1.fillGradient(0, 0, this.width, this.height, -1073081328, -821752566);
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      String var5 = this.showFavoritesMode ? RadioModClient.t("Moje Ulubione Stacje", "My Favorite Stations") : RadioModClient.t("Menu Radia Internetowego", "Internet Radio Menu");
      if (this.titleWidget != null && !this.titleWidget.getMessage().getString().equals(var5)) {
         this.titleWidget.setMessage(Component.literal(var5));
      }

      String var6 = this.modClient.getLastSongName();
      if (var6 != null && !var6.isEmpty()) {
         String var7 = "♪ " + var6;
         short var8 = 310;
         int var9 = this.width / 2 - var8 / 2;
         int var10 = this.height - 75;
         byte var11 = 20;
         var1.fill(var9, var10, var9 + var8, var10 + var11, -871753710);
         var1.fill(var9, var10, var9 + var8, var10 + 1, -10754917);
         var1.fill(var9, var10 + var11 - 1, var9 + var8, var10 + var11, -10754917);
         var1.fill(var9, var10, var9 + 1, var10 + var11, -10754917);
         var1.fill(var9 + var8 - 1, var10, var9 + var8, var10 + var11, -10754917);
         String var12 = this.modClient.getCurrentArtworkUrl();
         byte var13 = 55;
         if (var12 != null && !var12.isEmpty()) {
            Identifier var14 = RadioModClient.getIcon(var12);
            Identifier var15 = var14 != null ? var14 : RadioModClient.FALLBACK_ICON;
            var1.fill(var9 - var13 - 4, var10, var9 - 2, var10 + var13, -871753710);
            var1.fill(var9 - var13 - 4, var10, var9 - 2, var10 + 1, -10754917);
            var1.fill(var9 - var13 - 4, var10 + var13 - 1, var9 - 2, var10 + var13, -10754917);
            var1.fill(var9 - var13 - 4, var10, var9 - var13 - 3, var10 + var13, -10754917);
            var1.fill(var9 - 3, var10, var9 - 2, var10 + var13, -10754917);
            var1.blit(GuiPipeline.TEXTURED, var15, var9 - var13 - 3, var10, 0.0F, 0.0F, var13, var13, var13, var13);
         }

         Objects.requireNonNull(this.font);
         int var16 = var10 + (var11 - 9) / 2;
         this.drawMarqueeText(var1, Component.literal("§a" + var7), var9 + 5, var16, var8 - 10, true);
      }

      super.extractRenderState(var1);
      if (!this.showFavoritesMode) {
         if (this.countryDropdown != null) {
            this.countryDropdown.renderPopup(var1, var2, var3);
         }

         if (this.genreDropdown != null) {
            this.genreDropdown.renderPopup(var1, var2, var3);
         }
      }

   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (!this.showFavoritesMode) {
         if (this.countryDropdown != null && this.countryDropdown.isOpen && this.countryDropdown.handlePopupClick(var1.x(), var1.y(), var1.button())) {
            return true;
         }

         if (this.genreDropdown != null && this.genreDropdown.isOpen && this.genreDropdown.handlePopupClick(var1.x(), var1.y(), var1.button())) {
            return true;
         }
      }

      return super.mouseClicked(var1, var2);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      RadioCompat.setScreen(this.minecraft, new LyricsScreen(LyricsScreen.Page.SKY));
   }

   public void extractBackground(GuiGraphicsExtractor var1) {
      this.extractBackground(var1, var1.mouseX(), var1.mouseY(), var1.partialTicks());
   }

   public void extractRenderState(GuiGraphicsExtractor var1) {
      this.extractRenderState(var1, var1.mouseX(), var1.mouseY(), var1.partialTicks());
   }

   private static record FilterOption(String name, String value) {
   }

   private class DropdownWidget extends AbstractButton {
      private final String prefix;
      private final FilterOption[] options;
      private int selectedIndex;
      public boolean isOpen;
      private final Runnable onChange;

      public DropdownWidget(int var2, int var3, int var4, int var5, String var6, FilterOption[] var7, int var8, Runnable var9) {
         super(var2, var3, var4, var5, Component.literal(var6 + var7[var8].name() + " ▼"));
         this.isOpen = false;
         this.prefix = var6;
         this.options = var7;
         this.selectedIndex = var8;
         this.onChange = var9;
      }

      public void onPress(InputWithModifiers var1) {
         if (!this.isOpen) {
            if (RadioScreen.this.countryDropdown != null && RadioScreen.this.countryDropdown != this) {
               RadioScreen.this.countryDropdown.isOpen = false;
            }

            if (RadioScreen.this.genreDropdown != null && RadioScreen.this.genreDropdown != this) {
               RadioScreen.this.genreDropdown.isOpen = false;
            }
         }

         this.isOpen = !this.isOpen;
      }

      protected void updateWidgetNarration(NarrationElementOutput var1) {
      }

      protected void extractContents(GuiGraphicsExtractor g) {
         extractContents(g, g.mouseX(), g.mouseY(), g.partialTicks());
      }

      protected void extractContents(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         boolean var5 = var2 >= this.getX() && var2 <= this.getX() + this.width && var3 >= this.getY() && var3 <= this.getY() + this.height;
         int var6 = !this.active ? -13421773 : (var5 ? -11184811 : -12303292);
         int var7 = !this.active ? -11184811 : (var5 ? -1 : -7829368);
         var1.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1, var6);
         var1.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + 1, var7);
         var1.fill(this.getX(), this.getY() + this.height - 1, this.getX() + this.width, this.getY() + this.height, var7);
         var1.fill(this.getX(), this.getY(), this.getX() + 1, this.getY() + this.height, var7);
         var1.fill(this.getX() + this.width - 1, this.getY(), this.getX() + this.width, this.getY() + this.height, var7);
         String var8 = this.isOpen ? "▲" : "▼";
         String var10000 = this.prefix;
         String var9 = var10000 + this.options[this.selectedIndex].name() + " " + var8;
         String var10 = !this.active ? "§8" : "§f";
         ActiveTextCollector var11 = var1.textRenderer();
         int var10001 = this.getX() + 5;
         int var10002 = this.getY();
         int var10003 = this.height;
         Objects.requireNonNull(RadioScreen.this.font);
         var11.accept(var10001, var10002 + (var10003 - 9) / 2, Component.literal(var10 + var9));
      }

      public FilterOption getSelected() {
         return this.options[this.selectedIndex];
      }

      public void renderPopup(GuiGraphicsExtractor var1, int var2, int var3) {
         if (this.isOpen) {
            byte var4 = 15;
            int var5 = this.options.length * var4;
            var1.fill(this.getX(), this.getY() + this.height, this.getX() + this.width, this.getY() + this.height + var5, -301989888);
            var1.fill(this.getX(), this.getY() + this.height, this.getX() + this.width, this.getY() + this.height + 1, -11184811);
            var1.fill(this.getX(), this.getY() + this.height + var5 - 1, this.getX() + this.width, this.getY() + this.height + var5, -11184811);
            var1.fill(this.getX(), this.getY() + this.height, this.getX() + 1, this.getY() + this.height + var5, -11184811);
            var1.fill(this.getX() + this.width - 1, this.getY() + this.height, this.getX() + this.width, this.getY() + this.height + var5, -11184811);

            for(int var6 = 0; var6 < this.options.length; ++var6) {
               int var7 = this.getY() + this.height + var6 * var4;
               boolean var8 = var2 >= this.getX() && var2 <= this.getX() + this.width && var3 >= var7 && var3 < var7 + var4;
               if (var8) {
                  var1.fill(this.getX() + 1, var7, this.getX() + this.width - 1, var7 + var4, -11184811);
               }

               String var9 = var6 == this.selectedIndex ? "§e" : (var8 ? "§f" : "§7");
               ActiveTextCollector var10 = var1.textRenderer();
               var10.accept(this.getX() + 5, var7 + 4, Component.literal(var9 + this.options[var6].name()));
            }

         }
      }

      public boolean handlePopupClick(double var1, double var3, int var5) {
         if (this.isOpen && var5 == 0) {
            int var6 = this.options.length * 15;
            if (var1 >= (double)this.getX() && var1 <= (double)(this.getX() + this.width) && var3 >= (double)(this.getY() + this.height) && var3 < (double)(this.getY() + this.height + var6)) {
               int var7 = (int)((var3 - (double)(this.getY() + this.height)) / (double)15.0F);
               if (var7 >= 0 && var7 < this.options.length) {
                  this.selectedIndex = var7;
                  String var10001 = this.prefix;
                  this.setMessage(Component.literal(var10001 + this.options[this.selectedIndex].name() + " ▼"));
                  this.isOpen = false;
                  this.onChange.run();
                  return true;
               }
            }

            if (var1 >= (double)this.getX() && var1 <= (double)(this.getX() + this.width) && var3 >= (double)this.getY() && var3 < (double)(this.getY() + this.height)) {
               return false;
            } else {
               this.isOpen = false;
               return true;
            }
         } else {
            return false;
         }
      }
   }

   private class StationListWidget extends ObjectSelectionList<StationListWidget.StationEntry> {
      public StationListWidget(Minecraft var2, int var3, int var4, int var5, int var6) {
         super(var2, var3, var4, var5, var6);
      }

      public int getRowWidth() {
         return 310;
      }

      public void extractWidgetRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         var1.enableScissor(this.getRowLeft(), this.getY(), this.getRowRight(), this.getBottom());
         List var5 = this.children();

         for(int var6 = 0; var6 < var5.size(); ++var6) {
            StationEntry var7 = (StationEntry)var5.get(var6);
            boolean var8 = var2 >= this.getRowLeft() && var2 <= this.getRowRight() && var3 >= this.getRowTop(var6) && var3 < this.getRowBottom(var6);
            var7.extractContent(var1, var2, var3, var8, var4);
         }

         var1.disableScissor();
      }

      public void clearStations() {
         super.clearEntries();
      }

      public void addStation(String var1, String var2, String var3) {
         this.addEntry(new StationEntry(var1, var2, var3));
      }

      private class StationEntry extends ObjectSelectionList.Entry<StationEntry> {
         final String name;
         final String url;
         final String favicon;

         StationEntry(String var2, String var3, String var4) {
            super();
            this.name = var2;
            this.url = var3;
            this.favicon = var4;
         }

         public void extractContent(GuiGraphicsExtractor g, boolean hovered) {
            extractContent(g, g.mouseX(), g.mouseY(), hovered, g.partialTicks());
         }

         public void extractContent(GuiGraphicsExtractor var1, int var2, int var3, boolean var4, float var5) {
            List var6 = StationListWidget.this.children();
            int var7 = StationListWidget.this.getRowLeft();
            int var8 = StationListWidget.this.getRowTop(var6.indexOf(this));
            int var9 = StationListWidget.this.getRowWidth();
            byte var10 = 25;
            if (var4 && !this.url.isEmpty()) {
               var1.fill(var7, var8, var7 + var9, var8 + var10, 1090519039);
            } else if (StationListWidget.this.getSelected() == this) {
               var1.fill(var7, var8, var7 + var9, var8 + var10, 1619034240);
            }

            byte var11 = 5;
            if (!this.url.isEmpty()) {
               boolean var12 = RadioScreen.this.modClient.isFavorite(this.url);
               boolean var13 = var2 >= var7 && var2 <= var7 + 15 && var3 >= var8 && var3 <= var8 + var10;
               String var14 = var12 ? "§e★" : (var13 ? "§f☆" : "§8☆");
               ActiveTextCollector var15 = var1.textRenderer();
               var15.accept(var7 + 5, var8 + 5, Component.literal(var14));
               if (this.favicon != null && !this.favicon.isEmpty()) {
                  Identifier var16 = RadioModClient.getIcon(this.favicon);
                  if (var16 != null) {
                     var1.blit(GuiPipeline.TEXTURED, var16, var7 + 20, var8 + 2, 0.0F, 0.0F, 20, 20, 20, 20);
                  } else {
                     var1.blit(GuiPipeline.TEXTURED, RadioModClient.FALLBACK_ICON, var7 + 20, var8 + 2, 0.0F, 0.0F, 20, 20, 20, 20);
                  }
               } else {
                  var1.blit(GuiPipeline.TEXTURED, RadioModClient.FALLBACK_ICON, var7 + 20, var8 + 2, 0.0F, 0.0F, 20, 20, 20, 20);
               }

               var11 = 45;
            }

            boolean var17 = StationListWidget.this.getSelected() == this;
            String var18 = (!var4 || this.url.isEmpty()) && !var17 ? "§f" : "§e";
            RadioScreen.this.drawMarqueeText(var1, Component.literal(var18 + this.name), var7 + var11, var8 + 5, var9 - var11 - 15, var4);
         }

         public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
            if (this.url.isEmpty()) {
               return false;
            } else if (var1.x() >= (double)StationListWidget.this.getRowLeft() && var1.x() <= (double)(StationListWidget.this.getRowLeft() + 15)) {
               RadioScreen.this.modClient.toggleFavorite(this.name, this.url, this.favicon);
               if (RadioScreen.this.showFavoritesMode) {
                  RadioScreen.this.loadFavorites();
               }

               return true;
            } else if (var1.button() == 0) {
               StationListWidget.this.setSelected(this);
               RadioScreen.this.modClient.playStation(this.name, this.url, this.favicon);
               return true;
            } else {
               return false;
            }
         }

         public Component getNarration() {
            return Component.literal(this.name);
         }
      }
   }

   private class VolumeSlider extends AbstractSliderButton {
      public VolumeSlider(int var2, int var3, int var4, int var5, Component var6, double var7) {
         super(var2, var3, var4, var5, var6, var7);
         this.updateMessage();
      }

      protected void updateMessage() {
         String var10001 = RadioModClient.t("Glosnosc: ", "Volume: ");
         this.setMessage(Component.literal(var10001 + Math.round(this.value * (double)100.0F) + "%"));
      }

      protected void applyValue() {
         RadioScreen.this.modClient.setVolume((float)this.value);
      }

      public void onRelease(MouseButtonEvent var1) {
         super.onRelease(var1);
         RadioScreen.this.modClient.saveConfig();
      }
   }
}
