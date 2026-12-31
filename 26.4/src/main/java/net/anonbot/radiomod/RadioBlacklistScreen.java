package net.anonbot.radiomod;

import dev.neonlyrics.gui.RadioCompat;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class RadioBlacklistScreen extends Screen {
   final RadioModClient modClient;
   private final Screen parentScreen;
   private BlacklistWidget listWidget;
   private EditBox phraseBox;

   public RadioBlacklistScreen(RadioModClient var1, Screen var2) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Czarna Lista Powiadomień", "Notification Blacklist"));
      this.modClient = var1;
      this.parentScreen = var2;
   }

   protected void init() {
      super.init();
      int var1 = this.width / 2;
      this.phraseBox = new EditBox(this.font, var1 - 150, 30, 200, 20, RadioModClient.tc("Zablokuj słowo...", "Block phrase..."));
      this.phraseBox.setMaxLength(50);
      this.addRenderableWidget(this.phraseBox);
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Dodaj", "Add"), (var1x) -> {
         String var2 = this.phraseBox.getValue().trim();
         if (!var2.isEmpty() && var2.length() <= 50 && !this.modClient.getBlacklist().contains(var2)) {
            this.modClient.getBlacklist().add(var2);
            this.modClient.saveConfig();
            this.phraseBox.setValue("");
            this.refreshList();
         }

      }).bounds(var1 + 60, 30, 90, 20).build());
      this.listWidget = new BlacklistWidget(this.minecraft, this.width, this.height - 100, 60, 25);
      this.addRenderableWidget(this.listWidget);
      this.refreshList();
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Wroc do Ustawien", "Back to Settings"), (var1x) -> {
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, this.parentScreen);
         }

      }).bounds(var1 - 100, this.height - 30, 200, 20).build());
   }

   private void refreshList() {
      this.listWidget.clearPhrases();

      for(String var2 : this.modClient.getBlacklist()) {
         this.listWidget.addPhrase(var2);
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
      var5.accept((this.width - this.font.width(this.title.getString())) / 2, 10, this.title);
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

   private class BlacklistWidget extends ObjectSelectionList<BlacklistEntry> {
      public BlacklistWidget(Minecraft var2, int var3, int var4, int var5, int var6) {
         super(var2, var3, var4, var5, var6);
      }

      public int getRowWidth() {
         return 300;
      }

      public void clearPhrases() {
         this.clearEntries();
      }

      public void addPhrase(String var1) {
         this.addEntry(new BlacklistEntry(this, RadioBlacklistScreen.this, var1));
      }
   }

   private static class BlacklistEntry extends ObjectSelectionList.Entry<BlacklistEntry> {
      final BlacklistWidget parent;
      final RadioBlacklistScreen screen;
      final String phrase;

      BlacklistEntry(BlacklistWidget var1, RadioBlacklistScreen var2, String var3) {
         this.parent = var1;
         this.screen = var2;
         this.phrase = var3;
      }

      public void extractContent(GuiGraphicsExtractor g, boolean hovered) {
            extractContent(g, g.mouseX(), g.mouseY(), hovered, g.partialTicks());
         }

         public void extractContent(GuiGraphicsExtractor var1, int var2, int var3, boolean var4, float var5) {
         List var6 = this.parent.children();
         int var7 = this.parent.getRowLeft();
         int var8 = this.parent.getRowTop(var6.indexOf(this));
         int var9 = this.parent.getRowWidth();
         byte var10 = 25;
         ActiveTextCollector var11 = var1.textRenderer();
         if (var4) {
            var1.fill(var7, var8, var7 + var9, var8 + var10, 1090475349);
            var11.accept(var7 + var9 - 50, var8 + 5, Component.literal(RadioModClient.t("§c[Usuń]", "§c[Remove]")));
         }

         int var10001 = var7 + 5;
         int var10002 = var8 + 5;
         String var10003 = RadioModClient.t("Zablokowana fraza: §e", "Blocked phrase: §e");
         var11.accept(var10001, var10002, Component.literal(var10003 + this.phrase));
      }

      public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
         if (var1.button() == 0) {
            this.screen.modClient.getBlacklist().remove(this.phrase);
            this.screen.modClient.saveConfig();
            this.screen.refreshList();
            return true;
         } else {
            return false;
         }
      }

      public Component getNarration() {
         return Component.literal(this.phrase);
      }
   }
}
