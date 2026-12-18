package net.anonbot.radiomod;

import dev.neonlyrics.hud.Gfx;
import java.util.Objects;
import net.minecraft.class_1041;
import net.minecraft.class_10799;
import net.minecraft.class_12225;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_368;
import net.minecraft.class_374;
import net.minecraft.class_368.class_369;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

public class RadioToast implements class_368 {
   private static final int[] WIDTHS = new int[]{200, 230, 260, 290};
   private static final int[] HEIGHTS = new int[]{32, 46, 60, 60};
   private static final int[] ICONS = new int[]{20, 36, 50, 50};
   private final String stationName;
   private final String songName;
   private final String faviconUrl;
   private final RadioModClient modClient;
   private final int size;
   private class_368.class_369 visibility;
   private long timeLeftMs;
   private long lastRenderTime;
   private boolean wasClicked;

   public RadioToast(String stationName, String songName, int durationSeconds, String faviconUrl, RadioModClient modClient, int size) {
      this.visibility = class_369.field_2210;
      this.wasClicked = false;
      this.stationName = stationName;
      this.songName = songName;
      this.faviconUrl = faviconUrl;
      this.modClient = modClient;
      this.size = Math.max(0, Math.min(3, size));
      this.timeLeftMs = (long)durationSeconds * 1000L;
      this.lastRenderTime = -1L;
   }

   public int method_29049() {
      return WIDTHS[this.size];
   }

   public int method_29050() {
      return HEIGHTS[this.size];
   }

   public class_368.class_369 method_61988() {
      return this.visibility;
   }

   public void method_61989(class_374 toastManager, long timeSinceLastVisible) {
   }

   public void method_1986(class_332 graphics, class_327 font, long timeSinceLastVisible) {
      long now = System.currentTimeMillis();
      if (this.lastRenderTime < 0L) {
         this.lastRenderTime = now;
      } else {
         long delta = now - this.lastRenderTime;
         this.lastRenderTime = now;
         int W = WIDTHS[this.size];
         int H = HEIGHTS[this.size];
         int ICON = ICONS[this.size];
         class_310 mc = class_310.method_1551();
         class_1041 window = mc.method_22683();
         double mouseX = mc.field_1729.method_1603() * (double)window.method_4486() / (double)window.method_4480();
         double mouseY = mc.field_1729.method_1604() * (double)window.method_4502() / (double)window.method_4507();
         Matrix3x2fStack pose = graphics.method_51448();
         float toastX = pose.m20();
         float toastY = pose.m21();
         boolean isHovered = mouseX >= (double)toastX && mouseX <= (double)(toastX + (float)W) && mouseY >= (double)toastY && mouseY <= (double)(toastY + (float)H);
         if (!isHovered) {
            this.timeLeftMs -= delta;
         }

         if (this.timeLeftMs <= 0L) {
            this.visibility = class_369.field_2209;
         }

         skin(graphics, 0, 0, W, H, -587202560, this);
         int iconY = (H - ICON) / 2;
         String artworkUrl = this.modClient != null ? this.modClient.getCurrentArtworkUrl() : null;
         class_2960 iconToDraw = null;
         if (artworkUrl != null && !artworkUrl.isEmpty()) {
            iconToDraw = RadioModClient.getIcon(artworkUrl);
         }

         if (iconToDraw == null && this.faviconUrl != null && !this.faviconUrl.isEmpty()) {
            iconToDraw = RadioModClient.getIcon(this.faviconUrl);
         }

         if (iconToDraw != null) {
            graphics.method_25290(class_10799.field_56883, iconToDraw, 5, iconY, 0.0F, 0.0F, ICON, ICON, ICON, ICON);
         } else {
            this.renderFaviconOrFallback(graphics, ICON, iconY);
         }

         int textX = ICON + 10;
         int maxTextW = W - textX - 15;
         int var10000 = H / 2;
         Objects.requireNonNull(font);
         int stationY = var10000 - 9 - 2;
         int songY = H / 2 + 2;
         class_12225 collector = graphics.method_75788();
         String safeStation = font.method_27523(this.stationName, maxTextW);
         class_2561.method_43470("§a" + safeStation);
         if (this.songName != null) {
            int textWidth = font.method_1727(this.songName);
            if (textWidth <= maxTextW) {
               class_2561.method_43470("§f" + this.songName);
            } else {
               String var10001 = this.songName;
               String cut = font.method_27523(var10001, maxTextW - font.method_1727("...")) + "...";
               class_2561.method_43470("§f" + cut);
            }
         }

         int btnW = 10;
         int btnH = 10;
         int btnX = W - btnW - 3;
         int btnY = H - btnH - 3;
         boolean isBtnHovered = mouseX >= (double)(toastX + (float)btnX) && mouseX <= (double)(toastX + (float)btnX + (float)btnW) && mouseY >= (double)(toastY + (float)btnY) && mouseY <= (double)(toastY + (float)btnY + (float)btnH);
         graphics.method_25294(btnX, btnY, btnX + btnW, btnY + btnH, isBtnHovered ? -52429 : -1433927680);
         graphics.method_25294(btnX + 2, btnY + btnH / 2 - 1, btnX + btnW - 2, btnY + btnH / 2 + 1, -1);
         long handle = class_310.method_1551().method_22683().method_4490();
         boolean isMouseLeftDown = GLFW.glfwGetMouseButton(handle, 0) == 1;
         if (isMouseLeftDown && !this.wasClicked) {
            this.wasClicked = true;
            if (isBtnHovered) {
               RadioModClient.getInstance().getBlacklist().add(this.songName);
               RadioModClient.getInstance().saveConfig();
               this.visibility = class_369.field_2209;
            }
         } else if (!isMouseLeftDown) {
            this.wasClicked = false;
         }

      }
   }

