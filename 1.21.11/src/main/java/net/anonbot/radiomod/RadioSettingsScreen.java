package net.anonbot.radiomod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Objects;
import net.minecraft.class_11909;
import net.minecraft.class_12225;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_357;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_746;

public class RadioSettingsScreen extends class_437 {
   private final RadioModClient modClient;
   private final class_437 parentScreen;

   public RadioSettingsScreen(RadioModClient modClient, class_437 parentScreen) {
      super(class_310.method_1551(), class_310.method_1551().field_1772, RadioModClient.tc("Ustawienia Radia", "Radio Settings"));
      this.modClient = modClient;
      this.parentScreen = parentScreen;
   }

   protected void method_25426() {
      super.method_25426();
      int cx = this.field_22789 / 2;
      int cy = this.field_22790 / 2;
      String on = RadioModClient.t("§aWLACZONE", "§aON");
      String off = RadioModClient.t("§cWYLACZONE", "§cOFF");
      String var10001 = RadioModClient.t("Okienko w rogu (Toast): ", "Corner popup (Toast): ");
      this.method_37063(class_4185.method_46430(class_2561.method_43470(var10001 + (this.modClient.isShowToast() ? on : off)), (b) -> {
         this.modClient.setShowToast(!this.modClient.isShowToast());
         if (this.field_22787 != null) {
            this.field_22787.method_1507(new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).method_46434(cx - 150, cy - 80, 300, 20).method_46431());
      var10001 = RadioModClient.t("Napis nad ekwipunkiem: ", "Action bar text: ");
      this.method_37063(class_4185.method_46430(class_2561.method_43470(var10001 + (this.modClient.isShowActionBar() ? on : off)), (b) -> {
         this.modClient.setShowActionBar(!this.modClient.isShowActionBar());
         if (this.field_22787 != null) {
            this.field_22787.method_1507(new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).method_46434(cx - 150, cy - 55, 300, 20).method_46431());
      float initialValue = (float)(this.modClient.getToastDuration() - 2) / 18.0F;
      this.method_37063(new DurationSlider(cx - 150, cy - 30, 300, 20, class_2561.method_43473(), (double)initialValue));
      String[] sizeLabels = new String[]{RadioModClient.t("Maly", "Small"), RadioModClient.t("Sredni", "Medium"), RadioModClient.t("Duzy", "Large"), "XL"};
      int btnW = 72;

      for(int i = 0; i < 4; ++i) {
         final int sizeIndex = i; boolean selected = this.modClient.getToastSize() == i;
         String label = (selected ? "§e> " : "") + sizeLabels[i] + (selected ? " <§r" : "");
         this.method_37063(class_4185.method_46430(class_2561.method_43470(RadioModClient.t("Rozmiar toastu: ", "Toast size: ").equals("Rozmiar toastu: ") ? (i == 0 ? RadioModClient.t("Rozmiar: ", "Size: ") + label : label) : (i == 0 ? RadioModClient.t("Rozmiar: ", "Size: ") + label : label)), (b) -> {
            this.modClient.setToastSize(sizeIndex);
            if (this.field_22787 != null) {
               this.field_22787.method_1507(new RadioSettingsScreen(this.modClient, this.parentScreen));
            }

         }).method_46434(cx - 150 + i * (btnW + 4), cy - 5, btnW, 20).method_46431());
      }

      var10001 = RadioModClient.t("Automatyczne ponowne łączenie: ", "Auto reconnect: ");
      this.method_37063(class_4185.method_46430(class_2561.method_43470(var10001 + (this.modClient.isAutoReconnect() ? on : off)), (b) -> {
         this.modClient.setAutoReconnect(!this.modClient.isAutoReconnect());
         if (this.field_22787 != null) {
            this.field_22787.method_1507(new RadioSettingsScreen(this.modClient, this.parentScreen));
         }

      }).method_46434(cx - 150, cy + 20, 300, 20).method_46431());
      this.method_37063(class_4185.method_46430(RadioModClient.tc("⚙ Edytuj Czarna Liste Powiadomien", "⚙ Edit Notification Blacklist"), (b) -> {
         if (this.field_22787 != null) {
            this.field_22787.method_1507(new RadioBlacklistScreen(this.modClient, this));
         }

      }).method_46434(cx - 150, cy + 45, 300, 20).method_46431());
      this.method_37063(class_4185.method_46430(RadioModClient.tc("⬆ Eksportuj Ulubione", "⬆ Export Favorites"), (b) -> this.exportFavorites()).method_46434(cx - 150, cy + 70, 145, 20).method_46431());
      this.method_37063(class_4185.method_46430(RadioModClient.tc("⬇ Importuj Ulubione", "⬇ Import Favorites"), (b) -> this.importFavorites()).method_46434(cx + 5, cy + 70, 145, 20).method_46431());
      this.method_37063(class_4185.method_46430(RadioModClient.tc("Zapisz i Wroc", "Save & Return"), (b) -> {
         if (this.field_22787 != null) {
            this.field_22787.method_1507(this.parentScreen);
         }

      }).method_46434(cx - 100, cy + 95, 200, 20).method_46431());
   }

   private void exportFavorites() {
      try {
         Path exportPath = Path.of(class_310.method_1551().field_1697.getAbsolutePath(), "config", "radiomod_favorites_export.json");
         JsonArray arr = new JsonArray();

         for(RadioModClient.FavoriteStation fs : this.modClient.getFavorites()) {
            JsonObject o = new JsonObject();
            o.addProperty("name", fs.name);
            o.addProperty("url", fs.url);
            o.addProperty("favicon", fs.favicon);
            arr.add(o);
         }

         Files.writeString(exportPath, arr.toString());
         class_310.method_1551().field_1724.method_7353(RadioModClient.tc("Wyeksportowano do config/radiomod_favorites_export.json", "Exported to config/radiomod_favorites_export.json"), false);
      } catch (Exception e) {
         System.err.println("[RadioMod] Blad eksportu: " + e.getMessage());
      }

   }

   private void importFavorites() {
      try {
         Path importPath = Path.of(class_310.method_1551().field_1697.getAbsolutePath(), "config", "radiomod_favorites_export.json");
         if (!Files.exists(importPath, new LinkOption[0])) {
            class_310.method_1551().field_1724.method_7353(RadioModClient.tc("Brak pliku do importu!", "Import file not found!"), false);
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

         class_746 var10000 = class_310.method_1551().field_1724;
         String var10001 = RadioModClient.t("Zaimportowano ", "Imported ");
         var10000.method_7353(class_2561.method_43470(var10001 + added + RadioModClient.t(" stacji!", " stations!")), false);
      } catch (Exception e) {
         System.err.println("[RadioMod] Blad importu: " + e.getMessage());
      }

   }

   @Override
   public void method_25420(class_332 g, int mx, int my, float delta) {
      int w=this.field_22789, h=this.field_22790;
      int accent=dev.neonlyrics.hud.Theme.accent();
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

   public void method_25394(class_332 context, int mouseX, int mouseY, float partialTick) {
      class_12225 coll = context.method_75788();
      coll.method_75763((this.field_22789 - this.field_22793.method_1727(this.field_22785.getString())) / 2, 20, this.field_22785);
      String sizeLabel = RadioModClient.t("Rozmiar toastu:", "Toast size:");
      coll.method_75763((this.field_22789 - this.field_22793.method_1727(sizeLabel)) / 2, this.field_22790 / 2 - 17, class_2561.method_43470(sizeLabel));
      super.method_25394(context, mouseX, mouseY, partialTick);
   }

   public boolean method_25421() {
      return false;
   }

   public boolean method_25402(class_11909 event, boolean bool) {
      return super.method_25402(event, bool);
   }

   private class DurationSlider extends class_357 {
      public DurationSlider(int x, int y, int width, int height, class_2561 title, double value) {
         super(x, y, width, height, title, value);
         this.method_25346();
      }

      protected void method_25346() {
         int seconds = Math.round((float)this.field_22753 * 18.0F) + 2;
         String var10001 = RadioModClient.t("Czas wyswietlania okienka: ", "Popup duration: ");
         this.method_25355(class_2561.method_43470(var10001 + seconds + " sec"));
      }

      protected void method_25344() {
         int seconds = Math.round((float)this.field_22753 * 18.0F) + 2;
         RadioSettingsScreen.this.modClient.setToastDuration(seconds);
      }
   }
}
