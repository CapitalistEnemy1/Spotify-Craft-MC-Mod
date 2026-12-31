package net.anonbot.radiomod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.neonlyrics.gui.RadioCompat;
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

   public RadioSettingsScreen(RadioModClient var1, Screen var2) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Ustawienia Radia", "Radio Settings"));
      this.modClient = var1;
      this.parentScreen = var2;
   }

   protected void init() {
      super.init();
      int var1 = this.width / 2;
      int var2 = this.height / 2;
      String var3 = RadioModClient.t("§aWLACZONE", "§aON");
      String var4 = RadioModClient.t("§cWYLACZONE", "§cOFF");
      String var10001 = RadioModClient.t("Okienko w rogu (Toast): ", "Corner popup (Toast): ");
      this.addRenderableWidget(Button.builder(Component.literal(var10001 + (this.modClient.isShowToast() ? var3 : var4)), (var1x) -> {
         this.modClient.setShowToast(!this.modClient.isShowToast());
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).bounds(var1 - 150, var2 - 80, 300, 20).build());
      var10001 = RadioModClient.t("Napis nad ekwipunkiem: ", "Action bar text: ");
      this.addRenderableWidget(Button.builder(Component.literal(var10001 + (this.modClient.isShowActionBar() ? var3 : var4)), (var1x) -> {
         this.modClient.setShowActionBar(!this.modClient.isShowActionBar());
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).bounds(var1 - 150, var2 - 55, 300, 20).build());
      float var5 = (float)(this.modClient.getToastDuration() - 2) / 18.0F;
      this.addRenderableWidget(new DurationSlider(var1 - 150, var2 - 30, 300, 20, Component.empty(), (double)var5));
      String[] var6 = new String[]{RadioModClient.t("Maly", "Small"), RadioModClient.t("Sredni", "Medium"), RadioModClient.t("Duzy", "Large"), "XL"};
      byte var7 = 72;

      for(int var8 = 0; var8 < 4; ++var8) {
         final int sizeIndex = var8;
         boolean var10 = this.modClient.getToastSize() == var8;
         String var11 = (var10 ? "§e> " : "") + var6[var8] + (var10 ? " <§r" : "");
         this.addRenderableWidget(Button.builder(Component.literal(RadioModClient.t("Rozmiar toastu: ", "Toast size: ").equals("Rozmiar toastu: ") ? (var8 == 0 ? RadioModClient.t("Rozmiar: ", "Size: ") + var11 : var11) : (var8 == 0 ? RadioModClient.t("Rozmiar: ", "Size: ") + var11 : var11)), (var2x) -> {
            this.modClient.setToastSize(sizeIndex);
            if (this.minecraft != null) {
               RadioCompat.setScreen(this.minecraft, new RadioSettingsScreen(this.modClient, this.parentScreen));
            }

         }).bounds(var1 - 150 + var8 * (var7 + 4), var2 - 5, var7, 20).build());
      }

      var10001 = RadioModClient.t("Automatyczne ponowne łączenie: ", "Auto reconnect: ");
      this.addRenderableWidget(Button.builder(Component.literal(var10001 + (this.modClient.isAutoReconnect() ? var3 : var4)), (var1x) -> {
         this.modClient.setAutoReconnect(!this.modClient.isAutoReconnect());
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).bounds(var1 - 150, var2 + 20, 300, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⚙ Edytuj Czarna Liste Powiadomien", "⚙ Edit Notification Blacklist"), (var1x) -> {
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new RadioBlacklistScreen(this.modClient, this));
         }

      }).bounds(var1 - 150, var2 + 45, 300, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⬆ Eksportuj Ulubione", "⬆ Export Favorites"), (var1x) -> this.exportFavorites()).bounds(var1 - 150, var2 + 70, 145, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("⬇ Importuj Ulubione", "⬇ Import Favorites"), (var1x) -> this.importFavorites()).bounds(var1 + 5, var2 + 70, 145, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Zapisz i Wroc", "Save & Return"), (var1x) -> {
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, this.parentScreen);
         }

      }).bounds(var1 - 100, var2 + 95, 200, 20).build());
   }

   private void exportFavorites() {
      try {
         Path var1 = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod_favorites_export.json");
         JsonArray var2 = new JsonArray();

         for(RadioModClient.FavoriteStation var4 : this.modClient.getFavorites()) {
            JsonObject var5 = new JsonObject();
            var5.addProperty("name", var4.name);
            var5.addProperty("url", var4.url);
            var5.addProperty("favicon", var4.favicon);
            var2.add(var5);
         }

         Files.writeString(var1, var2.toString());
         Minecraft.getInstance().player.sendSystemMessage(RadioModClient.tc("Wyeksportowano do config/radiomod_favorites_export.json", "Exported to config/radiomod_favorites_export.json"));
      } catch (Exception var6) {
         System.err.println("[RadioMod] Blad eksportu: " + var6.getMessage());
      }

   }

   private void importFavorites() {
      try {
         Path var1 = Path.of(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "config", "radiomod_favorites_export.json");
         if (!Files.exists(var1, new LinkOption[0])) {
            Minecraft.getInstance().player.sendSystemMessage(RadioModClient.tc("Brak pliku do importu!", "Import file not found!"));
            return;
         }

         JsonArray var2 = JsonParser.parseString(Files.readString(var1)).getAsJsonArray();
         int var3 = 0;

         for(JsonElement var5 : var2) {
            JsonObject var6 = var5.getAsJsonObject();
            String var7 = var6.has("name") ? var6.get("name").getAsString() : "Nieznana";
            String var8 = var6.has("url") ? var6.get("url").getAsString() : "";
            String var9 = var6.has("favicon") ? var6.get("favicon").getAsString() : "";
            if (!var8.isEmpty() && !this.modClient.isFavorite(var8)) {
               this.modClient.toggleFavorite(var7, var8, var9);
               ++var3;
            }
         }

         LocalPlayer var10000 = Minecraft.getInstance().player;
         String var10001 = RadioModClient.t("Zaimportowano ", "Imported ");
         var10000.sendSystemMessage(Component.literal(var10001 + var3 + RadioModClient.t(" stacji!", " stations!")));
      } catch (Exception var10) {
         System.err.println("[RadioMod] Blad importu: " + var10.getMessage());
      }

   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g) {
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

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ActiveTextCollector var5 = var1.textRenderer();
      var5.accept((this.width - this.font.width(this.title.getString())) / 2, 20, this.title);
      String var6 = RadioModClient.t("Rozmiar toastu:", "Toast size:");
      var5.accept((this.width - this.font.width(var6)) / 2, this.height / 2 - 17, Component.literal(var6));
      super.extractRenderState(var1);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      return super.mouseClicked(var1, var2);
   }

   public void extractRenderState(GuiGraphicsExtractor var1) {
      this.extractRenderState(var1, var1.mouseX(), var1.mouseY(), var1.partialTicks());
   }

   private class DurationSlider extends AbstractSliderButton {
      public DurationSlider(int var2, int var3, int var4, int var5, Component var6, double var7) {
         super(var2, var3, var4, var5, var6, var7);
         this.updateMessage();
      }

      protected void updateMessage() {
         int var1 = Math.round((float)this.value * 18.0F) + 2;
         String var10001 = RadioModClient.t("Czas wyswietlania okienka: ", "Popup duration: ");
         this.setMessage(Component.literal(var10001 + var1 + " sec"));
      }

      protected void applyValue() {
         int var1 = Math.round((float)this.value * 18.0F) + 2;
         RadioSettingsScreen.this.modClient.setToastDuration(var1);
      }
   }
}
