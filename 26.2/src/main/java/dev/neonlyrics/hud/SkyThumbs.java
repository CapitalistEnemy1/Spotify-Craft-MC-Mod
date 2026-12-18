package dev.neonlyrics.hud;

import com.mojang.blaze3d.platform.NativeImage;
import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Storage;
import dev.neonlyrics.sky.LiveSky;
import dev.neonlyrics.sky.SkyPainter;
import dev.neonlyrics.sky.SkyPreset;
import dev.neonlyrics.sky.SkyTextures;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class SkyThumbs {
   public static final int TW = 288;
   public static final int TH = 162;
   private static final ExecutorService EXEC = Executors.newSingleThreadExecutor((r) -> {
      Thread t = new Thread(r, "NeonLyrics-Thumbs");
      t.setDaemon(true);
      t.setPriority(1);
      return t;
   });
   private static final Map<String, String> SHOWN = new HashMap();
   private static final Set<String> QUEUED = ConcurrentHashMap.newKeySet();
   private static final ConcurrentLinkedQueue<Done> DONE = new ConcurrentLinkedQueue();
   private static final int CACHE_VER = 12;
   private static long lastUpload = 0L;

   private SkyThumbs() {
   }

   private static float[] look(String kind) {
      float[] var10000;
      switch (kind) {
         case "SYNTHWAVE":
            var10000 = new float[]{180.0F, 11.0F};
            break;
         case "BLACK_HOLE":
            var10000 = new float[]{165.0F, 22.0F};
            break;
         case "MIDNIGHT":
         case "BLOOD_MOON":
            var10000 = new float[]{200.0F, 22.0F};
            break;
         case "GOLDEN_HOUR":
            var10000 = new float[]{200.0F, 12.0F};
            break;
         case "COSMOS":
            var10000 = new float[]{60.0F, 28.0F};
            break;
         case "DEEP_SEA":
            var10000 = new float[]{40.0F, 32.0F};
            break;
         case "SAKURA":
            var10000 = new float[]{60.0F, 12.0F};
            break;
         case "COTTON_CANDY":
            var10000 = new float[]{120.0F, 26.0F};
            break;
         case "NEBULA":
            var10000 = new float[]{40.0F, 26.0F};
            break;
         case "NEON_CITY":
            var10000 = new float[]{60.0F, 16.0F};
            break;
         case "FROST":
            var10000 = new float[]{210.0F, 24.0F};
            break;
         case "PULSAR":
            var10000 = new float[]{30.0F, 34.0F};
            break;
         case "PRISM":
         case "MATRIX":
         case "INFERNO":
         case "AQUARELL":
            var10000 = new float[]{60.0F, 24.0F};
            break;
         default:
            var10000 = new float[]{150.0F, 20.0F};
      }

      return var10000;
   }

   public static boolean draw(GuiGraphicsExtractor g, SkyPreset p, int x, int y, int w, int h, float alpha) {
      if (p.painted()) {
         String var10001 = p.name();
         Identifier img = Identifier.fromNamespaceAndPath("neonlyrics", "textures/gui/skythumbs/" + var10001.toLowerCase(Locale.ROOT) + ".png");
         g.blit(RenderPipelines.GUI_TEXTURED, img, x, y, 0.0F, 0.0F, w, h, w, h, Gfx.argb(16777215, alpha));
         return true;
      } else {
         upload();
         SkyPainter.Spec s = SkyTextures.spec(p);
         String key = SkyTextures.key(s);
         String shown = (String)SHOWN.get(p.name());
         if (!key.equals(shown)) {
            request(p, s, key);
         }

         if (shown == null) {
            return false;
         } else {
            Identifier id = id(p);
            g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0.0F, 0.0F, w, h, w, h, Gfx.argb(16777215, alpha));
            return true;
         }
      }
   }

   public static Identifier texture(SkyPreset p) {
      upload();
      SkyPainter.Spec s = SkyTextures.spec(p);
      String key = SkyTextures.key(s);
      String shown = (String)SHOWN.get(p.name());
      if (!key.equals(shown)) {
         request(p, s, key);
      }

      return shown == null ? null : id(p);
   }

   private static Path cacheFile(String key) {
      try {
         return Storage.dir().resolve("thumbs").resolve("v12_" + Integer.toHexString(key.hashCode()) + "_288.png");
      } catch (Throwable var2) {
         return null;
      }
   }

   private static Identifier id(SkyPreset p) {
      String var10001 = p.name();
      return Identifier.fromNamespaceAndPath("neonlyrics", "thumb/" + var10001.toLowerCase(Locale.ROOT));
   }

   private static void request(SkyPreset p, SkyPainter.Spec s, String key) {
      if (QUEUED.add(key)) {
         EXEC.execute(() -> {
            try {
               Path file = cacheFile(key);
               if (file != null && Files.isRegularFile(file, new LinkOption[0])) {
                  DONE.add(new Done(p.name(), key, NativeImage.read(Files.readAllBytes(file))));
                  return;
               }

               float[] lk = look(s.kind());
               int[] px = (new LiveSky()).view(p, s.a1(), s.a2(), (double)12.0F, 288, 162, lk[0], -lk[1], 78.0F);
               BufferedImage img = new BufferedImage(288, 162, 2);
               img.setRGB(0, 0, 288, 162, px, 0, 288);
               ByteArrayOutputStream out = new ByteArrayOutputStream();
               ImageIO.write(img, "png", out);
               byte[] png = out.toByteArray();
               if (file != null) {
                  try {
                     Files.createDirectories(file.getParent());
                     Files.write(file, png, new OpenOption[0]);
                  } catch (Exception var10) {
                  }
               }

               DONE.add(new Done(p.name(), key, NativeImage.read(png)));
            } catch (Throwable t) {
               NeonLyrics.LOG.debug("Himmel-Vorschau fehlgeschlagen", t);
            }

         });
      }
   }

   private static void upload() {
      long frame = System.nanoTime() / 5000000L;
      if (frame != lastUpload) {
         Done d = (Done)DONE.poll();
         if (d != null) {
            lastUpload = frame;

            try {
               SkyPreset p = SkyPreset.valueOf(d.name());
               Minecraft.getInstance().getTextureManager().register(id(p), new DynamicTexture(() -> "neonlyrics_thumb_" + d.name(), d.img()));
               SHOWN.put(d.name(), d.key());
            } catch (Throwable var4) {
               d.img().close();
            }

            QUEUED.remove(d.key());
         }
      }
   }

   private static record Done(String name, String key, NativeImage img) {
   }
}
