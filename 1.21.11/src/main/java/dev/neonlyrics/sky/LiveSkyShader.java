package dev.neonlyrics.sky;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat.class_5596;
import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.config.Storage;
import java.nio.file.Files;
import java.time.LocalDateTime;
import net.minecraft.class_1011;
import net.minecraft.class_1043;
import net.minecraft.class_10789;
import net.minecraft.class_12247;
import net.minecraft.class_1921;
import net.minecraft.class_290;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class LiveSkyShader {
   private static final class_2960 TEX = class_2960.method_60655("neonlyrics", "live_sky_params");
   private static final RenderPipeline PIPE;
   private static class_1921 type;
   private static class_1043 tex;
   private static int state;
   private static final int[] last;
   private static final int[] next;

   private LiveSkyShader() {
   }

   public static boolean ready() {
      if (state != 0) {
         return state > 0;
      } else {
         try {
            if (!RenderSystem.getDevice().precompilePipeline(PIPE).isValid()) {
               NeonLyrics.LOG.warn("Himmel-Shader laesst sich nicht kompilieren - nehme den alten Himmel");
               state = -1;
               return false;
            }

            class_1011 img = new class_1011(16, 1, false);
            tex = new class_1043(() -> "neonlyrics_live_sky", img);
            class_310.method_1551().method_1531().method_4616(TEX, tex);
            type = class_1921.method_75940("neonlyrics_live_sky", class_12247.method_75927(PIPE).method_75934("Sampler0", TEX).method_75938());
            state = 1;
            NeonLyrics.LOG.info("Himmel-Shader aktiv");
         } catch (Throwable t) {
            NeonLyrics.LOG.warn("Himmel-Shader nicht verfuegbar - nehme den alten Himmel", t);
            state = -1;
         }

         status(state > 0 ? "aktiv" : "aus (alter Himmel)");
         return state > 0;
      }
   }

   private static void status(String s) {
      try {
         String gpu = "";

         try {
            String var10000 = RenderSystem.getDevice().getRenderer();
            gpu = var10000 + " / " + RenderSystem.getDevice().getVersion();
         } catch (Throwable var3) {
         }

         Files.writeString(Storage.dir().resolve("sky-status.txt"), String.valueOf(LocalDateTime.now()) + "\nHimmel-Shader: " + s + "\nGrafik: " + gpu + "\n");
      } catch (Throwable var4) {
      }

   }

   public static void disable(Throwable t) {
      NeonLyrics.LOG.warn("Himmel-Shader abgeschaltet", t);
      state = -1;
      status("Fehler beim Zeichnen: " + String.valueOf(t));
   }

   public static class_1921 type() {
      return type;
   }

   public static void params(SkyPreset p, int a1, int a2, double t, Config c, Matrix4f pose) {
      float pattern = 1.0F;
      float lively = 0.6F;
      float breath = 1.0F;
      float aurora = 1.0F;
      if (c != null) {
         pattern = Math.max(0.2F, Math.min(1.5F, c.skyPattern));
         lively = Math.max(0.0F, Math.min(1.0F, c.skyLively));
         breath = c.skyBreath <= 0.01F ? 1.0F : 0.85F + 0.15F * (float)Math.sin(t * 0.45 * (double)Math.max(0.2F, c.skyBreath));
         aurora = c.fxAurora ? 1.0F : 0.0F;
      }

      next[0] = rgba(p.top, 255);
      next[1] = rgba(p.horizon, 255);
      next[2] = rgba(a1, 255);
      next[3] = rgba(a2, 255);
      LiveSky.Body b = LiveSky.body(p);
      next[4] = b == null ? 0 : rgba(b.color(), b.kind() + 1);
      next[5] = bytes(b8(pattern / 1.5F), b8(lively), b8(breath), b8(aurora));
      next[6] = b == null ? 0 : pair(b.az() * (double)100.0F, (b.el() + (double)90.0F) * (double)100.0F);
      next[7] = (b == null ? 0 : pair(b.radius() * (double)1000.0F, (double)0.0F) & -65536) | p.ordinal() << 8;
      Matrix3f inv = (new Matrix3f()).set(pose).invert();
      float[] m = new float[]{inv.m00, inv.m01, inv.m02, inv.m10, inv.m11, inv.m12, inv.m20, inv.m21, inv.m22, 0.0F};

      for(int i = 0; i < 5; ++i) {
         next[8 + i] = pair(enc(m[i * 2]), enc(m[i * 2 + 1]));
      }

      boolean changed = false;

      for(int i = 0; i < 16; ++i) {
         if (next[i] != last[i]) {
            last[i] = next[i];
            changed = true;
            int v = next[i];
            tex.method_4525().method_61941(i, 0, (v & 255) << 24 | v >>> 8);
         }
      }

      if (changed) {
         tex.method_4524();
      }

   }

   private static int pair(double v1, double v2) {
      int a = (int)Math.max(0L, Math.min(65535L, Math.round(v1)));
      int b = (int)Math.max(0L, Math.min(65535L, Math.round(v2)));
      return a << 16 | b;
   }

   private static double enc(float v) {
      return ((double)Math.max(-2.0F, Math.min(2.0F, v)) + (double)2.0F) / (double)4.0F * (double)65535.0F;
   }

   private static int b8(float v) {
      return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
   }

   private static int rgba(int rgb, int a) {
      return (rgb & 16777215) << 8 | a & 255;
   }

   private static int bytes(int r, int g, int b, int a) {
      return r << 24 | g << 16 | b << 8 | a;
   }

   static {
      PIPE = RenderPipeline.builder(new RenderPipeline.Snippet[0]).withLocation(class_2960.method_60655("neonlyrics", "pipeline/live_sky")).withUniform("DynamicTransforms", class_10789.field_60031).withUniform("Projection", class_10789.field_60031).withVertexShader(class_2960.method_60655("neonlyrics", "core/live_sky")).withFragmentShader(class_2960.method_60655("neonlyrics", "core/live_sky")).withSampler("Sampler0").withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false).withVertexFormat(class_290.field_1575, class_5596.field_27382).build();
      state = 0;
      last = new int[16];
      next = new int[16];
   }
}
