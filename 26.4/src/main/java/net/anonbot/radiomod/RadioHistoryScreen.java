package net.anonbot.radiomod;

import dev.neonlyrics.gui.RadioCompat;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class RadioHistoryScreen extends Screen {
   private final RadioModClient modClient;
   private final Screen parentScreen;

   public RadioHistoryScreen(RadioModClient var1, Screen var2) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Historia Piosenek", "Song History"));
      this.modClient = var1;
      this.parentScreen = var2;
   }

   protected void init() {
      super.init();
      int var1 = this.width / 2;
      HistoryListWidget var2 = new HistoryListWidget(this.minecraft, this.width, this.height - 80, 40, 22);
      var var3 = this.modClient.getSongHistory();
      if (var3.isEmpty()) {
         var2.addItem(RadioModClient.t("Brak historii — odtwarzaj radio!", "No history yet — play the radio!"), false);
      } else {
         for(String var5 : var3) {
            var2.addItem(var5, true);
         }
      }

      this.addRenderableWidget(var2);
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Wyczysc Historie", "Clear History"), (var1x) -> {
         this.modClient.getSongHistory().clear();
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, new RadioHistoryScreen(this.modClient, this.parentScreen));
         }

      }).bounds(var1 - 155, this.height - 30, 145, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Wroc", "Back"), (var1x) -> {
         if (this.minecraft != null) {
            RadioCompat.setScreen(this.minecraft, this.parentScreen);
         }

      }).bounds(var1 + 10, this.height - 30, 145, 20).build());
   }

   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ActiveTextCollector var5 = var1.textRenderer();
      var5.accept((this.width - this.font.width(this.title.getString())) / 2, 15, this.title);
      String var6 = RadioModClient.t("Kliknij wpis aby skopiowac do schowka", "Click entry to copy to clipboard");
      var5.accept((this.width - this.font.width(var6)) / 2, 28, Component.literal("§7" + var6));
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

   private class HistoryListWidget extends ObjectSelectionList<HistoryEntry> {
      public HistoryListWidget(Minecraft var2, int var3, int var4, int var5, int var6) {
         super(var2, var3, var4, var5, var6);
      }

      public int getRowWidth() {
         return 320;
      }

      public void addItem(String var1, boolean var2) {
         this.addEntry(new HistoryEntry(this, RadioHistoryScreen.this, var1, var2));
      }
   }

   private static class HistoryEntry extends ObjectSelectionList.Entry<HistoryEntry> {
      private final HistoryListWidget parent;
      private final RadioHistoryScreen screen;
      private final String song;
      private final boolean clickable;
      private long copiedAt = -1L;

      HistoryEntry(HistoryListWidget var1, RadioHistoryScreen var2, String var3, boolean var4) {
         this.parent = var1;
         this.screen = var2;
         this.song = var3;
         this.clickable = var4;
      }

      public void extractContent(GuiGraphicsExtractor g, boolean hovered) {
            extractContent(g, g.mouseX(), g.mouseY(), hovered, g.partialTicks());
         }

         public void extractContent(GuiGraphicsExtractor var1, int var2, int var3, boolean var4, float var5) {
         List var6 = this.parent.children();
         int var7 = this.parent.getRowLeft();
         int var8 = this.parent.getRowTop(var6.indexOf(this));
         int var9 = this.parent.getRowWidth();
         byte var10 = 22;
         if (var4 && this.clickable) {
            var1.fill(var7, var8, var7 + var9, var8 + var10, 1090519039);
         }

         boolean var11 = this.copiedAt > 0L && System.currentTimeMillis() - this.copiedAt < 1500L;
         String var12 = var11 ? "§a" + RadioModClient.t("Skopiowano!", "Copied!") : (this.clickable ? "§f♪ " + this.song : "§8" + this.song);
         ActiveTextCollector var13 = var1.textRenderer();
         int var14 = Minecraft.getInstance().font.width(var12);
         int var15 = var9 - 10;
         if (var14 <= var15) {
            var13.accept(var7 + 5, var8 + 5, Component.literal(var12));
         } else {
            String var10000 = Minecraft.getInstance().font.plainSubstrByWidth(var12, var15 - Minecraft.getInstance().font.width("..."));
            String var16 = var10000 + "...";
            var13.accept(var7 + 5, var8 + 5, Component.literal(var16));
         }

         if (var4 && this.clickable && !var11) {
            String var18 = "§8" + RadioModClient.t("[kliknij = kopiuj]", "[click = copy]");
            int var17 = Minecraft.getInstance().font.width(var18);
            var13.accept(var7 + var9 - var17 - 5, var8 + 5, Component.literal(var18));
         }

      }

      public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
         if (this.clickable && var1.button() == 0) {
            Minecraft.getInstance().keyboardHandler.setClipboard(this.song);
            this.copiedAt = System.currentTimeMillis();
            return true;
         } else {
            return false;
         }
      }

      public Component getNarration() {
         return Component.literal(this.song);
      }
   }
}
