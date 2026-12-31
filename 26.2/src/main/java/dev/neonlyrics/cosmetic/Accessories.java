package dev.neonlyrics.cosmetic;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.compat.MultiBufferSource;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.lyrics.NowPlaying;
import dev.neonlyrics.lyrics.SpotifyClient;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class Accessories {
   public static final String[] HATS = new String[]{"none", "headphones", "cone", "crown", "halo", "pumpkin", "flame_crown", "saturn", "storm_cloud", "unicorn", "disco_ball", "rubber_duck", "octopus", "cat_ears", "devil_horns", "top_hat", "cap", "party_hat", "viking", "bunny_ears", "note_ring", "flower_crown", "beanie", "visor", "witch_hat", "antennae", "mushroom"};
   public static final Identifier WHITE = Identifier.fromNamespaceAndPath("neonlyrics", "cosmetic/white");
   private static boolean whiteReady;
   private static boolean whiteFailed;
   private static final float[][] MESH;
   private static final boolean[] TRIED;
   private static final int STRIDE = 14;

   private Accessories() {
   }

   private static float[] mesh(int i) {
      if (TRIED[i]) {
         return MESH[i];
      } else {
         TRIED[i] = true;

         try {
            String var10001 = HATS[i];
            InputStream in = Accessories.class.getResourceAsStream("/assets/neonlyrics/models/" + var10001 + ".bin");

            Object var11;
            label85: {
               Object var10;
               label95: {
                  try {
                     if (in == null) {
                        var10 = null;
                        break label95;
                     }

                     ByteBuffer b = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
                     if (b.getInt() != 827149390) {
                        var11 = null;
                        break label85;
                     }

                     int n = b.getInt();
                     float[] m = new float[n * 14];

                     for(int t = 0; t < n; ++t) {
                        for(int k = 0; k < 12; ++k) {
                           m[t * 14 + k] = b.getFloat();
                        }

                        m[t * 14 + 12] = Float.intBitsToFloat(b.getInt());
                        m[t * 14 + 13] = (float)b.getInt();
                     }

                     MESH[i] = m;
                  } catch (Throwable var8) {
                     if (in != null) {
                        try {
                           in.close();
                        } catch (Throwable var7) {
                           var8.addSuppressed(var7);
                        }
                     }

                     throw var8;
                  }

                  if (in != null) {
                     in.close();
                  }

                  return MESH[i];
               }

               if (in != null) {
                  in.close();
               }

               return (float[])var10;
            }

            if (in != null) {
               in.close();
            }

            return (float[])var11;
         } catch (Throwable t) {
            NeonLyrics.LOG.warn("Hut-Modell fehlt: " + HATS[i], t);
            return MESH[i];
         }
      }
   }

   public static boolean whiteTex() {
      return white();
   }

   public static void uploadCape(Identifier id, byte[] data) throws Exception {
      Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "spotifycraft_cape", NativeImage.read(data)));
   }

   private static boolean white() {
      if (whiteReady) {
         return true;
      } else if (whiteFailed) {
         return false;
      } else {
         try {
            BufferedImage img = new BufferedImage(4, 4, 2);

            for(int y = 0; y < 4; ++y) {
               for(int x = 0; x < 4; ++x) {
                  img.setRGB(x, y, -1);
               }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            Minecraft.getInstance().getTextureManager().register(WHITE, new DynamicTexture(() -> "neonlyrics_white", NativeImage.read(out.toByteArray())));
            whiteReady = true;
         } catch (Throwable var3) {
            whiteFailed = true;
         }

         return whiteReady;
      }
   }

   public static void render(Minecraft mc, MultiBufferSource buffers, Matrix4f base, Vec3 cam, float pt) {
      Config c = NeonLyrics.cfg();
      if ((c.backStyle != 0 || c.buddy != 0) && mc.player != null && !mc.player.isInvisible()
            && !mc.player.isSleeping() && !mc.player.isSwimming() && !mc.player.isFallFlying()
            && (!mc.options.getCameraType().isFirstPerson() || dev.neonlyrics.hud.Studio.camera() != 0) && white()) {
         dev.neonlyrics.hud.Wardrobe.draw(buffers, buffers.getBuffer(RenderTypes.entityCutout(WHITE)), base, mc.player, cam, pt);
      }
      int idx = c.hat;
      if (idx > 0 && idx < HATS.length) {
         LocalPlayer pl = mc.player;
         if (pl != null && !pl.isInvisible() && !pl.isSleeping() && !pl.isSwimming() && !pl.isFallFlying()) {
            if (!mc.options.getCameraType().isFirstPerson() || dev.neonlyrics.hud.Studio.camera() != 0) {
               float[] m = mesh(idx);
               if (m != null && white()) {
                  Vec3 pos = pl.getPosition(pt);
                  double neckY = pos.y + (double)pl.getEyeHeight() - 0.22;
                  float yaw = (float)Math.toRadians((double)Mth.rotLerp(pt, pl.yHeadRotO, pl.yHeadRot));
                  float pitch = (float)Math.toRadians((double)pl.getViewXRot(pt));
                  float cy = (float)Math.cos((double)(-yaw));
                  float sy = (float)Math.sin((double)(-yaw));
                  float cp = (float)Math.cos((double)pitch);
                  float sp = (float)Math.sin((double)pitch);
                  float s = 0.060937498F;
                  double ox = pos.x - cam.x;
                  double oy = neckY - cam.y;
                  double oz = pos.z - cam.z;

                  int light;
                  try {
                     BlockPos bp = BlockPos.containing(pos.x, neckY + 0.3, pos.z);
                     light = LightCoordsUtil.pack(mc.level.getBrightness(LightLayer.BLOCK, bp), mc.level.getBrightness(LightLayer.SKY, bp));
                  } catch (Throwable var49) {
                     light = 15728880;
                  }

                  NowPlaying np = SpotifyClient.now();
                  float beat = np.playing ? np.beatPulse(np.progressNow(c.lyricsOffsetMs)) : 0.0F;
                  float glow = c.hatGlow ? 0.75F + 0.25F * beat : 0.55F;
                  VertexConsumer vc = buffers.getBuffer(RenderTypes.entityCutout(WHITE));
                  int n = m.length / 14;
                  float[] v = new float[9];

                  for(int t = 0; t < n; ++t) {
                     int o = t * 14;
                     float nx = m[o + 9];
                     float ny = m[o + 10];
                     float nz = m[o + 11];
                     float ny1 = ny * cp - nz * sp;
                     float nz1 = ny * sp + nz * cp;
                     float nx2 = nx * cy + nz1 * sy;
                     float nz2 = -nx * sy + nz1 * cy;

                     for(int k = 0; k < 3; ++k) {
                        float x = m[o + k * 3] * s;
                        float y = (m[o + k * 3 + 1] + 4.0F) * s;
                        float z = m[o + k * 3 + 2] * s;
                        float y1 = y * cp - z * sp;
                        float z1 = y * sp + z * cp;
                        v[k * 3] = x * cy + z1 * sy;
                        v[k * 3 + 1] = y1;
                        v[k * 3 + 2] = -x * sy + z1 * cy;
                     }

                     int rgb = Float.floatToRawIntBits(m[o + 12]);
                     boolean em = m[o + 13] > 0.5F;
                     int li = light;
                     int col;
                     if (em) {
                        int r = Math.min(255, Math.round((float)(rgb >> 16 & 255) * (0.6F + 0.6F * glow)));
                        int g = Math.min(255, Math.round((float)(rgb >> 8 & 255) * (0.6F + 0.6F * glow)));
                        int bl = Math.min(255, Math.round((float)(rgb & 255) * (0.6F + 0.6F * glow)));
                        col = -16777216 | r << 16 | g << 8 | bl;
                        li = 15728880;
                     } else {
                        col = -16777216 | rgb;
                     }

                     for(int k = 0; k < 4; ++k) {
                        int kk = Math.min(k, 2);
                        vc.addVertex(base, (float)(ox + (double)v[kk * 3]), (float)(oy + (double)v[kk * 3 + 1]), (float)(oz + (double)v[kk * 3 + 2])).setColor(col).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(li).setNormal(nx2, ny1, nz2);
                     }
                  }

               }
            }
         }
      }
   }

   static {
      MESH = new float[HATS.length][];
      TRIED = new boolean[HATS.length];
   }
}
