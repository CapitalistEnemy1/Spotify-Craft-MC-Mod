package net.anonbot.radiomod;

import com.mojang.blaze3d.platform.Window;
import dev.neonlyrics.Bridge;
import dev.neonlyrics.hud.Gfx;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.components.toasts.Toast.Visibility;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

public class RadioToast implements Toast {
   private static final int[] WIDTHS = new int[]{200, 230, 260, 290};
   private static final int[] HEIGHTS = new int[]{32, 46, 60, 60};
   private static final int[] ICONS = new int[]{20, 36, 50, 50};
   private final String stationName;
   private final String songName;
   private final String faviconUrl;
   private final RadioModClient modClient;
   private final int size;
   private Toast.Visibility visibility;
   private long timeLeftMs;
   private long lastRenderTime;
   private boolean wasClicked;

   public RadioToast(String var1, String var2, int var3, String var4, RadioModClient var5, int var6) {
      this.visibility = Visibility.SHOW;
      this.wasClicked = false;
      this.stationName = var1;
      this.songName = var2;
      this.faviconUrl = var4;
      this.modClient = var5;
      this.size = Math.max(0, Math.min(3, var6));
      this.timeLeftMs = (long)var3 * 1000L;
      this.lastRenderTime = -1L;
   }

   public int width() {
      return WIDTHS[this.size];
   }

   public int height() {
      return HEIGHTS[this.size];
   }

   public Toast.Visibility getWantedVisibility() {
      return this.visibility;
   }

   public void update(ToastManager var1, long var2) {
   }

   public void extractRenderState(GuiGraphicsExtractor var1, Font var2, long var3) {
      long var5 = System.currentTimeMillis();
      if (this.lastRenderTime < 0L) {
         this.lastRenderTime = var5;
      } else {
         long var7 = var5 - this.lastRenderTime;
         this.lastRenderTime = var5;
         int var9 = WIDTHS[this.size];
         int var10 = HEIGHTS[this.size];
         int var11 = ICONS[this.size];
         Minecraft var12 = Minecraft.getInstance();
         Window var13 = var12.getWindow();
         double var14 = var12.mouseHandler.xpos * (double)var13.getGuiScaledWidth() / (double)var13.getScreenWidth();
         double var16 = var12.mouseHandler.ypos * (double)var13.getGuiScaledHeight() / (double)var13.getScreenHeight();
         Matrix3x2fStack var18 = var1.pose();
         float var19 = var18.m20();
         float var20 = var18.m21();
         boolean var21 = var14 >= (double)var19 && var14 <= (double)(var19 + (float)var9) && var16 >= (double)var20 && var16 <= (double)(var20 + (float)var10);
         if (!var21) {
            this.timeLeftMs -= var7;
         }

         if (this.timeLeftMs <= 0L) {
            this.visibility = Visibility.HIDE;
         }

         skin(var1, 0, 0, var9, var10, -587202560, this);
         int var22 = (var10 - var11) / 2;
         String var23 = this.modClient != null ? this.modClient.getCurrentArtworkUrl() : null;
         Identifier var24 = null;
         if (var23 != null && !var23.isEmpty()) {
            var24 = RadioModClient.getIcon(var23);
         }

         if (var24 == null && this.faviconUrl != null && !this.faviconUrl.isEmpty()) {
            var24 = RadioModClient.getIcon(this.faviconUrl);
         }

         if (var24 != null) {
            var1.blit(GuiPipeline.TEXTURED, var24, 5, var22, 0.0F, 0.0F, var11, var11, var11, var11);
         } else {
            this.renderFaviconOrFallback(var1, var11, var22);
         }

         int var25 = var11 + 10;
         int var26 = var9 - var25 - 15;
         int var10000 = var10 / 2;
         Objects.requireNonNull(var2);
         int var27 = var10000 - 9 - 2;
         int var28 = var10 / 2 + 2;
         ActiveTextCollector var29 = var1.textRenderer();
         String var30 = var2.plainSubstrByWidth(this.stationName, var26);
         Component.literal("§a" + var30);
         if (this.songName != null) {
            int var31 = var2.width(this.songName);
            if (var31 <= var26) {
               Component.literal("§f" + this.songName);
            } else {
               String var10001 = this.songName;
               String var32 = var2.plainSubstrByWidth(var10001, var26 - var2.width("...")) + "...";
               Component.literal("§f" + var32);
            }
         }

         byte var39 = 10;
         byte var40 = 10;
         int var33 = var9 - var39 - 3;
         int var34 = var10 - var40 - 3;
         boolean var35 = var14 >= (double)(var19 + (float)var33) && var14 <= (double)(var19 + (float)var33 + (float)var39) && var16 >= (double)(var20 + (float)var34) && var16 <= (double)(var20 + (float)var34 + (float)var40);
         var1.fill(var33, var34, var33 + var39, var34 + var40, var35 ? -52429 : -1433927680);
         var1.fill(var33 + 2, var34 + var40 / 2 - 1, var33 + var39 - 2, var34 + var40 / 2 + 1, -1);
         long var36 = Minecraft.getInstance().getWindow().handle();
         boolean var41 = false;
         boolean var38 = Bridge.left(Minecraft.getInstance().mouseHandler.activeButton);
         if (var38 && !this.wasClicked) {
            this.wasClicked = true;
            if (var35) {
               RadioModClient.getInstance().getBlacklist().add(this.songName);
               RadioModClient.getInstance().saveConfig();
               this.visibility = Visibility.HIDE;
            }
         } else if (!var38) {
            this.wasClicked = false;
         }

      }
   }

   private void renderFaviconOrFallback(GuiGraphicsExtractor var1, int var2, int var3) {
      if (this.faviconUrl != null && !this.faviconUrl.isEmpty()) {
         Identifier var4 = RadioModClient.getIcon(this.faviconUrl);
         if (var4 != null) {
            var1.blit(GuiPipeline.TEXTURED, var4, 5, var3, 0.0F, 0.0F, var2, var2, var2, var2);
            return;
         }
      }

      var1.blit(GuiPipeline.TEXTURED, RadioModClient.FALLBACK_ICON, 5, var3, 0.0F, 0.0F, var2, var2, var2, var2);
   }

   static void skin(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5, RadioToast var6) {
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
