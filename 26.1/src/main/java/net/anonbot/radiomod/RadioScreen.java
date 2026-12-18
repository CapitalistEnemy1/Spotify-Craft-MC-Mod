package net.anonbot.radiomod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.neonlyrics.gui.LyricsScreen;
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
import net.minecraft.client.renderer.RenderPipelines;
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

   public RadioScreen(RadioModClient modClient) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Menu Radia Internetowego", "Internet Radio Menu"));
      this.modClient = modClient;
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
      int centerX = this.width / 2;
      String titleText = this.showFavoritesMode ? RadioModClient.t("Moje Ulubione Stacje", "My Favorite Stations") : RadioModClient.t("Menu Radia Internetowego", "Internet Radio Menu");
      this.titleWidget = new StringWidget(Component.literal(titleText), this.font);
      this.titleWidget.setPosition((this.width - this.titleWidget.getWidth()) / 2, 10);
      this.addRenderableWidget(this.titleWidget);
      this.searchBox = new EditBox(this.font, centerX - 150, 30, 140, 20, RadioModClient.tc("Szukaj stacji...", "Search stations..."));
      this.addRenderableWidget(this.searchBox);
      this.searchButton = Button.builder(RadioModClient.tc("Szukaj", "Search"), (button) -> this.performSearch(this.searchBox.getValue())).bounds(centerX - 5, 30, 70, 20).build();
      this.addRenderableWidget(this.searchButton);
      this.addRenderableWidget(Button.builder(RadioModClient.tc("★ Ulubione", "★ Favorites"), (button) -> {
         this.showFavoritesMode = !this.showFavoritesMode;
         if (this.showFavoritesMode) {
            button.setMessage(RadioModClient.tc("\ud83d\udd0d Szukaj", "\ud83d\udd0d Search"));
            this.searchBox.visible = false;
            this.searchButton.visible = false;
            this.countryDropdown.visible = false;
            this.genreDropdown.visible = false;
            this.loadFavorites();
         } else {
            button.setMessage(RadioModClient.tc("★ Ulubione", "★ Favorites"));
            this.searchBox.visible = true;
            this.searchButton.visible = true;
            this.countryDropdown.visible = true;
            this.genreDropdown.visible = true;
            this.performSearch(this.searchBox.getValue());
         }

      }).bounds(centerX + 70, 30, 80, 20).build());
      this.countryDropdown = new DropdownWidget(centerX - 150, 55, 145, 20, RadioModClient.t("Kraj: ", "Country: "), COUNTRIES, 0, () -> this.performSearch(this.searchBox.getValue()));
      this.addRenderableWidget(this.countryDropdown);
      this.genreDropdown = new DropdownWidget(centerX + 5, 55, 145, 20, RadioModClient.t("Gatunek: ", "Genre: "), GENRES, 0, () -> this.performSearch(this.searchBox.getValue()));
      this.addRenderableWidget(this.genreDropdown);
      this.listWidget = new StationListWidget(this.minecraft, this.width, this.height - 165, 85, 25);
      this.addRenderableWidget(this.listWidget);
      this.performSearch("");
      int bottomButtonsY = this.height - 52;
      int bW = 100;
      int bGap = 5;
      int totalW = bW * 3 + bGap * 2;
      int bStartX = centerX - totalW / 2;
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⏹ Wylacz Radio", "⏹ Stop Radio"), (button) -> this.modClient.stopRadio()).bounds(bStartX, bottomButtonsY, bW, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("\ud83c\udfb5 Historia", "\ud83c\udfb5 History"), (button) -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(new RadioHistoryScreen(this.modClient, this));
         }

      }).bounds(bStartX + bW + bGap, bottomButtonsY, bW, 20).build());
      this.addRenderableWidget(new VolumeSlider(bStartX + (bW + bGap) * 2, bottomButtonsY, bW, 20, Component.empty(), (double)this.modClient.getVolume()));
      int bW2 = (totalW - bGap) / 2;
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⚙ Ustawienia", "⚙ Settings"), (button) -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(new RadioSettingsScreen(this.modClient, this));
         }

      }).bounds(bStartX, bottomButtonsY + 25, bW2, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Zamknij Menu", "Close Menu"), (button) -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(new LyricsScreen(LyricsScreen.Page.SKY));
         }

      }).bounds(bStartX + bW2 + bGap, bottomButtonsY + 25, bW2, 20).build());
   }

   private void drawMarqueeText(GuiGraphicsExtractor context, Component text, int x, int y, int width, boolean isHovered) {
      ActiveTextCollector collector = context.textRenderer();
      String raw = text.getString();
      int textWidth = this.font.width(raw);
      if (textWidth <= width) {
         collector.accept(x, y, text);
      } else if (isHovered) {
         long time = System.currentTimeMillis();
         double speed = 0.08;
         int overflow = textWidth - width;
         int totalScroll = overflow + 100;
         int offset = (int)((double)time * speed % (double)(totalScroll * 2));
         int scrollX = offset;
         if (offset > totalScroll) {
            scrollX = totalScroll * 2 - offset;
         }

         scrollX = Math.max(0, Math.min(scrollX, overflow));
         ActiveTextCollector.Parameters var10000 = collector.defaultParameters();
         int var10003 = x + width;
         Objects.requireNonNull(this.font);
         ActiveTextCollector.Parameters params = var10000.withScissor(x, y, var10003, y + 9);
         collector.accept(TextAlignment.LEFT, x - scrollX, y, params, text);
      } else {
         String var21 = this.font.plainSubstrByWidth(raw, width - this.font.width("..."));
         String cut = var21 + "...";
         collector.accept(x, y, Component.literal(cut));
      }

   }

   private void performSearch(String query) {
      int myGen = this.searchGeneration.incrementAndGet();
      this.listWidget.clearStations();
      this.listWidget.addStation(RadioModClient.t("Pobieranie stacji...", "Downloading stations..."), "", "");
      CompletableFuture.runAsync(() -> {
         try {
            String apiUrl = "https://all.api.radio-browser.info/json/stations/search?limit=50&hidebroken=true&order=clickcount&reverse=true&codec=MP3";
            FilterOption currentCountry = this.countryDropdown != null ? this.countryDropdown.getSelected() : COUNTRIES[0];
            FilterOption currentGenre = this.genreDropdown != null ? this.genreDropdown.getSelected() : GENRES[0];
            if (!currentCountry.value().isEmpty()) {
               apiUrl = apiUrl + "&countrycode=" + currentCountry.value();
            }

            if (!currentGenre.value().isEmpty()) {
               apiUrl = apiUrl + "&tag=" + URLEncoder.encode(currentGenre.value(), StandardCharsets.UTF_8);
            }

            if (!query.trim().isEmpty()) {
               apiUrl = apiUrl + "&name=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
            }

            HttpRequest request = HttpRequest.newBuilder().uri(URI.create(apiUrl)).timeout(Duration.ofSeconds(10L)).header("User-Agent", "MinecraftRadioMod/1.0").GET().build();
            HttpResponse<String> response = RadioModClient.HTTP_CLIENT.send(request, BodyHandlers.ofString());
            JsonArray array = JsonParser.parseString((String)response.body()).getAsJsonArray();
            Minecraft.getInstance().execute(() -> {
               if (myGen == this.searchGeneration.get()) {
                  this.listWidget.clearStations();
                  if (array.isEmpty()) {
                     this.listWidget.addStation(RadioModClient.t("Brak wynikow.", "No results found."), "", "");
                  } else {
                     for(JsonElement element : array) {
                        JsonObject obj = element.getAsJsonObject();
                        String stationName = obj.has("name") && !obj.get("name").isJsonNull() ? obj.get("name").getAsString().trim() : "Nieznana Stacja";
                        String streamUrl = obj.has("url_resolved") && !obj.get("url_resolved").isJsonNull() ? obj.get("url_resolved").getAsString() : "";
                        String faviconUrl = obj.has("favicon") && !obj.get("favicon").isJsonNull() ? obj.get("favicon").getAsString() : "";
                        if (!streamUrl.isEmpty()) {
                           this.listWidget.addStation(stationName, streamUrl, faviconUrl);
                        }
                     }
                  }

               }
            });
         } catch (Exception e) {
            PrintStream var10000 = System.err;
            String var10001 = e.getClass().getSimpleName();
            var10000.println("[RadioMod] Blad wyszukiwania stacji: " + var10001 + " - " + e.getMessage());
            String errType = e.getClass().getSimpleName();
            Minecraft.getInstance().execute(() -> {
               if (myGen == this.searchGeneration.get()) {
                  this.listWidget.clearStations();
                  this.listWidget.addStation(RadioModClient.t("Blad internetu: ", "Internet error: ") + errType, "", "");
               }
            });
         }

      });
   }

   void loadFavorites() {
      this.listWidget.clearStations();
      List<RadioModClient.FavoriteStation> favs = this.modClient.getFavorites();
      if (favs.isEmpty()) {
         this.listWidget.addStation(RadioModClient.t("Brak ulubionych.", "No favorites yet."), "", "");
         this.listWidget.addStation(RadioModClient.t("Kliknij gwiazdke [☆] przy stacji, aby ja dodac!", "Click the star [☆] to add one!"), "", "");
      } else {
         for(RadioModClient.FavoriteStation fs : favs) {
            this.listWidget.addStation(fs.name, fs.url, fs.favicon);
         }
      }

   }

   public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTick) {
      context.fillGradient(0, 0, this.width, this.height, -1073081328, -821752566);
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTick) {
      String titleText = this.showFavoritesMode ? RadioModClient.t("Moje Ulubione Stacje", "My Favorite Stations") : RadioModClient.t("Menu Radia Internetowego", "Internet Radio Menu");
      if (this.titleWidget != null && !this.titleWidget.getMessage().getString().equals(titleText)) {
         this.titleWidget.setMessage(Component.literal(titleText));
      }

      String currentSong = this.modClient.getLastSongName();
      if (currentSong != null && !currentSong.isEmpty()) {
         String songText = "♪ " + currentSong;
         int barWidth = 310;
         int barX = this.width / 2 - barWidth / 2;
         int barY = this.height - 75;
         int barHeight = 20;
         context.fill(barX, barY, barX + barWidth, barY + barHeight, -871753710);
         context.fill(barX, barY, barX + barWidth, barY + 1, -10754917);
         context.fill(barX, barY + barHeight - 1, barX + barWidth, barY + barHeight, -10754917);
         context.fill(barX, barY, barX + 1, barY + barHeight, -10754917);
         context.fill(barX + barWidth - 1, barY, barX + barWidth, barY + barHeight, -10754917);
         String artworkUrl = this.modClient.getCurrentArtworkUrl();
         int iconSize = 55;
         if (artworkUrl != null && !artworkUrl.isEmpty()) {
            Identifier artIcon = RadioModClient.getIcon(artworkUrl);
            Identifier displayIcon = artIcon != null ? artIcon : RadioModClient.FALLBACK_ICON;
            context.fill(barX - iconSize - 4, barY, barX - 2, barY + iconSize, -871753710);
            context.fill(barX - iconSize - 4, barY, barX - 2, barY + 1, -10754917);
            context.fill(barX - iconSize - 4, barY + iconSize - 1, barX - 2, barY + iconSize, -10754917);
            context.fill(barX - iconSize - 4, barY, barX - iconSize - 3, barY + iconSize, -10754917);
            context.fill(barX - 3, barY, barX - 2, barY + iconSize, -10754917);
            context.blit(RenderPipelines.GUI_TEXTURED, displayIcon, barX - iconSize - 3, barY, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize);
         }

         Objects.requireNonNull(this.font);
         int textY = barY + (barHeight - 9) / 2;
         this.drawMarqueeText(context, Component.literal("§a" + songText), barX + 5, textY, barWidth - 10, true);
      }

      super.extractRenderState(context, mouseX, mouseY, partialTick);
      if (!this.showFavoritesMode) {
         if (this.countryDropdown != null) {
            this.countryDropdown.renderPopup(context, mouseX, mouseY);
         }

         if (this.genreDropdown != null) {
            this.genreDropdown.renderPopup(context, mouseX, mouseY);
         }
      }

   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bool) {
      if (!this.showFavoritesMode) {
         if (this.countryDropdown != null && this.countryDropdown.isOpen && this.countryDropdown.handlePopupClick(event.x(), event.y(), event.button())) {
            return true;
         }

         if (this.genreDropdown != null && this.genreDropdown.isOpen && this.genreDropdown.handlePopupClick(event.x(), event.y(), event.button())) {
            return true;
         }
      }

      return super.mouseClicked(event, bool);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      this.minecraft.setScreen(new LyricsScreen(LyricsScreen.Page.SKY));
   }

   private static record FilterOption(String name, String value) {
   }

   private class DropdownWidget extends AbstractButton {
      private final String prefix;
      private final FilterOption[] options;
      private int selectedIndex;
      public boolean isOpen;
      private final Runnable onChange;

      public DropdownWidget(int x, int y, int width, int height, String prefix, FilterOption[] options, int initialIndex, Runnable onChange) {
         super(x, y, width, height, Component.literal(prefix + options[initialIndex].name() + " ▼"));
         this.isOpen = false;
         this.prefix = prefix;
         this.options = options;
         this.selectedIndex = initialIndex;
         this.onChange = onChange;
      }

      public void onPress(InputWithModifiers modifiers) {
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

      protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
      }

      protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTick) {
         boolean isHovered = mouseX >= this.getX() && mouseX <= this.getX() + this.width && mouseY >= this.getY() && mouseY <= this.getY() + this.height;
         int bgColor = !this.active ? -13421773 : (isHovered ? -11184811 : -12303292);
         int borderColor = !this.active ? -11184811 : (isHovered ? -1 : -7829368);
         context.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.width - 1, this.getY() + this.height - 1, bgColor);
         context.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + 1, borderColor);
         context.fill(this.getX(), this.getY() + this.height - 1, this.getX() + this.width, this.getY() + this.height, borderColor);
         context.fill(this.getX(), this.getY(), this.getX() + 1, this.getY() + this.height, borderColor);
         context.fill(this.getX() + this.width - 1, this.getY(), this.getX() + this.width, this.getY() + this.height, borderColor);
         String arrow = this.isOpen ? "▲" : "▼";
         String var10000 = this.prefix;
         String btnText = var10000 + this.options[this.selectedIndex].name() + " " + arrow;
         String colorCode = !this.active ? "§8" : "§f";
         ActiveTextCollector coll = context.textRenderer();
         int var10001 = this.getX() + 5;
         int var10002 = this.getY();
         int var10003 = this.height;
         Objects.requireNonNull(RadioScreen.this.font);
         coll.accept(var10001, var10002 + (var10003 - 9) / 2, Component.literal(colorCode + btnText));
      }

      public FilterOption getSelected() {
         return this.options[this.selectedIndex];
      }

      public void renderPopup(GuiGraphicsExtractor context, int mouseX, int mouseY) {
         if (this.isOpen) {
            int itemHeight = 15;
            int popupHeight = this.options.length * itemHeight;
            context.fill(this.getX(), this.getY() + this.height, this.getX() + this.width, this.getY() + this.height + popupHeight, -301989888);
            context.fill(this.getX(), this.getY() + this.height, this.getX() + this.width, this.getY() + this.height + 1, -11184811);
            context.fill(this.getX(), this.getY() + this.height + popupHeight - 1, this.getX() + this.width, this.getY() + this.height + popupHeight, -11184811);
            context.fill(this.getX(), this.getY() + this.height, this.getX() + 1, this.getY() + this.height + popupHeight, -11184811);
            context.fill(this.getX() + this.width - 1, this.getY() + this.height, this.getX() + this.width, this.getY() + this.height + popupHeight, -11184811);

            for(int i = 0; i < this.options.length; ++i) {
               int itemY = this.getY() + this.height + i * itemHeight;
               boolean isHovered = mouseX >= this.getX() && mouseX <= this.getX() + this.width && mouseY >= itemY && mouseY < itemY + itemHeight;
               if (isHovered) {
                  context.fill(this.getX() + 1, itemY, this.getX() + this.width - 1, itemY + itemHeight, -11184811);
               }

               String code = i == this.selectedIndex ? "§e" : (isHovered ? "§f" : "§7");
               ActiveTextCollector coll = context.textRenderer();
               coll.accept(this.getX() + 5, itemY + 4, Component.literal(code + this.options[i].name()));
            }

         }
      }

      public boolean handlePopupClick(double mouseX, double mouseY, int button) {
         if (this.isOpen && button == 0) {
            int popupHeight = this.options.length * 15;
            if (mouseX >= (double)this.getX() && mouseX <= (double)(this.getX() + this.width) && mouseY >= (double)(this.getY() + this.height) && mouseY < (double)(this.getY() + this.height + popupHeight)) {
               int clickedIndex = (int)((mouseY - (double)(this.getY() + this.height)) / (double)15.0F);
               if (clickedIndex >= 0 && clickedIndex < this.options.length) {
                  this.selectedIndex = clickedIndex;
                  String var10001 = this.prefix;
                  this.setMessage(Component.literal(var10001 + this.options[this.selectedIndex].name() + " ▼"));
                  this.isOpen = false;
                  this.onChange.run();
                  return true;
               }
            }

            if (mouseX >= (double)this.getX() && mouseX <= (double)(this.getX() + this.width) && mouseY >= (double)this.getY() && mouseY < (double)(this.getY() + this.height)) {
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
      public StationListWidget(Minecraft mc, int width, int height, int y, int itemHeight) {
         super(mc, width, height, y, itemHeight);
      }

      public int getRowWidth() {
         return 310;
      }

      public void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTick) {
         context.enableScissor(this.getRowLeft(), this.getY(), this.getRowRight(), this.getBottom());
         List<StationEntry> entries = this.children();

         for(int i = 0; i < entries.size(); ++i) {
            StationEntry entry = (StationEntry)entries.get(i);
            boolean isHovered = mouseX >= this.getRowLeft() && mouseX <= this.getRowRight() && mouseY >= this.getRowTop(i) && mouseY < this.getRowBottom(i);
            entry.extractContent(context, mouseX, mouseY, isHovered, partialTick);
         }

         context.disableScissor();
      }

      public void clearStations() {
         super.clearEntries();
      }

      public void addStation(String name, String url, String favicon) {
         this.addEntry(new StationEntry(name, url, favicon));
      }

      private class StationEntry extends ObjectSelectionList.Entry<StationEntry> {
         final String name;
         final String url;
         final String favicon;

         StationEntry(String name, String url, String favicon) {
            super();
            this.name = name;
            this.url = url;
            this.favicon = favicon;
         }

         public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean isHovered, float partialTick) {
            List<StationEntry> entries = StationListWidget.this.children();
            int left = StationListWidget.this.getRowLeft();
            int top = StationListWidget.this.getRowTop(entries.indexOf(this));
            int width = StationListWidget.this.getRowWidth();
            int height = 25;
            if (isHovered && !this.url.isEmpty()) {
               context.fill(left, top, left + width, top + height, 1090519039);
            } else if (StationListWidget.this.getSelected() == this) {
               context.fill(left, top, left + width, top + height, 1619034240);
            }

            int textOffset = 5;
            if (!this.url.isEmpty()) {
               boolean isFav = RadioScreen.this.modClient.isFavorite(this.url);
               boolean isStarHovered = mouseX >= left && mouseX <= left + 15 && mouseY >= top && mouseY <= top + height;
               String star = isFav ? "§e★" : (isStarHovered ? "§f☆" : "§8☆");
               ActiveTextCollector collector = context.textRenderer();
               collector.accept(left + 5, top + 5, Component.literal(star));
               if (this.favicon != null && !this.favicon.isEmpty()) {
                  Identifier icon = RadioModClient.getIcon(this.favicon);
                  if (icon != null) {
                     context.blit(RenderPipelines.GUI_TEXTURED, icon, left + 20, top + 2, 0.0F, 0.0F, 20, 20, 20, 20);
                  } else {
                     context.blit(RenderPipelines.GUI_TEXTURED, RadioModClient.FALLBACK_ICON, left + 20, top + 2, 0.0F, 0.0F, 20, 20, 20, 20);
                  }
               } else {
                  context.blit(RenderPipelines.GUI_TEXTURED, RadioModClient.FALLBACK_ICON, left + 20, top + 2, 0.0F, 0.0F, 20, 20, 20, 20);
               }

               textOffset = 45;
            }

            boolean isSelected = StationListWidget.this.getSelected() == this;
            String colorCode = (!isHovered || this.url.isEmpty()) && !isSelected ? "§f" : "§e";
            RadioScreen.this.drawMarqueeText(context, Component.literal(colorCode + this.name), left + textOffset, top + 5, width - textOffset - 15, isHovered);
         }

         public boolean mouseClicked(MouseButtonEvent event, boolean bool) {
            if (this.url.isEmpty()) {
               return false;
            } else if (event.x() >= (double)StationListWidget.this.getRowLeft() && event.x() <= (double)(StationListWidget.this.getRowLeft() + 15)) {
               RadioScreen.this.modClient.toggleFavorite(this.name, this.url, this.favicon);
               if (RadioScreen.this.showFavoritesMode) {
                  RadioScreen.this.loadFavorites();
               }

               return true;
            } else if (event.button() == 0) {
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
      public VolumeSlider(int x, int y, int width, int height, Component title, double value) {
         super(x, y, width, height, title, value);
         this.updateMessage();
      }

      protected void updateMessage() {
         String var10001 = RadioModClient.t("Glosnosc: ", "Volume: ");
         this.setMessage(Component.literal(var10001 + Math.round(this.value * (double)100.0F) + "%"));
      }

      protected void applyValue() {
         RadioScreen.this.modClient.setVolume((float)this.value);
      }

      public void onRelease(MouseButtonEvent event) {
         super.onRelease(event);
         RadioScreen.this.modClient.saveConfig();
      }
   }
}
