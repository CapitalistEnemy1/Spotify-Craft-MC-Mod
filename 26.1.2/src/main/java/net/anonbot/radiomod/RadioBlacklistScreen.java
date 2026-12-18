package net.anonbot.radiomod;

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

   public RadioBlacklistScreen(RadioModClient modClient, Screen parentScreen) {
      super(Minecraft.getInstance(), Minecraft.getInstance().font, RadioModClient.tc("Czarna Lista Powiadomień", "Notification Blacklist"));
      this.modClient = modClient;
      this.parentScreen = parentScreen;
   }

   protected void init() {
      super.init();
      int centerX = this.width / 2;
      this.phraseBox = new EditBox(this.font, centerX - 150, 30, 200, 20, RadioModClient.tc("Zablokuj słowo...", "Block phrase..."));
      this.phraseBox.setMaxLength(50);
      this.addRenderableWidget(this.phraseBox);
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Dodaj", "Add"), (button) -> {
         String phrase = this.phraseBox.getValue().trim();
         if (!phrase.isEmpty() && phrase.length() <= 50 && !this.modClient.getBlacklist().contains(phrase)) {
            this.modClient.getBlacklist().add(phrase);
            this.modClient.saveConfig();
            this.phraseBox.setValue("");
            this.refreshList();
         }

      }).bounds(centerX + 60, 30, 90, 20).build());
      this.listWidget = new BlacklistWidget(this.minecraft, this.width, this.height - 100, 60, 25);
      this.addRenderableWidget(this.listWidget);
      this.refreshList();
      this.addRenderableWidget(Button.builder(RadioModClient.tc("Wroc do Ustawien", "Back to Settings"), (button) -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(this.parentScreen);
         }

      }).bounds(centerX - 100, this.height - 30, 200, 20).build());
   }

   private void refreshList() {
      this.listWidget.clearPhrases();

      for(String phrase : this.modClient.getBlacklist()) {
         this.listWidget.addPhrase(phrase);
      }

   }

   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTick) {
      ActiveTextCollector coll = context.textRenderer();
      coll.accept((this.width - this.font.width(this.title.getString())) / 2, 10, this.title);
      super.extractRenderState(context, mouseX, mouseY, partialTick);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean bool) {
      return super.mouseClicked(event, bool);
   }

   private class BlacklistWidget extends ObjectSelectionList<BlacklistEntry> {
      public BlacklistWidget(Minecraft mc, int width, int height, int y, int itemHeight) {
         super(mc, width, height, y, itemHeight);
      }

      public int getRowWidth() {
         return 300;
      }

      public void clearPhrases() {
         this.clearEntries();
      }

      public void addPhrase(String phrase) {
         this.addEntry(new BlacklistEntry(this, RadioBlacklistScreen.this, phrase));
      }
   }

   private static class BlacklistEntry extends ObjectSelectionList.Entry<BlacklistEntry> {
      final BlacklistWidget parent;
      final RadioBlacklistScreen screen;
      final String phrase;

      BlacklistEntry(BlacklistWidget parent, RadioBlacklistScreen screen, String phrase) {
         this.parent = parent;
         this.screen = screen;
         this.phrase = phrase;
      }

      public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean isHovered, float partialTick) {
         List<BlacklistEntry> entries = this.parent.children();
         int left = this.parent.getRowLeft();
         int top = this.parent.getRowTop(entries.indexOf(this));
         int width = this.parent.getRowWidth();
         int height = 25;
         ActiveTextCollector coll = graphics.textRenderer();
         if (isHovered) {
            graphics.fill(left, top, left + width, top + height, 1090475349);
            coll.accept(left + width - 50, top + 5, Component.literal(RadioModClient.t("§c[Usuń]", "§c[Remove]")));
         }

         int var10001 = left + 5;
         int var10002 = top + 5;
         String var10003 = RadioModClient.t("Zablokowana fraza: §e", "Blocked phrase: §e");
         coll.accept(var10001, var10002, Component.literal(var10003 + this.phrase));
      }

      public boolean mouseClicked(MouseButtonEvent event, boolean bool) {
         if (event.button() == 0) {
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