   private void renderFaviconOrFallback(class_332 graphics, int iconSize, int iconY) {
      if (this.faviconUrl != null && !this.faviconUrl.isEmpty()) {
         class_2960 icon = RadioModClient.getIcon(this.faviconUrl);
         if (icon != null) {
            graphics.method_25290(class_10799.field_56883, icon, 5, iconY, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize);
            return;
         }
      }

      graphics.method_25290(class_10799.field_56883, RadioModClient.FALLBACK_ICON, 5, iconY, 0.0F, 0.0F, iconSize, iconSize, iconSize, iconSize);
   }

   static void skin(class_332 var0, int var1, int var2, int var3, int var4, int var5, RadioToast var6) {
      int var7 = ICONS[var6.size];
      int var8 = var7 + 13;
      int var9 = var4 / 2;
      int var10 = -14756000;
      Gfx.round(var0, 0, 0, var3, var4, 8, -13223626, 1.0F);
      Gfx.round(var0, 1, 1, var3 - 2, var4 - 2, 7, -15329258, 1.0F);
      Gfx.round(var0, 4, (var4 - var7) / 2 - 1, var7 + 2, var7 + 2, 4, -13617616, 1.0F);
      String var11 = var6.stationName;
      String var12 = var6.songName;
      if (var11 == null || var11.isBlank()) {
         var11 = "Spotify Craft Radio";
      }

      if (var12 == null || var12.isBlank() || var12.equalsIgnoreCase(var11)) {
         var12 = var11;
         var11 = "Live radio";
      }

      Gfx.textBold(var0, Gfx.ellipsize(var12, var3 - var8 - 23), var8, var9 - 10, -1, 1.0F, false);

      for(int var13 = 0; var13 < 4; ++var13) {
         int var14 = 3 + (int)((double)5.0F * ((double)0.5F + (double)0.5F * Math.sin((double)System.currentTimeMillis() / (double)160.0F + (double)var13 * 1.8)));
         Gfx.round(var0, var8 + 3 * var13, var9 + 10 - var14, 2, var14, 1, var10, 1.0F);
      }

      Gfx.text(var0, Gfx.ellipsize(var11, var3 - var8 - 35), var8 + 15, var9 + 2, var10, 1.0F, false);
   }
}
