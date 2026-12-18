package dev.neonlyrics.hud;

import com.mojang.blaze3d.platform.NativeImage;
import dev.neonlyrics.NeonLyrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.ImageObserver;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public final class Cover {
   private static final Identifier ID = Identifier.fromNamespaceAndPath("neonlyrics", "cover");
   private static final Identifier ID_SQ = Identifier.fromNamespaceAndPath("neonlyrics", "cover_sq");
   private static final int SIZE = 64;
   private static final int SQ = 256;
   private static volatile Pending pending;
   private static volatile boolean clearPending;
   private static volatile long loadedAt = 0L;
   private static DynamicTexture tex;
   private static DynamicTexture texSq;
   private static boolean ready;
   private static long shownAt;
   private static int col1 = -1;
   private static int col2 = -1;

   private Cover() {
   }

   public static void load(byte[] var0) {
      try {
         BufferedImage var1 = ImageIO.read(new ByteArrayInputStream(var0));
         if (var1 == null) {
            return;
         }

         BufferedImage var2 = scale(var1, 384);
         float var3 = 192.0F;

         for(int var4 = 0; var4 < 384; ++var4) {
            for(int var5 = 0; var5 < 384; ++var5) {
               float var6 = (float)var5 + 0.5F - var3;
               float var7 = (float)var4 + 0.5F - var3;
               float var8 = Math.max(0.0F, Math.min(1.0F, var3 - (float)Math.sqrt((double)(var6 * var6 + var7 * var7))));
               int var9 = var2.getRGB(var5, var4);
               var2.setRGB(var5, var4, Math.round((float)(var9 >>> 24 & 255) * var8) << 24 | var9 & 16777215);
            }
         }

         BufferedImage var11 = scale(var1, 512);
         float var12 = 23.04F;

         for(int var13 = 0; var13 < 512; ++var13) {
            for(int var15 = 0; var15 < 512; ++var15) {
               float var17 = cornerA(var15, var13, 512, var12);
               if (!(var17 >= 1.0F)) {
                  int var18 = var11.getRGB(var15, var13);
                  var11.setRGB(var15, var13, Math.round((float)(var18 >>> 24 & 255) * var17) << 24 | var18 & 16777215);
               }
            }
         }

         int var14 = avg(var11, 0, 256);
         int var16 = avg(var11, 256, 512);
         pending = new Pending(png(var2), png(var11), var14, var16);
         loadedAt = System.currentTimeMillis();
      } catch (Throwable var10) {
         NeonLyrics.LOG.debug("Cover konnte nicht geladen werden", var10);
      }

   }

   private static BufferedImage scale(BufferedImage src, int size) {
      BufferedImage img = new BufferedImage(size, size, 2);
      Graphics2D g2 = img.createGraphics();
      g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      int s = Math.min(src.getWidth(), src.getHeight());
      int ox = (src.getWidth() - s) / 2;
      int oy = (src.getHeight() - s) / 2;
      g2.drawImage(src, 0, 0, size, size, ox, oy, ox + s, oy + s, (ImageObserver)null);
      g2.dispose();
      return img;
   }

   private static float cornerA(int x, int y, int n, float r) {
      float cx = (float)x + 0.5F;
      float cy = (float)y + 0.5F;
      float qx = Math.max(0.0F, Math.max(r - cx, cx - ((float)n - r)));
      float qy = Math.max(0.0F, Math.max(r - cy, cy - ((float)n - r)));
      if (qx != 0.0F && qy != 0.0F) {
         float d = (float)Math.sqrt((double)(qx * qx + qy * qy));
         return Math.max(0.0F, Math.min(1.0F, r - d + 0.5F));
      } else {
         return 1.0F;
      }
   }

   private static int avg(BufferedImage img, int y0, int y1) {
      long r = 0L;
      long g = 0L;
      long b = 0L;
      long n = 0L;

      for(int y = y0; y < y1; y += 4) {
         for(int x = 0; x < img.getWidth(); x += 4) {
            int c = img.getRGB(x, y);
            r += (long)(c >> 16 & 255);
            g += (long)(c >> 8 & 255);
            b += (long)(c & 255);
            ++n;
         }
      }

      if (n == 0L) {
         return 2105380;
      } else {
         return (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
      }
   }

   private static byte[] png(BufferedImage img) throws Exception {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      ImageIO.write(img, "png", out);
      return out.toByteArray();
   }

   public static void clear() {
      clearPending = true;
   }

   public static long loadedAt() {
      return loadedAt;
   }

   private static void sync() {
      if (clearPending) {
         clearPending = false;
         ready = false;
         col2 = -1;
         col1 = -1;
      }

      Pending p = pending;
      if (p != null) {
         pending = null;

         try {
            NativeImage a = NativeImage.read(p.round());
            NativeImage b = NativeImage.read(p.square());
            TextureManager tm = Minecraft.getInstance().getTextureManager();
            if (tex == null) {
               tex = new DynamicTexture(() -> "neonlyrics_cover", a);
               tm.register(ID, tex);
            } else {
               tex.setPixels(a);
               tex.upload();
            }

            if (texSq == null) {
               texSq = new DynamicTexture(() -> "neonlyrics_cover_sq", b);
               tm.register(ID_SQ, texSq);
            } else {
               texSq.setPixels(b);
               texSq.upload();
            }

            col1 = p.c1();
            col2 = p.c2();
            ready = true;
            shownAt = System.currentTimeMillis();
         } catch (Throwable var4) {
            ready = false;
         }

      }
   }

   public static boolean draw(GuiGraphicsExtractor g, int x, int y, int size, float alpha) {
      if (!NeonLyrics.cfg().albumCover) {
         return false;
      } else {
         try {
            sync();
            if (!ready) {
               return false;
            } else {
               float in = Anim.outCubic(Anim.since(shownAt, 350L));
               g.blit(RenderPipelines.GUI_TEXTURED, ID, x, y, 0.0F, 0.0F, size, size, size, size, Gfx.argb(16777215, alpha * in));
               return in > 0.5F;
            }
         } catch (Throwable var6) {
            ready = false;
            return false;
         }
      }
   }

   public static boolean drawSquare(GuiGraphicsExtractor g, int x, int y, int size, float alpha) {
      try {
         sync();
         if (!ready) {
            return false;
         } else {
            float in = Anim.outCubic(Anim.since(shownAt, 450L));
            g.blit(RenderPipelines.GUI_TEXTURED, ID_SQ, x, y, 0.0F, 0.0F, size, size, size, size, Gfx.argb(16777215, alpha * in));
            return true;
         }
      } catch (Throwable var6) {
         ready = false;
         return false;
      }
   }

   public static int[] colors() {
      sync();
      return ready && col1 >= 0 ? new int[]{col1, col2} : null;
   }

   public static float fade() {
      return ready ? Anim.outCubic(Anim.since(shownAt, 600L)) : 0.0F;
   }

   private static record Pending(byte[] round, byte[] square, int c1, int c2) {
   }
}
