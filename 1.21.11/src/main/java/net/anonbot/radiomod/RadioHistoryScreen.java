package net.anonbot.radiomod;

import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import net.minecraft.class_11909;
import net.minecraft.class_12225;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_4185;
import net.minecraft.class_4280;
import net.minecraft.class_437;

public class RadioHistoryScreen extends class_437 {
   private final RadioModClient modClient;
   private final class_437 parentScreen;

   public RadioHistoryScreen(RadioModClient modClient, class_437 parentScreen) {
      super(class_310.method_1551(), class_310.method_1551().field_1772, RadioModClient.tc("Historia Piosenek", "Song History"));
      this.modClient = modClient;
      this.parentScreen = parentScreen;
   }

   protected void method_25426() {
      super.method_25426();
      int cx = this.field_22789 / 2;
      HistoryListWidget list = new HistoryListWidget(this.field_22787, this.field_22789, this.field_22790 - 80, 40, 22);
      LinkedList<String> history = this.modClient.getSongHistory();
      if (history.isEmpty()) {
         list.addItem(RadioModClient.t("Brak historii — odtwarzaj radio!", "No history yet — play the radio!"), false);
      } else {
         for(String song : history) {
            list.addItem(song, true);
         }
      }

      this.method_37063(list);
      this.method_37063(class_4185.method_46430(RadioModClient.tc("Wyczysc Historie", "Clear History"), (b) -> {
         this.modClient.getSongHistory().clear();
         if (this.field_22787 != null) {
            this.field_22787.method_1507(new RadioHistoryScreen(this.modClient, this.parentScreen));
         }

      }).method_46434(cx - 155, this.field_22790 - 30, 145, 20).method_46431());
      this.method_37063(class_4185.method_46430(RadioModClient.tc("Wroc", "Back"), (b) -> {
         if (this.field_22787 != null) {
            this.field_22787.method_1507(this.parentScreen);
         }

      }).method_46434(cx + 10, this.field_22790 - 30, 145, 20).method_46431());
   }

   public void method_25394(class_332 context, int mouseX, int mouseY, float partialTick) {
      class_12225 coll = context.method_75788();
      coll.method_75763((this.field_22789 - this.field_22793.method_1727(this.field_22785.getString())) / 2, 15, this.field_22785);
      String hint = RadioModClient.t("Kliknij wpis aby skopiowac do schowka", "Click entry to copy to clipboard");
      coll.method_75763((this.field_22789 - this.field_22793.method_1727(hint)) / 2, 28, class_2561.method_43470("§7" + hint));
      super.method_25394(context, mouseX, mouseY, partialTick);
   }

   public boolean method_25421() {
      return false;
   }

   public boolean method_25402(class_11909 event, boolean bool) {
      return super.method_25402(event, bool);
   }

   private class HistoryListWidget extends class_4280<HistoryEntry> {
      public HistoryListWidget(class_310 mc, int width, int height, int y, int itemHeight) {
         super(mc, width, height, y, itemHeight);
      }

      public int getRowWidth() {
         return 320;
      }

      public void addItem(String song, boolean clickable) {
         this.method_25321(new HistoryEntry(this, RadioHistoryScreen.this, song, clickable));
      }
   }

   private static class HistoryEntry extends class_4280.class_4281<HistoryEntry> {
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

      public void method_25343(class_332 graphics, int mouseX, int mouseY, boolean isHovered, float partialTick) {
         List<HistoryEntry> entries = this.parent.method_25396();
         int left = this.parent.method_25342();
         int top = this.parent.method_25337(entries.indexOf(this));
         int width = this.parent.getRowWidth();
         int height = 22;
         if (isHovered && this.clickable) {
            graphics.method_25294(left, top, left + width, top + height, 1090519039);
         }

         boolean justCopied = this.copiedAt > 0L && System.currentTimeMillis() - this.copiedAt < 1500L;
         String label = justCopied ? "§a" + RadioModClient.t("Skopiowano!", "Copied!") : (this.clickable ? "§f♪ " + this.song : "§8" + this.song);
         class_12225 coll = graphics.method_75788();
         int textWidth = class_310.method_1551().field_1772.method_1727(label);
         int maxW = width - 10;
         if (textWidth <= maxW) {
            coll.method_75763(left + 5, top + 5, class_2561.method_43470(label));
         } else {
            String var10000 = class_310.method_1551().field_1772.method_27523(label, maxW - class_310.method_1551().field_1772.method_1727("..."));
            String cut = var10000 + "...";
            coll.method_75763(left + 5, top + 5, class_2561.method_43470(cut));
         }

         if (isHovered && this.clickable && !justCopied) {
            String hint = "§8" + RadioModClient.t("[kliknij = kopiuj]", "[click = copy]");
            int hintW = class_310.method_1551().field_1772.method_1727(hint);
            coll.method_75763(left + width - hintW - 5, top + 5, class_2561.method_43470(hint));
         }

      }

      public boolean method_25402(class_11909 event, boolean bool) {
         if (this.clickable && event.method_74245() == 0) {
            class_310.method_1551().field_1774.method_1455(this.song);
            this.copiedAt = System.currentTimeMillis();
            return true;
         } else {
            return false;
         }
      }

      public class_2561 method_37006() {
         return class_2561.method_43470(this.song);
      }
   }
}
