package net.anonbot.radiomod;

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

   public RadioHistoryScreen(RadioModClient modClient, Screen parentScreen) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Historia Piosenek", "Song History"));
      this.modClient = modClient;
      this.parentScreen = parentScreen;
   }

   protected void init() {
      super.init();
      int cx = this.width / 2;
      HistoryListWidget list = new HistoryListWidget(this.minecraft, this.width, this.height - 80, 40, 22);
      LinkedList<String> history = this.modClient.getSongHistory();
      if (history.isEmpty()) {
         list.addItem(RadioModClient.t("Brak historii — odtwarzaj radio!", "No history yet — play the radio!"), false);
      } else {
         for(String song : history) {
            list.addItem(song, true);
         }
      }

      this.addRenderableWidget(list);
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Wyczysc Historie", "Clear History"), (b) -> {
         this.modClient.getSongHistory().clear();
         if (this.minecraft != null) {
            this.minecraft.setScreen(new RadioHistoryScreen(this.modClient, this.parentScreen));
         }

      }).bounds(cx - 155, this.height - 30, 145, 20).build());
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Wroc", "Back"), (b) -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(this.parentScreen);
         }

      }).bounds(cx + 10, this.height - 30, 145, 20).build());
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
      coll.accept((this.width - this.font.width(this.title.getString())) / 2, 15, this.title);
      String hint = RadioModClient.t("Kliknij wpis aby skopiowac do schowka", "Click entry to copy to clipboard");
      coll.accept((this.width - this.font.width(hint)) / 2, 28, Component.literal("§7" + hint));
      super.extractRenderState(context, mouseX, mouseY, partialTick);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bool) {
      return super.mouseClicked(event, bool);
   }

   private class HistoryListWidget extends ObjectSelectionList<HistoryEntry> {
      public HistoryListWidget(Minecraft mc, int width, int height, int y, int itemHeight) {
         super(mc, width, height, y, itemHeight);
      }

      public int getRowWidth() {
         return 320;
      }

      public void addItem(String song, boolean clickable) {
         this.addEntry(new HistoryEntry(this, RadioHistoryScreen.this, song, clickable));
      }
   }

   private static class HistoryEntry extends ObjectSelectionList.Entry<HistoryEntry> {
      private final HistoryListWidget parent;
      private final RadioHistoryScreen screen;
      private final String song;
      private final boolean clickable;
      private long copiedAt = -1L;

      HistoryEntry(HistoryListWidget parent, RadioHistoryScreen screen, String song, boolean clickable) {
         this.parent = parent;
         this.screen = screen;
         this.song = song;
         this.clickable = clickable;
      }

      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean isHovered, float partialTick) {
         List<HistoryEntry> entries = this.parent.children();
         int left = this.parent.getRowLeft();
         int top = this.parent.getRowTop(entries.indexOf(this));
         int width = this.parent.getRowWidth();
         int height = 22;
         if (isHovered && this.clickable) {
            graphics.fill(left, top, left + width, top + height, (0x40000000 | dev.neonlyrics.hud.Finish.tint()));
         }

         boolean justCopied = this.copiedAt > 0L && System.currentTimeMillis() - this.copiedAt < 1500L;
         String label = justCopied ? "§a" + RadioModClient.t("Skopiowano!", "Copied!") : (this.clickable ? "§f♪ " + this.song : "§8" + this.song);
         ActiveTextCollector coll = graphics.textRenderer();
         int textWidth = Minecraft.getInstance().font.width(label);
         int maxW = width - 10;
         if (textWidth <= maxW) {
            coll.accept(left + 5, top + 5, Component.literal(label));
         } else {
            String var10000 = Minecraft.getInstance().font.plainSubstrByWidth(label, maxW - Minecraft.getInstance().font.width("..."));
            String cut = var10000 + "...";
            coll.accept(left + 5, top + 5, Component.literal(cut));
         }

         if (isHovered && this.clickable && !justCopied) {
            String hint = "§8" + RadioModClient.t("[kliknij = kopiuj]", "[click = copy]");
            int hintW = Minecraft.getInstance().font.width(hint);
            coll.accept(left + width - hintW - 5, top + 5, Component.literal(hint));
         }

      }

      public boolean mouseClicked(MouseButtonEvent event, boolean bool) {
         if (this.clickable && event.button() == 0) {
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
