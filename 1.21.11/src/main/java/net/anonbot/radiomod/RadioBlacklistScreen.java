package net.anonbot.radiomod;

import java.util.List;
import java.util.Objects;
import net.minecraft.class_11909;
import net.minecraft.class_12225;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_4280;
import net.minecraft.class_437;

public class RadioBlacklistScreen extends class_437 {
   final RadioModClient modClient;
   private final class_437 parentScreen;
   private BlacklistWidget listWidget;
   private class_342 phraseBox;

   public RadioBlacklistScreen(RadioModClient modClient, class_437 parentScreen) {
      super(class_310.method_1551(), class_310.method_1551().field_1772, RadioModClient.tc("Czarna Lista Powiadomień", "Notification Blacklist"));
      this.modClient = modClient;
      this.parentScreen = parentScreen;
   }

   protected void method_25426() {
      super.method_25426();
      int centerX = this.field_22789 / 2;
      this.phraseBox = new class_342(this.field_22793, centerX - 150, 30, 200, 20, RadioModClient.tc("Zablokuj słowo...", "Block phrase..."));
      this.phraseBox.method_1880(50);
      this.method_37063(this.phraseBox);
      this.method_37063(class_4185.method_46430(RadioModClient.tc("Dodaj", "Add"), (button) -> {
         String phrase = this.phraseBox.method_1882().trim();
         if (!phrase.isEmpty() && phrase.length() <= 50 && !this.modClient.getBlacklist().contains(phrase)) {
            this.modClient.getBlacklist().add(phrase);
            this.modClient.saveConfig();
            this.phraseBox.method_1852("");
            this.refreshList();
         }

      }).method_46434(centerX + 60, 30, 90, 20).method_46431());
      this.listWidget = new BlacklistWidget(this.field_22787, this.field_22789, this.field_22790 - 100, 60, 25);
      this.method_37063(this.listWidget);
      this.refreshList();
      this.method_37063(class_4185.method_46430(RadioModClient.tc("Wroc do Ustawien", "Back to Settings"), (button) -> {
         if (this.field_22787 != null) {
            this.field_22787.method_1507(this.parentScreen);
         }

      }).method_46434(centerX - 100, this.field_22790 - 30, 200, 20).method_46431());
   }

   private void refreshList() {
      this.listWidget.clearPhrases();

      for(String phrase : this.modClient.getBlacklist()) {
         this.listWidget.addPhrase(phrase);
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
      coll.method_75763((this.field_22789 - this.field_22793.method_1727(this.field_22785.getString())) / 2, 10, this.field_22785);
      super.method_25394(context, mouseX, mouseY, partialTick);
   }

   public boolean method_25421() {
      return false;
   }

   public boolean method_25402(class_11909 event, boolean bool) {
      return super.method_25402(event, bool);
   }

   private class BlacklistWidget extends class_4280<BlacklistEntry> {
      public BlacklistWidget(class_310 mc, int width, int height, int y, int itemHeight) {
         super(mc, width, height, y, itemHeight);
      }

      public int getRowWidth() {
         return 300;
      }

      public void clearPhrases() {
         this.method_25339();
      }

      public void addPhrase(String phrase) {
         this.method_25321(new BlacklistEntry(this, RadioBlacklistScreen.this, phrase));
      }
   }

   private static class BlacklistEntry extends class_4280.class_4281<BlacklistEntry> {
      final BlacklistWidget parent;
      final RadioBlacklistScreen screen;
      final String phrase;

      BlacklistEntry(BlacklistWidget parent, RadioBlacklistScreen screen, String phrase) {
         this.parent = parent;
         this.screen = screen;
         this.phrase = phrase;
      }

      public void method_25343(class_332 graphics, int mouseX, int mouseY, boolean isHovered, float partialTick) {
         List<BlacklistEntry> entries = this.parent.method_25396();
         int left = this.parent.method_25342();
         int top = this.parent.method_25337(entries.indexOf(this));
         int width = this.parent.getRowWidth();
         int height = 25;
         class_12225 coll = graphics.method_75788();
         if (isHovered) {
            graphics.method_25294(left, top, left + width, top + height, 1090475349);
            coll.method_75763(left + width - 50, top + 5, class_2561.method_43470(RadioModClient.t("§c[Usuń]", "§c[Remove]")));
         }

         int var10001 = left + 5;
         int var10002 = top + 5;
         String var10003 = RadioModClient.t("Zablokowana fraza: §e", "Blocked phrase: §e");
         coll.method_75763(var10001, var10002, class_2561.method_43470(var10003 + this.phrase));
      }

      public boolean method_25402(class_11909 event, boolean bool) {
         if (event.method_74245() == 0) {
            this.screen.modClient.getBlacklist().remove(this.phrase);
            this.screen.modClient.saveConfig();
            this.screen.refreshList();
            return true;
         } else {
            return false;
         }
      }

      public class_2561 method_37006() {
         return class_2561.method_43470(this.phrase);
      }
   }
}
