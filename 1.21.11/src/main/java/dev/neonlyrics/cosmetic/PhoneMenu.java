package dev.neonlyrics.cosmetic;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.gui.LyricsScreen;
import net.minecraft.class_310;
import net.minecraft.class_4597;
import org.joml.Matrix4f;

public final class PhoneMenu {
   private static WorldPanel panel;

   private PhoneMenu() {
   }

   public static boolean interactive() {
      return NeonLyrics.cfg().menuMode == 1;
   }

   public static void open(class_310 mc) {
      if (panel != null) {
         if (!panel.closing()) {
            panel.close();
         }

      } else if (interactive() && mc.field_1687 != null && mc.field_1724 != null) {
         panel = new WorldPanel(mc);
      } else {
         mc.method_1507(new LyricsScreen());
      }
   }

   public static void closeNow() {
      panel = null;
   }

   public static void menuClosed() {
   }

   public static boolean hidesHand() {
      return false;
   }

   public static void tick(class_310 mc) {
      if (panel != null) {
         if (mc.field_1687 != null && mc.field_1724 != null && !panel.finished() && !(mc.field_1724.method_73189().method_1022(panel.pos()) > (double)32.0F)) {
            panel.tick(mc);
         } else {
            panel = null;
         }
      }
   }

   public static void startTick(class_310 mc) {
      if (panel != null && mc.field_1755 == null && panel.hovered()) {
         while(mc.field_1690.field_1886.method_1436()) {
            panel.click();
         }

         while(mc.field_1690.field_1904.method_1436()) {
            panel.click();
         }

      }
   }

   public static void render(class_310 mc, class_4597 buffers, Matrix4f base, float pt) {
      if (panel != null && mc.field_1724 != null) {
         panel.render(mc, buffers, base);
      }

   }
}
