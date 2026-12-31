package net.anonbot.radiomod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class RadioSettingsScreen extends Screen {
   private final RadioModClient modClient;
   private final Screen parentScreen;

   public RadioSettingsScreen(RadioModClient modClient, Screen parentScreen) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Ustawienia Radia", "Radio Settings"));
      this.modClient = modClient;
      this.parentScreen = parentScreen;
   }

   protected void init() {
      super.init();
      int cx = this.width / 2;
      int cy = this.height / 2;
      String on = RadioModClient.t("§aWLACZONE", "§aON");
      String off = RadioModClient.t("§cWYLACZONE", "§cOFF");
      String var10001 = RadioModClient.t("Okienko w rogu (Toast): ", "Corner popup (Toast): ");
      this.addRenderableWidget(Button.builder(Component.literal(var10001 + (this.modClient.isShowToast() ? on : off)), (b) -> {
         this.modClient.setShowToast(!this.modClient.isShowToast());
         if (this.minecraft != null) {
            this.minecraft.setScreen(new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).bounds(cx - 150, cy - 80, 300, 20).build());
      var10001 = RadioModClient.t("Napis nad ekwipunkiem: ", "Action bar text: ");
      this.addRenderableWidget(Button.builder(Component.literal(var10001 + (this.modClient.isShowActionBar() ? on : off)), (b) -> {
         this.modClient.setShowActionBar(!this.modClient.isShowActionBar());
         if (this.minecraft != null) {
            this.minecraft.setScreen(new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).bounds(cx - 150, cy - 55, 300, 20).build());
      float initialValue = (float)(this.modClient.getToastDuration() - 2) / 18.0F;
      this.addRenderableWidget(new DurationSlider(cx - 150, cy - 30, 300, 20, Component.empty(), (double)initialValue));
      String[] sizeLabels = new String[]{RadioModClient.t("Maly", "Small"), RadioModClient.t("Sredni", "Medium"), RadioModClient.t("Duzy", "Large"), "XL"};
      int btnW = 72;

      for(int i = 0; i < 4; ++i) {
         final int sizeIndex = i; boolean selected = this.modClient.getToastSize() == i;
         String label = (selected ? "§e> " : "") + sizeLabels[i] + (selected ? " <§r" : "");
         this.addRenderableWidget(Button.builder(Component.literal(RadioModClient.t("Rozmiar toastu: ", "Toast size: ").equals("Rozmiar toastu: ") ? (i == 0 ? RadioModClient.t("Rozmiar: ", "Size: ") + label : label) : (i == 0 ? RadioModClient.t("Rozmiar: ", "Size: ") + label : label)), (b) -> {
            this.modClient.setToastSize(sizeIndex);
            if (this.minecraft != null) {
               this.minecraft.setScreen(new RadioSettingsScreen(this.modClient, this.parentScreen));
            }

         }).bounds(cx - 150 + i * (btnW + 4), cy - 5, btnW, 20).build());
      }

      var10001 = RadioModClient.t("Automatyczne ponowne łączenie: ", "Auto reconnect: ");
      this.addRenderableWidget(Button.builder(Component.literal(var10001 + (this.modClient.isAutoReconnect() ? on : off)), (b) -> {
         this.modClient.setAutoReconnect(!this.modClient.isAutoReconnect());
         if (this.minecraft != null) {
            this.minecraft.setScreen(new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).bounds(cx - 150, cy + 20, 300, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⚙ Edytuj Czarna Liste Powiadomien", "⚙ Edit Notification Blacklist"), (b) -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(new RadioBlacklistScreen(this.modClient, this));
         }

      }).bounds(cx - 150, cy + 45, 300, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⬆ Eksportuj Ulubione", "⬆ Export Favorites"), (b) -> this.exportFavorites()).bounds(cx - 150, cy + 70, 145, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⬇ Importuj Ulubione", "⬇ Import Favorites"), (b) -> this.importFavorites()).bounds(cx + 5, cy + 70, 145, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Zapisz i Wroc", "Save & Return"), (b) -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(this.parentScreen);
         }

      }).bounds(cx - 100, cy + 95, 200, 20).build());
   }

   private void exportFavorites() {
      try {
         Path exportPath = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod_favorites_export.json");
         JsonArray arr = new JsonArray();

         for(RadioModClient.FavoriteStation fs : this.modClient.getFavorites()) {
            JsonObject o = new JsonObject();
            o.addProperty("name", fs.name);
            o.addProperty("url", fs.url);
            o.addProperty("favicon", fs.favicon);
            arr.add(o);
         }

         Files.writeString(exportPath, arr.toString());
         Minecraft.getInstance().player.sendSystemMessage(RadioModClient.tc("Wyeksportowano do config/radiomod_favorites_export.json", "Exported to config/radiomod_favorites_export.json"));
      } catch (Exception e) {
         System.err.println("[RadioMod] Blad eksportu: " + e.getMessage());
      }

   }

   private void importFavorites() {
      try {
         Path importPath = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod_favorites_export.json");
         if (!Files.exists(importPath, new LinkOption[0])) {
            Minecraft.getInstance().player.sendSystemMessage(RadioModClient.tc("Brak pliku do importu!", "Import file not found!"));
            return;
         }

         JsonArray arr = JsonParser.parseString(Files.readString(importPath)).getAsJsonArray();
         int added = 0;

         for(JsonElement e : arr) {
            JsonObject o = e.getAsJsonObject();
            String n = o.has("name") ? o.get("name").getAsString() : "Nieznana";
            String u = o.has("url") ? o.get("url").getAsString() : "";
            String f = o.has("favicon") ? o.get("favicon").getAsString() : "";
            if (!u.isEmpty() && !this.modClient.isFavorite(u)) {
               this.modClient.toggleFavorite(n, u, f);
               ++added;
            }
         }

         LocalPlayer var10000 = Minecraft.getInstance().player;
         String var10001 = RadioModClient.t("Zaimportowano ", "Imported ");
         var10000.sendSystemMessage(Component.literal(var10001 + added + RadioModClient.t(" stacji!", " stations!")));
      } catch (Exception e) {
         System.err.println("[RadioMod] Blad importu: " + e.getMessage());
      }

   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
      int w=this.width, h=this.height;
      int accent=dev.neonlyrics.hud.Finish.tint();
      int surface=dev.neonlyrics.hud.Gfx.lerpColor(0x07090f,accent,.105F);
      dev.neonlyrics.hud.Gfx.rect(g,0,0,w,h,0x030509,.76F);
      if(w<80 || h<64) return;
      dev.neonlyrics.hud.Gfx.aaRound(g,5,3,w-10,h-6,10,accent,.42F);
      dev.neonlyrics.hud.Gfx.aaRound(g,6,4,w-12,h-8,9,surface,.98F);
      dev.neonlyrics.hud.Gfx.aaRound(g,w/2F-20,5,40,2,1,accent,.95F);
      for(int j=-2;j<=2;j++) {
         int height=11-3*Math.abs(j);
         dev.neonlyrics.hud.Gfx.aaRound(g,22+j*3,16-height*.5F,2,height,1,accent,.93F);
      }
   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTick) {
      ActiveTextCollector coll = context.textRenderer();
      coll.accept((this.width - this.font.width(this.title.getString())) / 2, 20, this.title);
      String sizeLabel = RadioModClient.t("Rozmiar toastu:", "Toast size:");
      coll.accept((this.width - this.font.width(sizeLabel)) / 2, this.height / 2 - 17, Component.literal(sizeLabel));
      super.extractRenderState(context, mouseX, mouseY, partialTick);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bool) {
      return super.mouseClicked(event, bool);
   }

   private class DurationSlider extends AbstractSliderButton {
      public DurationSlider(int x, int y, int width, int height, Component title, double value) {
         super(x, y, width, height, title, value);
         this.updateMessage();
      }

      protected void updateMessage() {
         int seconds = Math.round((float)this.value * 18.0F) + 2;
         String var10001 = RadioModClient.t("Czas wyswietlania okienka: ", "Popup duration: ");
         this.setMessage(Component.literal(var10001 + seconds + " sec"));
      }

      protected void applyValue() {
         int seconds = Math.round((float)this.value * 18.0F) + 2;
         RadioSettingsScreen.this.modClient.setToastDuration(seconds);
      }
   }
}
