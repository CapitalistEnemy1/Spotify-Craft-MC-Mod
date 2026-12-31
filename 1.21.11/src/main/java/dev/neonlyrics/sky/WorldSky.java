package dev.neonlyrics.sky;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.cosmetic.Accessories;
import dev.neonlyrics.cosmetic.DeathFx;
import dev.neonlyrics.cosmetic.PhoneMenu;
import dev.neonlyrics.hud.Anim;
import dev.neonlyrics.hud.Gfx;
import dev.neonlyrics.hud.Theme;
import dev.neonlyrics.lyrics.NowPlaying;
import dev.neonlyrics.lyrics.SpotifyClient;
import dev.neonlyrics.util.AutoPerf;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.class_12249;
import net.minecraft.class_1937;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_4184;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import net.minecraft.class_746;
import net.minecraft.class_327.class_6415;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class WorldSky {
   private static final Random RND = new Random();
   private static float[][] stars;
   private static final List<float[]> shooting = new ArrayList();
   private static long nextShooting = 0L;
   private static final long T0 = System.currentTimeMillis();
   private static double[][] parts = new double[0][];
   private static SkyPreset.Weather partType = null;
   private static long lastNanos = System.nanoTime();
   private static final Anim visible = new Anim((double)0.0F, (double)3.0F);
   private static final Anim outside = new Anim((double)0.0F, (double)2.0F);
   private static final Anim musicCalm = new Anim((double)1.0F, (double)1.5F);
   private static double fx;
   private static double fy;
   private static double fz;
   private static double rx;
   private static double ry;
   private static double rz;
   private static double ux;
   private static double uy;
   private static double uz;
   private static float camYaw;
   private static float camPitch;
   private static double dist;
   private static double texDist;
   private static double skyD;
   private static boolean skyOpen = true;
   private static Matrix4f base;
   private static double skyTime = (double)1000.0F;
   private static double breathT = (double)0.0F;
   private static final float[] Q_STARS = new float[]{0.4F, 0.65F, 1.0F};
   private static final double[] Q_AURORA_STEP = new double[]{(double)7.0F, (double)4.5F, (double)3.0F};
   private static final float[] Q_WEATHER = new float[]{0.3F, 0.55F, 0.85F};
   private static final int[] Q_DOME = new int[]{36, 30, 24};
   private static final int[] Q_MOON = new int[]{10, 14, 20};
   private static final int[] Q_GLOW = new int[]{0, 2, 4};
   private static class_4588 quads;
   private static final double[][] RING = new double[16][3];
   private static int ringPos = 0;
   private static final float[] DAY_AL = new float[]{0.0F, 0.55F, 0.9F, 0.97F, 0.985F, 0.99F, 0.99F};
   private static final double[] DOME_EL = new double[]{(double)-6.0F, (double)0.0F, (double)8.0F, (double)20.0F, (double)38.0F, (double)62.0F, (double)90.0F};
   private static final float[] DOME_AL = new float[]{0.0F, 0.3F, 0.42F, 0.52F, 0.6F, 0.64F, 0.64F};
   private static final float[] DOME_A;
   private static final int[] DOME_C;
   private static double[][][] domeGridCache;
   private static int domeGridStep;
   private static double flashNext;
   private static double flashT0;
   private static double[][] bolt;
   public static final int[][] PALETTES;
   public static final String[] PALETTE_KEYS;
   private static final double[][][] CONST;
   private static String introTrack;
   private static long introStart;
   private static double introAz;
   private static double introEl;
   private static final int PF = 11;
   private static final double[] TEX_EL;
   private static final float MESH_EL0 = -4.0F;
   private static final float MESH_EL1 = 90.0F;
   private static int meshVer;
   private static int meshNA;
   private static int meshNE;
   private static double meshStep;
   private static float[] mX;
   private static float[] mY;
   private static float[] mZ;
   private static float[] mAz;
   private static float[] mEl;
   private static int[] mBase;
   private static int[] mFrame;
   private static int[] mStamp;
   private static byte[] mDetail;
   private static int frameNo;
   private static double liveStep;
   private static int liveNA;
   private static int liveNE;
   private static float[] lX;
   private static float[] lY;
   private static float[] lZ;
   private static float[] lEl;
   private static int[] lCol;
   private static int[] lStamp;
   private static SkyPreset lastLive;
   private static long liveSince;
   private static float fogR;
   private static float fogG;
   private static float fogB;
   private static float fogMix;
   private static final int[] SUB_COL;
   private static final float[][] SUB_P;
   private static final ArrayDeque<double[]> TRAIL;
   private static long lastTrail;
   private static double lastTx;
   private static double lastTz;
   private static double lastSide;
   private static SkyLine active;
   private static final List<SkyLine> exiting;
   private static int activeIdx;
   private static String activeTrack;
   private static final Matrix4f M0;
   private static final Matrix4f TMP;
   private static final Matrix4f WM;
   private static final Matrix4f SCR;
   private static final Map<String, class_2561> COMP;
   private static int compFont;
   public static final int[] LYRIC_COLORS;

   private WorldSky() {
   }

   private static int q() {
      return AutoPerf.quality();
   }

   public static void render(WorldRenderContext ctx) {
      {
         AutoPerf.frame();
         AutoPerf.begin();

         try {
            renderSky(ctx);
         } finally {
            AutoPerf.end();
         }

      }
   }

   private static void renderSky(WorldRenderContext ctx) {
      fogMix = 0.0F;
      class_310 mc = class_310.method_1551();
      if (mc.field_1724 != null && mc.field_1687 != null) {
         Config c = NeonLyrics.cfg();
         SkyPreset p = SkyPreset.get(c.sky);
         long nowNs = System.nanoTime();
         float dt = Math.min(0.1F, (float)(nowNs - lastNanos) / 1.0E9F);
         lastNanos = nowNs;
         float pt = mc.method_61966().method_60637(false);
         class_4184 mainCam = mc.field_1773.method_19418();
         camYaw = mainCam.method_19330();
         camPitch = mainCam.method_19329();
         double y = Math.toRadians((double)camYaw);
         double pi = Math.toRadians((double)camPitch);
         fx = -Math.sin(y) * Math.cos(pi);
         fy = -Math.sin(pi);
         fz = Math.cos(y) * Math.cos(pi);
         rx = -Math.cos(y);
         ry = (double)0.0F;
         rz = -Math.sin(y);
         ux = ry * fz - rz * fy;
         uy = rz * fx - rx * fz;
         uz = rx * fy - ry * fx;
         dist = Math.max((double)40.0F, Math.min((double)180.0F, (double)(mc.field_1690.method_38521() * 16) * 0.7));
         texDist = Math.max(dist * 0.975, (double)(mc.field_1690.method_38521() * 16) * 0.8);
         skyD = Math.max(dist, (double)(mc.field_1690.method_38521() * 16) * 1.04 + (double)8.0F);
         boolean overworld = mc.field_1687.method_27983() == class_1937.field_25179;
         float vis = visible.target(p != null && overworld ? (double)1.0F : (double)0.0F).get();
         skyOpen = mc.field_1687.method_8311(mc.field_1724.method_24515().method_10084());
         float out = outside.target(skyOpen ? (double)1.0F : (double)0.0F).get();
         skyTime += (double)(dt * Math.max(0.1F, Math.min(3.0F, c.skySpeed)));
         breathT += (double)(dt * c.skyBreath) * 1.3;
         double t = skyTime;
         class_4587 ps = ctx.matrices();
         base = new Matrix4f(ps.method_23760().method_23761());
         class_4597 buffers = ctx.consumers();
         NowPlaying npm = SpotifyClient.now();
         float beat = 0.0F;
         float calm = 1.0F;
         if (c.fxSkyMusic && npm.hasTrack() && npm.playing) {
            long pr = npm.progressNow(c.lyricsOffsetMs + 120);
            beat = npm.beatPulse(pr);
            int li = npm.lineIndex(pr);
            boolean singing = li >= 0 && pr <= npm.lineEnd(li) + 300L;
            calm = musicCalm.target(singing ? (double)1.0F : (double)0.7F).get();
         }

         long tod = Math.floorMod(mc.field_1687.method_8532(), 24000L);
         float nightF = tod >= 13000L && tod <= 23000L ? 1.0F : (tod > 12000L && tod < 13000L ? (float)(tod - 12000L) / 1000.0F : (tod > 23000L ? 1.0F - (float)(tod - 23000L) / 1000.0F : 0.0F));
         float cover = 0.0F;
         float night = 1.0F;
         if (c.skyDay) {
            cover = 1.0F;
         } else if (c.fxDayNight) {
            night = 0.35F + 0.65F * nightF;
         }

         if (p != null && vis > 0.01F) {
            SkyTextures.update();
            float strength = p.strength * c.skyStrength * vis * night;
            quads = buffers.method_73477(class_12249.method_76023());
            if (c.fxSkyColor || cover > 0.01F) {
               drawDome(p, strength, cover * vis, mc);
            }

            LiveSky.MAIN.prepare(p, aurora1(p), aurora2(p), t, c);
            float liveA = vis * liveFade(p);
            float liveB = night * (0.92F + 0.08F * calm) * (1.0F + 0.12F * beat);
            updateFog(liveA, liveB);
            if (!drawLiveShader(p, liveA, liveB, t, c, buffers, mc)) {
               drawLiveSky(liveA, liveB, mc);
            }

            quads = null;
            quads = buffers.method_73477(class_12249.method_76023());
            if (p.stars > 0.0F && c.fxStars && AutoPerf.allow(5)) {
               drawStars(p, vis * night * (0.85F + 0.3F * beat), t);
            }

            if (p.stars > 0.0F && c.fxStars && c.fxConstellations && AutoPerf.allow(2)) {
               drawConstellations(vis * night);
            }

            if (p == SkyPreset.STORM && AutoPerf.allow(2)) {
               drawStorm(vis, t);
            }

            if ((p.shootingStars || p.stars >= 0.8F) && AutoPerf.allow(3)) {
               drawShooting(vis, dt);
            }

            drawBody(p, vis, t);
            quads = null;
            if (c.fxWeather && SkyTextures.spritesReady() && AutoPerf.allow(4) && overworld && c.weatherAmount > 0.01F && p.weather != SkyPreset.Weather.NONE && out > 0.01F) {
               class_243 cam = ctx.worldState().field_63082.field_63078;
               class_4588 ts = buffers.method_73477(class_12249.method_76022(SkyTextures.SPRITES));
               drawWeather(ts, p.weather, c.weatherAmount * (AutoPerf.allow(3) ? 1.0F : 0.5F), out, dt, t, cam);
            }
         }

         int lyricCol = c.lyricsColor >= 0 ? LYRIC_COLORS[Math.floorMod(c.lyricsColor, LYRIC_COLORS.length)] : (p == null ? Theme.accent() : p.lyricColor);
         if (c.lyricsSky && c.lyricsStyle == 0) {
            drawLyrics(mc, c, buffers, lyricCol, dt);
         }

         if (c.lyricsStyle == 1) {
            FloatWords.renderWorld(mc, c, buffers, base, ctx.worldState().field_63082.field_63078, pt, !skyOpen || c.lyricsUnderground);
         }

         if (c.fxSongIntro) {
            drawSongIntro(mc, c, buffers, lyricCol);
         }

         class_243 camV = ctx.worldState().field_63082.field_63078;
         if (c.trail > 0 || c.aura) {
            SkyTextures.update();
            drawPlayerFx(mc, c, buffers, camV, pt, t, p);
         }

         Accessories.render(mc, buffers, base, camV, pt);
         DeathFx.render(mc, buffers, base, camV, pt);
         PhoneMenu.render(mc, buffers, base, pt);
         base = null;
      }
   }

   private static double[] p(double x, double y, double z) {
      double[] r = RING[ringPos];
      ringPos = ringPos + 1 & 15;
      r[0] = x;
      r[1] = y;
      r[2] = z;
      return r;
   }

   private static double[] dir(double azDeg, double elDeg) {
      double a = Math.toRadians(azDeg);
      double e = Math.toRadians(elDeg);
      double ce = Math.cos(e);
      return p(-Math.sin(a) * ce, Math.sin(e), Math.cos(a) * ce);
   }

   private static void v(double x, double y, double z, int rgb, float a) {
      quads.method_22918(base, (float)x, (float)y, (float)z).method_39415(Gfx.argbRaw(rgb, a));
   }

   private static void quad(double[] p0, double[] p1, double[] p2, double[] p3, int c0, float a0, int c1, float a1, int c2, float a2, int c3, float a3) {
      if (!(a0 <= 0.003F) || !(a1 <= 0.003F) || !(a2 <= 0.003F) || !(a3 <= 0.003F)) {
         v(p0[0], p0[1], p0[2], c0, a0);
         v(p1[0], p1[1], p1[2], c1, a1);
         v(p2[0], p2[1], p2[2], c2, a2);
         v(p3[0], p3[1], p3[2], c3, a3);
         v(p3[0], p3[1], p3[2], c3, a3);
         v(p2[0], p2[1], p2[2], c2, a2);
         v(p1[0], p1[1], p1[2], c1, a1);
         v(p0[0], p0[1], p0[2], c0, a0);
      }
   }

   private static double[] at(double azDeg, double elDeg, double d) {
      double[] q = dir(azDeg, elDeg);
      q[0] *= d;
      q[1] *= d;
      q[2] *= d;
      return q;
   }

   private static void billboard(double cx, double cy, double cz, double size, int rgb, float a) {
      double s = size / (double)2.0F;
      double[] p0 = p(cx - rx * s - ux * s, cy - ry * s - uy * s, cz - rz * s - uz * s);
      double[] p1 = p(cx + rx * s - ux * s, cy + ry * s - uy * s, cz + rz * s - uz * s);
      double[] p2 = p(cx + rx * s + ux * s, cy + ry * s + uy * s, cz + rz * s + uz * s);
      double[] p3 = p(cx - rx * s + ux * s, cy - ry * s + uy * s, cz - rz * s + uz * s);
      cquad(p0, p1, p2, p3, rgb, a, rgb, a, rgb, a, rgb, a);
   }

   private static void streak(double ax, double ay, double az, double bx, double by, double bz, double w, int rgb, float a0, float a1) {
      double dx = bx - ax;
      double dy = by - ay;
      double dz = bz - az;
      double vx = (ax + bx) / (double)2.0F;
      double vy = (ay + by) / (double)2.0F;
      double vz = (az + bz) / (double)2.0F;
      double sx = dy * vz - dz * vy;
      double sy = dz * vx - dx * vz;
      double sz = dx * vy - dy * vx;
      double l = Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(l < 1.0E-6)) {
         double k = w / (double)2.0F / l;
         sx *= k;
         sy *= k;
         sz *= k;
         quad(p(ax - sx, ay - sy, az - sz), p(ax + sx, ay + sy, az + sz), p(bx + sx, by + sy, bz + sz), p(bx - sx, by - sy, bz - sz), rgb, a0, rgb, a0, rgb, a1, rgb, a1);
      }
   }

   private static double[][][] domeGrid(int step) {
      if (domeGridCache != null && domeGridStep == step) {
         return domeGridCache;
      } else {
         int cols = 360 / step;
         double[][][] g = new double[cols + 1][DOME_EL.length][3];

         for(int j = 0; j <= cols; ++j) {
            double a = Math.toRadians((double)(j * step));

            for(int i = 0; i < DOME_EL.length; ++i) {
               double e = Math.toRadians(DOME_EL[i]);
               g[j][i][0] = -Math.sin(a) * Math.cos(e);
               g[j][i][1] = Math.sin(e);
               g[j][i][2] = Math.cos(a) * Math.cos(e);
            }
         }

         domeGridCache = g;
         domeGridStep = step;
         return g;
      }
   }

   private static void drawDome(SkyPreset p, float s, float cover, class_310 mc) {
      double d = skyD * (double)1.25F;
      int step = Q_DOME[q()];
      double[][][] grid = domeGrid(step);
      float[] a = DOME_A;
      int[] col = DOME_C;

      for(int i = 0; i < DOME_EL.length; ++i) {
         a[i] = DOME_AL[i] * s + (DAY_AL[i] - DOME_AL[i] * s) * cover;
         col[i] = Gfx.lerpColor(p.horizon, p.top, (float)Math.max((double)0.0F, DOME_EL[i] / (double)45.0F));
      }

      int n = grid.length - 1;

      for(int j = 0; j < n; ++j) {
         double[] mid = grid[j][3];
         if (!(mid[0] * fx + mid[2] * fz < -0.55) || !(fy > -0.6) || !(fy < 0.6)) {
            for(int i = 0; i < DOME_EL.length - 1; ++i) {
               double[] g00 = grid[j][i];
               double[] g10 = grid[j + 1][i];
               double[] g11 = grid[j + 1][i + 1];
               double[] g01 = grid[j][i + 1];
               quad(p(g00[0] * d, g00[1] * d, g00[2] * d), p(g10[0] * d, g10[1] * d, g10[2] * d), p(g11[0] * d, g11[1] * d, g11[2] * d), p(g01[0] * d, g01[1] * d, g01[2] * d), col[i], a[i], col[i], a[i], col[i + 1], a[i + 1], col[i + 1], a[i + 1]);
            }
         }
      }

   }

   private static void initStars() {
      Random r = new Random(1337L);
      stars = new float[1300][8];

      for(float[] s : stars) {
         s[0] = r.nextFloat() * 360.0F;
         s[1] = (float)Math.toDegrees(Math.asin(0.04 + (double)r.nextFloat() * 0.96));
         s[2] = r.nextFloat() < 0.1F ? 1.8F : 1.0F;
         s[3] = 0.35F + r.nextFloat() * 0.65F;
         s[4] = r.nextFloat() * 6.28F;
         double a = Math.toRadians((double)s[0]);
         double e = Math.toRadians((double)s[1]);
         s[5] = (float)(-Math.sin(a) * Math.cos(e));
         s[6] = (float)Math.sin(e);
         s[7] = (float)(Math.cos(a) * Math.cos(e));
      }

   }

   private static void drawStars(SkyPreset p, float vis, double t) {
      if (stars == null) {
         initStars();
      }

      int count = (int)Math.min((float)stars.length, 520.0F * p.stars * Q_STARS[q()]);
      double d = skyD * 0.98;
      double px = d * 0.0016;

      for(int i = 0; i < count; ++i) {
         float[] s = stars[i];
         if (!((double)s[5] * fx + (double)s[6] * fy + (double)s[7] * fz < 0.05)) {
            float tw = (float)((double)0.75F + (double)0.25F * Math.sin(t * (0.8 + (double)s[4] * 0.2) + (double)s[4]));
            float a = s[3] * tw * vis * Math.min(1.0F, s[1] / 10.0F);
            float live = NeonLyrics.cfg().skyLively;
            float tw2 = live * (float)Math.pow((double)0.5F + (double)0.5F * Math.sin(t * (1.3 + (double)s[4] * 0.4) + (double)(s[4] * 3.0F)), (double)3.0F) + (1.0F - live) * 0.5F;
            billboard((double)s[5] * d, (double)s[6] * d, (double)s[7] * d, px * 1.7 * (double)s[2], 16052479, a * (0.25F + 0.75F * tw2));
         }
      }

   }

   private static float flashLevel(double t) {
      if (t >= flashNext) {
         flashT0 = t;
         flashNext = t + (double)0.5F + RND.nextDouble() * (double)2.0F;
         bolt = makeBolt();
      }

      double age = t - flashT0;
      if (age < 0.05) {
         return 1.0F;
      } else if (age < 0.12) {
         return 0.25F;
      } else if (age < 0.18) {
         return 0.9F;
      } else {
         return age < 0.6 ? (float)(0.8 * Math.exp(-(age - 0.18) * (double)9.0F)) : 0.0F;
      }
   }

   private static double[][] makeBolt() {
      int n = 10;
      double[][] b = new double[n][2];
      double az = RND.nextDouble() * (double)360.0F;

      for(int i = 0; i < n; ++i) {
         double f = (double)i / (double)(n - 1);
         b[i][0] = az + (RND.nextDouble() - (double)0.5F) * (double)9.0F;
         b[i][1] = (double)58.0F - f * (double)48.0F + (RND.nextDouble() - (double)0.5F) * (double)4.0F;
         az += (RND.nextDouble() - (double)0.5F) * (double)6.0F;
      }

      return b;
   }

   private static void drawStorm(float vis, double t) {
      float fl = flashLevel(t);
      double d = skyD * 0.97;
      if (fl > 0.02F && bolt.length > 1) {
         double[] z = at((double)0.0F, (double)70.0F, d);
         billboard(z[0], z[1], z[2], d * 1.2, 13161727, 0.35F * fl * vis);

         for(int i = 0; i + 1 < bolt.length; ++i) {
            double[] p0 = at(bolt[i][0], bolt[i][1], d);
            double[] p1 = at(bolt[i + 1][0], bolt[i + 1][1], d);
            streak(p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], d * 0.006, 12110079, fl * vis, fl * vis);
            streak(p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], d * 0.0025, 16777215, fl * vis, fl * vis);
         }
      }

   }

   public static int aurora1(SkyPreset p) {
      int pal = NeonLyrics.cfg().skyPalette;
      if (pal >= 0 && pal < PALETTES.length) {
         return PALETTES[pal][0];
      } else {
         return p.aurora1 != 0 ? p.aurora1 : p.lyricColor;
      }
   }

   public static int aurora2(SkyPreset p) {
      int pal = NeonLyrics.cfg().skyPalette;
      if (pal >= 0 && pal < PALETTES.length) {
         return PALETTES[pal][1];
      } else {
         return p.aurora2 != 0 ? p.aurora2 : 16777215;
      }
   }

   private static void drawConstellations(float vis) {
      double d = skyD * 0.975;
      double px = d * 0.0016;

      for(double[][] cst : CONST) {
         for(int i = 0; i < cst.length; ++i) {
            double[] a = at(cst[i][0], cst[i][1], d);
            double ax = a[0];
            double ay = a[1];
            double az = a[2];
            billboard(ax, ay, az, px * 2.6, 16777215, 0.9F * vis);
            if (i + 1 < cst.length) {
               double[] b = at(cst[i + 1][0], cst[i + 1][1], d);
               streak(ax, ay, az, b[0], b[1], b[2], px * 0.7, 14208255, 0.22F * vis, 0.22F * vis);
            }
         }
      }

   }

   private static void drawSongIntro(class_310 mc, Config c, class_4597 buffers, int color) {
      NowPlaying np = SpotifyClient.now();
      if (np.hasTrack()) {
         String id = String.valueOf(np.trackId);
         long now = System.currentTimeMillis();
         if (!id.equals(introTrack)) {
            introTrack = id;
            introStart = now;
            introAz = (double)camYaw;
            introEl = (double)Math.max(8.0F, Math.min(50.0F, -camPitch + 10.0F));
         }

         long age = now - introStart;
         if (age <= 3800L) {
            float a = Math.min(1.0F, (float)age / 500.0F) * (age > 3000L ? 1.0F - (float)(age - 3000L) / 800.0F : 1.0F) * c.lyricsOpacity;
            if (!(a <= 0.03F)) {
               double d = dist * 0.88;
               double dpp = degPerPx(mc, c);
               float k = (float)(Math.toRadians(dpp) * d);
               class_327 font = mc.field_1772;
               String title = np.title.length() > 32 ? np.title.substring(0, 31) + "…" : np.title;
               drawFlat(font, buffers, title, introAz, introEl + (double)2.0F + (double)((1.0F - Math.min(1.0F, (float)age / 700.0F)) * 2.0F), d, k * 1.6F, color, a);
               if (!np.artist.isBlank()) {
                  drawFlat(font, buffers, np.artist, introAz, introEl - (double)4.0F, d, k * 0.9F, 16777215, a * 0.75F);
               }

            }
         }
      }
   }

   private static void drawFlat(class_327 font, class_4597 buffers, String text, double azDeg, double elDeg, double d, float k, int col, float a) {
      double az = Math.toRadians(azDeg);
      double el = Math.toRadians(elDeg);
      double dx = -Math.sin(az) * Math.cos(el);
      double dy = Math.sin(el);
      double dz = Math.cos(az) * Math.cos(el);
      double r0x = -Math.cos(az);
      double r0z = -Math.sin(az);
      double ux0 = -r0z * dy;
      double uy0 = r0z * dx - r0x * dz;
      double uz0 = r0x * dy;
      Matrix4f m = (new Matrix4f(base)).mul(new Matrix4f((float)r0x * k, 0.0F, (float)r0z * k, 0.0F, (float)(-ux0) * k, (float)(-uy0) * k, (float)(-uz0) * k, 0.0F, (float)(-dx) * k, (float)(-dy) * k, (float)(-dz) * k, 0.0F, (float)(dx * d), (float)(dy * d), (float)(dz * d), 1.0F));
      int w = Gfx.w(text, Gfx.LYRICS);
      m.translate((float)(-w) / 2.0F, -4.5F, 0.0F);
      word(font, buffers, m, text, 0.0F, 1.0F, 0.0F, Gfx.lerpColor(col, 656916, 0.7F), a * 0.6F, false);
      word(font, buffers, m, text, 0.0F, 0.0F, 0.1F, col, a, false);
   }

   private static void drawShooting(float vis, float dt) {
      long now = System.currentTimeMillis();
      if (now > nextShooting) {
         nextShooting = now + 1200L + (long)RND.nextInt(3500);
         shooting.add(new float[]{camYaw + (RND.nextFloat() - 0.5F) * 80.0F, 30.0F + RND.nextFloat() * 30.0F, (float)(now - T0), RND.nextBoolean() ? 1.0F : -1.0F});
      }

      shooting.removeIf((sx) -> now - (T0 + (long)sx[2]) > 900L || now < T0 + (long)sx[2] - 1000L);
      double d = skyD * 0.97;

      for(float[] s : shooting) {
         float life = Anim.clamp((float)(now - (T0 + (long)s[2])) / 900.0F);
         double az = (double)(s[0] + s[3] * life * 30.0F);
         double el = (double)(s[1] - life * 12.0F);
         double az2 = az - (double)(s[3] * 6.0F);
         double el2 = el + 2.4;
         double[] h = at(az, el, d);
         double hx = h[0];
         double hy = h[1];
         double hz = h[2];
         double[] tl = at(az2, el2, d);
         float a = vis * (1.0F - life);
         streak(tl[0], tl[1], tl[2], hx, hy, hz, d * 0.004, 16777215, 0.0F, a);
      }

   }

   private static void drawWeather(class_4588 vc, SkyPreset.Weather w, float amount, float out, float dt, double t, class_243 eye) {
      short var10000;
      switch (w) {
         case BLIZZARD:
            var10000 = 240;
            break;
         case SNOW:
            var10000 = 200;
            break;
         case RAIN:
         case THUNDER:
            var10000 = 220;
            break;
         case PETALS:
            var10000 = 150;
            break;
         case EMBERS:
            var10000 = 80;
            break;
         case FIREFLIES:
            var10000 = 45;
            break;
         default:
            var10000 = 0;
      }

      int n = var10000;
      n = (int)((float)n * amount * Q_WEATHER[q()]);
      double box = (double)14.0F;
      double hb = (double)9.0F;
      if (partType != w || parts.length != n) {
         partType = w;
         parts = new double[n][11];

         for(double[] q : parts) {
            q[0] = eye.field_1352 + (RND.nextDouble() * (double)2.0F - (double)1.0F) * box;
            q[1] = eye.field_1351 + (RND.nextDouble() * (double)2.0F - (double)1.0F) * hb;
            q[2] = eye.field_1350 + (RND.nextDouble() * (double)2.0F - (double)1.0F) * box;
            q[3] = RND.nextDouble() * 6.28;
            q[4] = 0.6 + RND.nextDouble() * 0.8;
            double ax = RND.nextGaussian();
            double ay = RND.nextGaussian() * 0.6;
            double az = RND.nextGaussian();
            double l = Math.sqrt(ax * ax + ay * ay + az * az) + 1.0E-9;
            q[5] = ax / l;
            q[6] = ay / l;
            q[7] = az / l;
            q[8] = (double)(RND.nextBoolean() ? 1 : -1) * (1.2 + RND.nextDouble() * 2.6);
            q[9] = (double)0.75F + RND.nextDouble() * 0.6;
            q[10] = RND.nextDouble();
         }
      }

      for(double[] q : parts) {
         double ph = q[3];
         double sp = q[4];
         double vz;
         double vx;
         double vy;
         switch (w) {
            case BLIZZARD:
               vx = (double)-8.5F * sp;
               vy = (double)-4.0F * sp;
               vz = 2.8 * sp;
               break;
            case SNOW:
               vx = 0.4 + (double)0.5F * Math.sin(t * 0.8 + ph);
               vy = -1.3 * sp;
               vz = 0.3 * Math.cos(t * 0.7 + ph);
               break;
            case RAIN:
            case THUNDER:
               vx = 0.6;
               vy = (double)-17.0F * sp;
               vz = 0.2;
               break;
            case PETALS:
               vx = 0.7 + 0.8 * Math.sin(t * 0.9 + ph);
               vy = -0.55 * sp - (double)0.25F * Math.sin(t * 2.1 + ph * (double)2.0F);
               vz = 0.45 * Math.cos(t * 0.7 + ph);
               break;
            case EMBERS:
               vx = 0.3 * Math.sin(t * 1.3 + ph);
               vy = 0.9 * sp;
               vz = 0.3 * Math.cos(t + ph);
               break;
            default:
               vx = 0.4 * Math.sin(t * (double)0.5F + ph);
               vy = (double)0.25F * Math.sin(t * 0.7 + ph * (double)2.0F);
               vz = 0.4 * Math.cos(t * 0.45 + ph);
         }

         q[0] += vx * (double)dt;
         q[1] += vy * (double)dt;
         q[2] += vz * (double)dt;
         double dx = wrap(q[0] - eye.field_1352, box);
         double dy = wrap(q[1] - eye.field_1351, hb);
         double dz = wrap(q[2] - eye.field_1350, box);
         q[0] = eye.field_1352 + dx;
         q[1] = eye.field_1351 + dy;
         q[2] = eye.field_1350 + dz;
         if (!(dx * fx + dy * fy + dz * fz < 0.3)) {
            double dd = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float near = (float)Math.min((double)1.0F, (double)5.0F / Math.max((double)0.5F, dd));
            float far = (float)((double)1.0F - Math.max((double)0.0F, Math.min((double)1.0F, (dd - (double)9.0F) / (double)6.0F)));
            switch (w) {
               case BLIZZARD:
                  spriteStreak(vc, dx - vx * 0.06, dy - vy * 0.06, dz - vz * 0.06, dx, dy, dz, 0.07, 16052991, out * far * (0.45F + 0.4F * near));
                  break;
               case SNOW:
                  sprite(vc, dx, dy, dz, 0.11 * q[9], 1, 16777215, out * far * (0.55F + 0.4F * near));
                  break;
               case RAIN:
               case THUNDER:
                  spriteStreak(vc, dx - vx * 0.035, dy - vy * 0.035, dz - vz * 0.035, dx, dy, dz, 0.05, 12767468, out * far * (0.3F + 0.35F * near));
                  break;
               case PETALS:
                  double ang = q[3] + t * q[8];
                  int col = Gfx.lerpColor(16777215, 16765670, (float)q[10]);
                  petal(vc, dx, dy, dz, 0.16 * q[9], q[5], q[6], q[7], ang, col, out * far * 0.95F);
                  break;
               case EMBERS:
                  float fl = (float)((double)0.5F + (double)0.5F * Math.sin(t * (double)9.0F + ph * (double)3.0F));
                  sprite(vc, dx, dy, dz, 0.22 * q[9], 2, Gfx.lerpColor(16726815, 16760906, fl), out * far * (0.5F + 0.5F * fl));
                  break;
               default:
                  float pulse = (float)Math.pow((double)0.5F + (double)0.5F * Math.sin(t * 2.2 + ph * (double)4.0F), (double)2.0F);
                  sprite(vc, dx, dy, dz, 0.6, 2, 14090090, out * far * (0.15F + 0.85F * pulse));
            }
         }
      }

   }

   private static void tv(class_4588 vc, double x, double y, double z, float u, float v, int argb) {
      vc.method_22918(base, (float)x, (float)y, (float)z).method_39415(argb).method_22913(u, v).method_22922(class_4608.field_21444).method_60803(15728880).method_22914(0.0F, 1.0F, 0.0F);
   }

   private static void tquad(class_4588 vc, double[] p0, double[] p1, double[] p2, double[] p3, float u0, float v0, float u1, float v1, int col) {
      double ax = p1[0] - p0[0];
      double ay = p1[1] - p0[1];
      double az = p1[2] - p0[2];
      double bx = p2[0] - p0[0];
      double by = p2[1] - p0[1];
      double bz = p2[2] - p0[2];
      double nx = ay * bz - az * by;
      double ny = az * bx - ax * bz;
      double nz = ax * by - ay * bx;
      if (nx * p0[0] + ny * p0[1] + nz * p0[2] < (double)0.0F) {
         tv(vc, p0[0], p0[1], p0[2], u0, v1, col);
         tv(vc, p1[0], p1[1], p1[2], u1, v1, col);
         tv(vc, p2[0], p2[1], p2[2], u1, v0, col);
         tv(vc, p3[0], p3[1], p3[2], u0, v0, col);
      } else {
         tv(vc, p3[0], p3[1], p3[2], u0, v0, col);
         tv(vc, p2[0], p2[1], p2[2], u1, v0, col);
         tv(vc, p1[0], p1[1], p1[2], u1, v1, col);
         tv(vc, p0[0], p0[1], p0[2], u0, v1, col);
      }

   }

   private static void sprite(class_4588 vc, double cx, double cy, double cz, double size, int k, int rgb, float a) {
      if (!(a <= 0.02F)) {
         double s = size / (double)2.0F;
         int col = Gfx.argbRaw(rgb, a);
         float u0 = (float)k * 0.25F;
         float u1 = u0 + 0.25F;
         tquad(vc, p(cx - rx * s - ux * s, cy - ry * s - uy * s, cz - rz * s - uz * s), p(cx + rx * s - ux * s, cy + ry * s - uy * s, cz + rz * s - uz * s), p(cx + rx * s + ux * s, cy + ry * s + uy * s, cz + rz * s + uz * s), p(cx - rx * s + ux * s, cy - ry * s + uy * s, cz - rz * s + uz * s), u0, 0.0F, u1, 1.0F, col);
      }
   }

   private static void spriteStreak(class_4588 vc, double ax, double ay, double az, double bx, double by, double bz, double w, int rgb, float a) {
      if (!(a <= 0.02F)) {
         double dx = bx - ax;
         double dy = by - ay;
         double dz = bz - az;
         double vx = (ax + bx) / (double)2.0F;
         double vy = (ay + by) / (double)2.0F;
         double vz = (az + bz) / (double)2.0F;
         double sx = dy * vz - dz * vy;
         double sy = dz * vx - dx * vz;
         double sz = dx * vy - dy * vx;
         double l = Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (!(l < 1.0E-6)) {
            double k = w / (double)2.0F / l;
            sx *= k;
            sy *= k;
            sz *= k;
            int col = Gfx.argbRaw(rgb, a);
            tquad(vc, p(bx - sx, by - sy, bz - sz), p(bx + sx, by + sy, bz + sz), p(ax + sx, ay + sy, az + sz), p(ax - sx, ay - sy, az - sz), 0.75F, 0.0F, 1.0F, 1.0F, col);
         }
      }
   }

   private static void petal(class_4588 vc, double cx, double cy, double cz, double size, double kx, double ky, double kz, double ang, int rgb, float a) {
      if (!(a <= 0.02F)) {
         double c = Math.cos(ang);
         double s = Math.sin(ang);
         double oc = (double)1.0F - c;
         double e1x = c + kx * kx * oc;
         double e1y = ky * kx * oc + kz * s;
         double e1z = kz * kx * oc - ky * s;
         double e2x = kx * kz * oc + ky * s;
         double e2y = ky * kz * oc - kx * s;
         double e2z = c + kz * kz * oc;
         double h = size / (double)2.0F;
         int col = Gfx.argbRaw(rgb, a);
         tquad(vc, p(cx - e1x * h - e2x * h, cy - e1y * h - e2y * h, cz - e1z * h - e2z * h), p(cx + e1x * h - e2x * h, cy + e1y * h - e2y * h, cz + e1z * h - e2z * h), p(cx + e1x * h + e2x * h, cy + e1y * h + e2y * h, cz + e1z * h + e2z * h), p(cx - e1x * h + e2x * h, cy - e1y * h + e2y * h, cz - e1z * h + e2z * h), 0.0F, 0.0F, 0.25F, 1.0F, col);
      }
   }

   private static void texDome(class_4588 vc, float alpha, float uOff, float wave, double t) {
      texDome(vc, alpha, 1.0F, texDist, uOff, wave, t);
   }

   private static void texDome(class_4588 vc, float bright, float opacity, double d, float uOff, float wave, double t) {
      if (!(bright <= 0.01F) && !(opacity <= 0.01F)) {
         int gray = Math.round(Math.min(1.0F, bright) * 255.0F);
         int col = Math.round(Math.min(1.0F, opacity) * 255.0F) << 24 | gray << 16 | gray << 8 | gray;
         int step = q() == 0 ? 12 : 8;

         for(int az = 0; az < 360; az += step) {
            double am = Math.toRadians((double)az + (double)step / (double)2.0F);
            if (!(-Math.sin(am) * fx + Math.cos(am) * fz < -0.55) || !(fy > -0.6) || !(fy < 0.6)) {
               for(int i = 0; i < TEX_EL.length - 1; ++i) {
                  texQuad(vc, (double)az, (double)(az + step), TEX_EL[i], TEX_EL[i + 1], d, uOff, wave, t, col);
               }
            }
         }

      }
   }

   private static void texQuad(class_4588 vc, double az0, double az1, double el0, double el1, double d, float uOff, float wave, double t, int col) {
      double u0 = az0 / (double)360.0F + (double)uOff;
      u0 -= Math.floor(u0);
      double u1 = u0 + (az1 - az0) / (double)360.0F;
      if (u1 > 1.0000001) {
         double split = az0 + ((double)1.0F - u0) * (double)360.0F;
         texPart(vc, az0, split, u0, (double)1.0F, el0, el1, d, wave, t, col);
         texPart(vc, split, az1, (double)0.0F, u1 - (double)1.0F, el0, el1, d, wave, t, col);
      } else {
         texPart(vc, az0, az1, u0, u1, el0, el1, d, wave, t, col);
      }

   }

   private static void texPart(class_4588 vc, double az0, double az1, double u0, double u1, double el0, double el1, double d, float wave, double t, int col) {
      float v0 = (float)(((double)90.0F - el1) / (double)98.0F);
      float v1 = (float)(((double)90.0F - el0) / (double)98.0F);
      double w00 = waveAt(az0, el0, t) * (double)wave;
      double w10 = waveAt(az1, el0, t) * (double)wave;
      double w11 = waveAt(az1, el1, t) * (double)wave;
      double w01 = waveAt(az0, el1, t) * (double)wave;
      double[] a0 = at(az0, el0 + w00, d);
      double ax = a0[0];
      double ay = a0[1];
      double az = a0[2];
      double[] b0 = at(az1, el0 + w10, d);
      double bx = b0[0];
      double by = b0[1];
      double bz = b0[2];
      double[] c1 = at(az1, el1 + w11, d);
      double cx = c1[0];
      double cy = c1[1];
      double cz = c1[2];
      double[] d1 = at(az0, el1 + w01, d);
      tquad(vc, p(ax, ay, az), p(bx, by, bz), p(cx, cy, cz), d1, (float)u0, v0, (float)u1, v1, col);
   }

   private static double waveAt(double azDeg, double el, double t) {
      double a = Math.toRadians(azDeg);
      double k = Math.max((double)0.0F, Math.min((double)1.0F, (el - (double)2.0F) / (double)10.0F)) * Math.max((double)0.0F, Math.min((double)1.0F, ((double)80.0F - el) / (double)20.0F));
      return (Math.sin(a * (double)5.0F + t * 0.55) * 0.6 + Math.sin(a * (double)11.0F - t * 0.8) * 0.4) * k;
   }

   private static double wrap(double v, double half) {
      double size = half * (double)2.0F;
      v = (v + half) % size;
      if (v < (double)0.0F) {
         v += size;
      }

      return v - half;
   }

   private static int mIdx(int ai, int ei) {
      return ei * meshNA + Math.floorMod(ai, meshNA);
   }

   private static int samplePano(int[] pix, double az, double el) {
      int w = 2048;
      int h = 512;
      double u = az / (double)360.0F * (double)w - (double)0.5F;
      double v = ((double)90.0F - el) / (double)98.0F * (double)h - (double)0.5F;
      u -= Math.floor(u / (double)w) * (double)w;
      if (v < (double)0.0F) {
         v = (double)0.0F;
      }

      if (v > (double)(h - 1)) {
         v = (double)(h - 1);
      }

      int x0 = (int)u;
      int y0 = (int)v;
      int x1 = (x0 + 1) % w;
      int y1 = Math.min(h - 1, y0 + 1);
      float tx = (float)(u - (double)x0);
      float ty = (float)(v - (double)y0);
      int a = pix[y0 * w + x0];
      int b = pix[y0 * w + x1];
      int c = pix[y1 * w + x0];
      int d = pix[y1 * w + x1];
      int r = Math.round(bil(a >> 16 & 255, b >> 16 & 255, c >> 16 & 255, d >> 16 & 255, tx, ty));
      int g = Math.round(bil(a >> 8 & 255, b >> 8 & 255, c >> 8 & 255, d >> 8 & 255, tx, ty));
      int bl = Math.round(bil(a & 255, b & 255, c & 255, d & 255, tx, ty));
      return r << 16 | g << 8 | bl;
   }

   private static float bil(int a, int b, int c, int d, float tx, float ty) {
      float top = (float)a + (float)(b - a) * tx;
      float bot = (float)c + (float)(d - c) * tx;
      return top + (bot - top) * ty;
   }

   private static float lum(int c) {
      return ((float)(c >> 16 & 255) * 0.3F + (float)(c >> 8 & 255) * 0.55F + (float)(c & 255) * 0.15F) / 255.0F;
   }

   private static void buildMesh(double step) {
      int[] base = SkyTextures.base();
      meshStep = step;
      meshVer = SkyTextures.version();
      meshNA = (int)Math.round((double)360.0F / step);
      meshNE = (int)Math.ceil((double)94.0F / step);
      int n = meshNA * (meshNE + 1);
      mX = new float[n];
      mY = new float[n];
      mZ = new float[n];
      mAz = new float[n];
      mEl = new float[n];
      mBase = new int[n];
      mFrame = new int[n];
      mStamp = new int[n];

      for(int ei = 0; ei <= meshNE; ++ei) {
         float el = -4.0F + (float)ei * 94.0F / (float)meshNE;
         double e = Math.toRadians((double)el);
         double ce = Math.cos(e);

         for(int ai = 0; ai < meshNA; ++ai) {
            float az = (float)ai * 360.0F / (float)meshNA;
            double a = Math.toRadians((double)az);
            int i = ei * meshNA + ai;
            mX[i] = (float)(-Math.sin(a) * ce);
            mY[i] = (float)Math.sin(e);
            mZ[i] = (float)(Math.cos(a) * ce);
            mAz[i] = az;
            mEl[i] = el;
            mBase[i] = samplePano(base, (double)az, (double)el);
         }
      }

      mDetail = new byte[meshNA * meshNE];

      for(int ei = 0; ei < meshNE; ++ei) {
         for(int ai = 0; ai < meshNA; ++ai) {
            int i00 = mIdx(ai, ei);
            float lo = 9.0F;
            float hi = -9.0F;
            float az0 = mAz[i00];
            float el0 = mEl[i00];

            for(int sy = 0; sy <= 1; ++sy) {
               for(int sx = 0; sx <= 1; ++sx) {
                  float l = lum(samplePano(base, (double)az0 + ((double)sx + (double)0.5F) * step / (double)2.0F, (double)el0 + ((double)sy + (double)0.5F) * step / (double)2.0F));
                  lo = Math.min(lo, l);
                  hi = Math.max(hi, l);
               }
            }

            mDetail[ei * meshNA + ai] = (byte)(hi - lo > 0.1F ? 1 : 0);
         }
      }

   }

   private static float horizonA(float el) {
      float t = Anim.clamp((el + 3.0F) / 6.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static int meshColor(int baseRgb, double az, double el, float night, int[] fxp, float fxA, double drift) {
      int r = baseRgb >> 16 & 255;
      int g = baseRgb >> 8 & 255;
      int b = baseRgb & 255;
      if (night < 0.999F) {
         r = Math.round((float)r * night);
         g = Math.round((float)g * night);
         b = Math.round((float)b * night);
      }

      if (fxp != null && fxA > 0.01F) {
         int f = samplePano(fxp, az - drift, el);
         r = Math.min(255, r + Math.round((float)(f >> 16 & 255) * fxA));
         g = Math.min(255, g + Math.round((float)(f >> 8 & 255) * fxA));
         b = Math.min(255, b + Math.round((float)(f & 255) * fxA));
      }

      return r << 16 | g << 8 | b;
   }

   private static int vertColor(int i, float night, int[] fxp, float fxA, double drift) {
      if (mStamp[i] == frameNo) {
         return mFrame[i];
      } else {
         int c = meshColor(mBase[i], (double)mAz[i], (double)mEl[i], night, fxp, fxA, drift);
         mFrame[i] = c;
         mStamp[i] = frameNo;
         return c;
      }
   }

   private static void cquad(double[] p0, double[] p1, double[] p2, double[] p3, int c0, float a0, int c1, float a1, int c2, float a2, int c3, float a3) {
      double ax = p1[0] - p0[0];
      double ay = p1[1] - p0[1];
      double az = p1[2] - p0[2];
      double bx = p2[0] - p0[0];
      double by = p2[1] - p0[1];
      double bz = p2[2] - p0[2];
      double nx = ay * bz - az * by;
      double ny = az * bx - ax * bz;
      double nz = ax * by - ay * bx;
      if (nx * p0[0] + ny * p0[1] + nz * p0[2] < (double)0.0F) {
         v(p0[0], p0[1], p0[2], c0, a0);
         v(p1[0], p1[1], p1[2], c1, a1);
         v(p2[0], p2[1], p2[2], c2, a2);
         v(p3[0], p3[1], p3[2], c3, a3);
      } else {
         v(p3[0], p3[1], p3[2], c3, a3);
         v(p2[0], p2[1], p2[2], c2, a2);
         v(p1[0], p1[1], p1[2], c1, a1);
         v(p0[0], p0[1], p0[2], c0, a0);
      }

   }

   private static void drawSkyMesh(float alpha, float night, float fxA, double drift, double d, class_310 mc) {
      if (!(alpha <= 0.01F)) {
         double step = q() != 0 && AutoPerf.allow(3) ? (q() == 1 ? (double)1.25F : (double)1.0F) : (double)2.0F;
         if (meshVer != SkyTextures.version() || step != meshStep || mX == null) {
            buildMesh(step);
         }

         int[] fxp = fxA > 0.01F ? SkyTextures.fx() : null;
         int[] basePix = SkyTextures.base();
         ++frameNo;
         double fov = (double)70.0F;

         try {
            fov = (double)(Integer)mc.field_1690.method_41808().method_41753();
         } catch (Throwable var82) {
         }

         double aspect = (double)mc.method_22683().method_4489() / (double)Math.max(1, mc.method_22683().method_4506());
         double halfDiag = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov / (double)2.0F)) * Math.sqrt((double)1.0F + aspect * aspect)));
         double lim = Math.toRadians(Math.min((double)95.0F, halfDiag + (double)4.0F + step));
         double cosLim = Math.cos(lim);
         boolean fine = q() > 0 && AutoPerf.allow(2);
         float fd = (float)d;
         int budget = q() >= 2 ? 1800 : 900;

         for(int ei = 0; ei < meshNE; ++ei) {
            for(int ai = 0; ai < meshNA; ++ai) {
               int i00 = mIdx(ai, ei);
               int i10 = mIdx(ai + 1, ei);
               int i11 = mIdx(ai + 1, ei + 1);
               int i01 = mIdx(ai, ei + 1);
               double cx = (double)(mX[i00] + mX[i10] + mX[i11] + mX[i01]);
               double cy = (double)(mY[i00] + mY[i10] + mY[i11] + mY[i01]);
               double cz = (double)(mZ[i00] + mZ[i10] + mZ[i11] + mZ[i01]);
               double cl = Math.sqrt(cx * cx + cy * cy + cz * cz);
               if (!(cl < 1.0E-6) && !((cx * fx + cy * fy + cz * fz) / cl < cosLim)) {
                  float a0 = alpha * horizonA(mEl[i00]);
                  float a1 = alpha * horizonA(mEl[i01]);
                  if (!(a0 <= 0.003F) || !(a1 <= 0.003F)) {
                     if (fine && budget > 0 && mDetail[ei * meshNA + Math.floorMod(ai, meshNA)] != 0) {
                        --budget;
                        float az0 = mAz[i00];
                        float el0 = mEl[i00];
                        float st = (float)(meshStep / (double)2.0F);

                        for(int sy = 0; sy < 2; ++sy) {
                           for(int sx = 0; sx < 2; ++sx) {
                              double azA = (double)(az0 + (float)sx * st);
                              double azB = azA + (double)st;
                              double elA = (double)(el0 + (float)sy * st);
                              double elB = elA + (double)st;
                              int q00 = meshColor(samplePano(basePix, azA, elA), azA, elA, night, fxp, fxA, drift);
                              int q10 = meshColor(samplePano(basePix, azB, elA), azB, elA, night, fxp, fxA, drift);
                              int q11 = meshColor(samplePano(basePix, azB, elB), azB, elB, night, fxp, fxA, drift);
                              int q01 = meshColor(samplePano(basePix, azA, elB), azA, elB, night, fxp, fxA, drift);
                              float hA = alpha * horizonA((float)elA);
                              float hB = alpha * horizonA((float)elB);
                              double[] p0 = at(azA, elA, (double)fd);
                              double x0 = p0[0];
                              double y0 = p0[1];
                              double z0 = p0[2];
                              double[] p1 = at(azB, elA, (double)fd);
                              double x1 = p1[0];
                              double y1 = p1[1];
                              double z1 = p1[2];
                              double[] p2 = at(azB, elB, (double)fd);
                              double x2 = p2[0];
                              double y2 = p2[1];
                              double z2 = p2[2];
                              double[] p3 = at(azA, elB, (double)fd);
                              cquad(p(x0, y0, z0), p(x1, y1, z1), p(x2, y2, z2), p3, q00, hA, q10, hA, q11, hB, q01, hB);
                           }
                        }
                     } else {
                        int c00 = vertColor(i00, night, fxp, fxA, drift);
                        int c10 = vertColor(i10, night, fxp, fxA, drift);
                        int c11 = vertColor(i11, night, fxp, fxA, drift);
                        int c01 = vertColor(i01, night, fxp, fxA, drift);
                        cquad(p((double)mX[i00] * d, (double)mY[i00] * d, (double)mZ[i00] * d), p((double)mX[i10] * d, (double)mY[i10] * d, (double)mZ[i10] * d), p((double)mX[i11] * d, (double)mY[i11] * d, (double)mZ[i11] * d), p((double)mX[i01] * d, (double)mY[i01] * d, (double)mZ[i01] * d), c00, a0, c10, a0, c11, a1, c01, a1);
                     }
                  }
               }
            }
         }

      }
   }

   private static float liveFade(SkyPreset p) {
      if (p != lastLive) {
         lastLive = p;
         liveSince = System.currentTimeMillis();
      }

      return Anim.outCubic(Anim.since(liveSince, 900L));
   }

   private static void buildLive(double step) {
      liveStep = step;
      liveNA = (int)Math.round((double)360.0F / step);
      liveNE = (int)Math.ceil((double)94.0F / step);
      int n = liveNA * (liveNE + 1);
      lX = new float[n];
      lY = new float[n];
      lZ = new float[n];
      lEl = new float[n];
      lCol = new int[n];
      lStamp = new int[n];

      for(int ei = 0; ei <= liveNE; ++ei) {
         float el = -4.0F + (float)ei * 94.0F / (float)liveNE;
         double e = Math.toRadians((double)el);
         double ce = Math.cos(e);

         for(int ai = 0; ai < liveNA; ++ai) {
            double a = Math.toRadians((double)ai * (double)360.0F / (double)liveNA);
            int i = ei * liveNA + ai;
            lX[i] = (float)(-Math.sin(a) * ce);
            lY[i] = (float)Math.sin(e);
            lZ[i] = (float)(Math.cos(a) * ce);
            lEl[i] = el;
         }
      }

   }

   private static int liveCol(int i, float bright) {
      if (lStamp[i] == frameNo) {
         return lCol[i];
      } else {
         int c = LiveSky.MAIN.color((double)lX[i], (double)lY[i], (double)lZ[i], lEl[i]);
         if (bright < 0.999F || bright > 1.001F) {
            int r = Math.min(255, Math.round((float)(c >> 16 & 255) * bright));
            int g = Math.min(255, Math.round((float)(c >> 8 & 255) * bright));
            int b = Math.min(255, Math.round((float)(c & 255) * bright));
            c = r << 16 | g << 8 | b;
         }

         lCol[i] = c;
         lStamp[i] = frameNo;
         return c;
      }
   }

   private static void drawLiveSky(float alpha, float bright, class_310 mc) {
      if (!(alpha <= 0.01F)) {
         double step = q() != 0 && AutoPerf.allow(3) ? (q() == 1 ? (double)2.0F : (double)1.5F) : (double)3.0F;
         if (lX == null || step != liveStep) {
            buildLive(step);
         }

         ++frameNo;
         double fov = (double)70.0F;

         try {
            fov = (double)(Integer)mc.field_1690.method_41808().method_41753();
         } catch (Throwable var39) {
         }

         double aspect = (double)mc.method_22683().method_4489() / (double)Math.max(1, mc.method_22683().method_4506());
         double halfDiag = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov / (double)2.0F)) * Math.sqrt((double)1.0F + aspect * aspect)));
         double cosLim = Math.cos(Math.toRadians(Math.min((double)95.0F, halfDiag + (double)4.0F + step)));
         double d = skyD;
         int budget = q() >= 2 ? 14000 : (q() == 1 ? 7000 : 3000);
         if (!AutoPerf.allow(5)) {
            budget = 0;
         }

         for(int ei = 0; ei < liveNE; ++ei) {
            float a0 = alpha * horizonA(lEl[ei * liveNA]);
            float a1 = alpha * horizonA(lEl[(ei + 1) * liveNA]);
            if (!(a0 <= 0.003F) || !(a1 <= 0.003F)) {
               for(int ai = 0; ai < liveNA; ++ai) {
                  int i00 = ei * liveNA + ai;
                  int i10 = ei * liveNA + (ai + 1) % liveNA;
                  int i01 = i00 + liveNA;
                  int i11 = i10 + liveNA;
                  double cx = (double)(lX[i00] + lX[i10] + lX[i11] + lX[i01]);
                  double cy = (double)(lY[i00] + lY[i10] + lY[i11] + lY[i01]);
                  double cz = (double)(lZ[i00] + lZ[i10] + lZ[i11] + lZ[i01]);
                  double cl = Math.sqrt(cx * cx + cy * cy + cz * cz);
                  if (!(cl < 1.0E-6) && !((cx * fx + cy * fy + cz * fz) / cl < cosLim)) {
                     int c00 = liveCol(i00, bright);
                     int c10 = liveCol(i10, bright);
                     int c11 = liveCol(i11, bright);
                     int c01 = liveCol(i01, bright);
                     if (budget > 0) {
                        float lo = Math.min(Math.min(lum(c00), lum(c10)), Math.min(lum(c01), lum(c11)));
                        float hi = Math.max(Math.max(lum(c00), lum(c10)), Math.max(lum(c01), lum(c11)));
                        int n = hi - lo > 0.3F ? 3 : (hi - lo > 0.1F ? 2 : 1);
                        if (n > 1) {
                           budget -= (n + 1) * (n + 1) - 4;
                           liveSub(ai, ei, n, c00, c10, c11, c01, alpha, bright, d);
                           continue;
                        }
                     }

                     cquad(p((double)lX[i00] * d, (double)lY[i00] * d, (double)lZ[i00] * d), p((double)lX[i10] * d, (double)lY[i10] * d, (double)lZ[i10] * d), p((double)lX[i11] * d, (double)lY[i11] * d, (double)lZ[i11] * d), p((double)lX[i01] * d, (double)lY[i01] * d, (double)lZ[i01] * d), c00, a0, c10, a0, c11, a1, c01, a1);
                  }
               }
            }
         }

      }
   }

   public static boolean tintFog(Vector4f v) {
      if (fogMix <= 0.01F) {
         return false;
      } else {
         v.x += (fogR - v.x) * fogMix;
         v.y += (fogG - v.y) * fogMix;
         v.z += (fogB - v.z) * fogMix;
         return true;
      }
   }

   private static void updateFog(float mix, float bright) {
      float r = 0.0F;
      float g = 0.0F;
      float b = 0.0F;

      for(int i = -2; i <= 2; ++i) {
         double[] q = dir((double)(camYaw + (float)(i * 35)), (double)1.5F);
         int c = LiveSky.MAIN.color(q[0], q[1], q[2], 1.5F);
         r += (float)(c >> 16 & 255);
         g += (float)(c >> 8 & 255);
         b += (float)(c & 255);
      }

      fogR = Math.min(1.0F, r / 5.0F / 255.0F * bright);
      fogG = Math.min(1.0F, g / 5.0F / 255.0F * bright);
      fogB = Math.min(1.0F, b / 5.0F / 255.0F * bright);
      fogMix = Math.max(0.0F, Math.min(1.0F, mix));
   }

   private static boolean drawLiveShader(SkyPreset p, float alpha, float bright, double t, Config c, class_4597 buffers, class_310 mc) {
      if (buffers instanceof class_4597.class_4598 bs) {
         if (LiveSkyShader.ready()) {
            if (alpha <= 0.01F) {
               return true;
            }

            try {
               bs.method_22994(class_12249.method_76023());
               LiveSkyShader.params(p, aurora1(p), aurora2(p), t, c, base);
               class_4588 vc = buffers.method_73477(LiveSkyShader.type());
               float st = (float)(t * 2.2);
               int br = Math.max(0, Math.min(255, Math.round(bright / 2.0F * 255.0F)));
               int al = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
               double fov = (double)70.0F;

               try {
                  fov = (double)(Integer)mc.field_1690.method_41808().method_41753();
               } catch (Throwable var52) {
               }

               double aspect = (double)mc.method_22683().method_4489() / (double)Math.max(1, mc.method_22683().method_4506());
               double halfDiag = Math.toDegrees(Math.atan(Math.tan(Math.toRadians(fov / (double)2.0F)) * Math.sqrt((double)1.0F + aspect * aspect)));
               double cosLim = Math.cos(Math.toRadians(Math.min((double)100.0F, halfDiag + (double)14.0F)));
               double d = skyD;
               int na = 36;
               int ne = 20;

               for(int ei = 0; ei < ne; ++ei) {
                  double el0 = (double)-30.0F + (double)ei * (double)120.0F / (double)ne;
                  double el1 = (double)-30.0F + (double)(ei + 1) * (double)120.0F / (double)ne;

                  for(int ai = 0; ai < na; ++ai) {
                     double az0 = (double)ai * (double)360.0F / (double)na;
                     double az1 = (double)(ai + 1) * (double)360.0F / (double)na;
                     double[] m = dir((az0 + az1) / (double)2.0F, (el0 + el1) / (double)2.0F);
                     if (!(m[0] * fx + m[1] * fy + m[2] * fz < cosLim)) {
                        double[] q0 = dir(az0, el0);
                        float x0 = (float)(q0[0] * d);
                        float y0 = (float)(q0[1] * d);
                        float z0 = (float)(q0[2] * d);
                        double[] q1 = dir(az1, el0);
                        float x1 = (float)(q1[0] * d);
                        float y1 = (float)(q1[1] * d);
                        float z1 = (float)(q1[2] * d);
                        double[] q2 = dir(az1, el1);
                        float x2 = (float)(q2[0] * d);
                        float y2 = (float)(q2[1] * d);
                        float z2 = (float)(q2[2] * d);
                        double[] q3 = dir(az0, el1);
                        float x3 = (float)(q3[0] * d);
                        float y3 = (float)(q3[1] * d);
                        float z3 = (float)(q3[2] * d);
                        vc.method_22918(base, x0, y0, z0).method_22913(st, 0.0F).method_1336(br, 0, 0, al);
                        vc.method_22918(base, x1, y1, z1).method_22913(st, 0.0F).method_1336(br, 0, 0, al);
                        vc.method_22918(base, x2, y2, z2).method_22913(st, 0.0F).method_1336(br, 0, 0, al);
                        vc.method_22918(base, x3, y3, z3).method_22913(st, 0.0F).method_1336(br, 0, 0, al);
                     }
                  }
               }

               bs.method_22994(LiveSkyShader.type());
               return true;
            } catch (Throwable e) {
               LiveSkyShader.disable(e);
               return false;
            }
         }
      }

      return false;
   }

   private static void liveSub(int ai, int ei, int n, int c00, int c10, int c11, int c01, float alpha, float bright, double d) {
      double az0 = (double)ai * (double)360.0F / (double)liveNA;
      double az1 = (double)(ai + 1) * (double)360.0F / (double)liveNA;
      float el0 = lEl[ei * liveNA];
      float el1 = lEl[(ei + 1) * liveNA];

      for(int j = 0; j <= n; ++j) {
         float el = el0 + (el1 - el0) * (float)j / (float)n;
         double e = Math.toRadians((double)el);
         double ce = Math.cos(e);
         double se = Math.sin(e);

         for(int i = 0; i <= n; ++i) {
            int k = j * (n + 1) + i;
            double a = Math.toRadians(az0 + (az1 - az0) * (double)i / (double)n);
            float x = (float)(-Math.sin(a) * ce);
            float y = (float)se;
            float z = (float)(Math.cos(a) * ce);
            SUB_P[k][0] = x;
            SUB_P[k][1] = y;
            SUB_P[k][2] = z;
            int c;
            if (i == 0 && j == 0) {
               c = c00;
            } else if (i == n && j == 0) {
               c = c10;
            } else if (i == n && j == n) {
               c = c11;
            } else if (i == 0 && j == n) {
               c = c01;
            } else {
               c = LiveSky.MAIN.color((double)x, (double)y, (double)z, el);
               if (bright < 0.999F || bright > 1.001F) {
                  int r = Math.min(255, Math.round((float)(c >> 16 & 255) * bright));
                  int g = Math.min(255, Math.round((float)(c >> 8 & 255) * bright));
                  int b = Math.min(255, Math.round((float)(c & 255) * bright));
                  c = r << 16 | g << 8 | b;
               }
            }

            SUB_COL[k] = c;
         }
      }

      for(int j = 0; j < n; ++j) {
         float aA = alpha * horizonA(el0 + (el1 - el0) * (float)j / (float)n);
         float aB = alpha * horizonA(el0 + (el1 - el0) * (float)(j + 1) / (float)n);

         for(int i = 0; i < n; ++i) {
            int k00 = j * (n + 1) + i;
            int k10 = k00 + 1;
            int k01 = k00 + n + 1;
            int k11 = k01 + 1;
            cquad(p((double)SUB_P[k00][0] * d, (double)SUB_P[k00][1] * d, (double)SUB_P[k00][2] * d), p((double)SUB_P[k10][0] * d, (double)SUB_P[k10][1] * d, (double)SUB_P[k10][2] * d), p((double)SUB_P[k11][0] * d, (double)SUB_P[k11][1] * d, (double)SUB_P[k11][2] * d), p((double)SUB_P[k01][0] * d, (double)SUB_P[k01][1] * d, (double)SUB_P[k01][2] * d), SUB_COL[k00], aA, SUB_COL[k10], aA, SUB_COL[k11], aB, SUB_COL[k01], aB);
         }
      }

   }

   private static void drawBody(SkyPreset p, float vis, double t) {
      LiveSky.Body b = LiveSky.body(p);
      if (b != null && !(vis <= 0.01F)) {
         double d = skyD * 0.995;
         double a = Math.toRadians(b.az());
         double e = Math.toRadians(b.el());
         double cx = -Math.sin(a) * Math.cos(e);
         double cy = Math.sin(e);
         double cz = Math.cos(a) * Math.cos(e);
         if (!(cx * fx + cy * fy + cz * fz < 0.2)) {
            double e1x = Math.cos(a);
            double e1y = (double)0.0F;
            double e1z = Math.sin(a);
            double e2x = cy * e1z - cz * e1y;
            double e2y = cz * e1x - cx * e1z;
            double e2z = cx * e1y - cy * e1x;
            double[] B = new double[]{cx, cy, cz, e1x, e1y, e1z, e2x, e2y, e2z};
            double r = Math.toRadians(b.radius());
            int col = b.color();
            if (b.kind() == 0) {
               bodyRing(B, d, (double)0.0F, r * 0.8, 16777215, vis, Gfx.lerpColor(col, 16777215, 0.6F), vis, 40, (double)0.0F, t);
               bodyRing(B, d, r * 0.8, r, Gfx.lerpColor(col, 16777215, 0.6F), vis, col, vis, 40, (double)0.0F, t);
               bodyRing(B, d, r, r * (double)1.25F, col, vis, col, 0.0F, 40, (double)0.0F, t);
               bodyRing(B, d, r * (double)1.25F, r * 3.2, col, vis * 0.3F, col, 0.0F, 40, (double)0.0F, t);
            } else if (b.kind() == 1) {
               int lit = Gfx.lerpColor(col, 16777215, 0.35F);
               int limb = Gfx.lerpColor(col, 0, 0.18F);
               bodyRing(B, d, (double)0.0F, r * 0.7, lit, vis, col, vis, 40, (double)0.0F, t);
               bodyRing(B, d, r * 0.7, r, col, vis, limb, vis, 40, (double)0.0F, t);
               bodyRing(B, d, r, r * 1.08, limb, vis, limb, 0.0F, 40, (double)0.0F, t);
               bodyRing(B, d, r * 1.08, r * 3.4, col, vis * 0.16F, col, 0.0F, 40, (double)0.0F, t);
               int mare = Gfx.lerpColor(col, 0, 0.22F);
               double[][] spots = new double[][]{{-0.3, (double)0.25F, 0.28}, {0.28, 0.05, 0.22}, {0.05, -0.35, 0.18}};

               for(double[] sp : spots) {
                  double ox = sp[0] * Math.sin(r);
                  double oy = sp[1] * Math.sin(r);
                  double[] C = new double[]{cx * Math.cos(r * 0.3) + e1x * ox + e2x * oy, cy * Math.cos(r * 0.3) + e1y * ox + e2y * oy, cz * Math.cos(r * 0.3) + e1z * ox + e2z * oy, e1x, e1y, e1z, e2x, e2y, e2z};
                  bodyRing(C, d * 0.999, (double)0.0F, r * sp[2], mare, vis * 0.35F, mare, 0.0F, 20, (double)0.0F, t);
               }
            } else if (b.kind() == 3) {
               int a1 = aurora1(p);
               bodyRing(B, d, r, r * 1.6, a1, vis * 0.45F, a1, 0.0F, 48, (double)0.0F, t);
               int n = 64;

               for(int i = 0; i < n; ++i) {
                  double v0 = -r + (double)2.0F * r * (double)i / (double)n;
                  double v1 = v0 + (double)2.0F * r / (double)n;
                  double vm = (v0 + v1) / (double)2.0F / r;
                  if (!LiveSky.synthGap(vm, t)) {
                     double h0 = Math.sqrt(Math.max((double)0.0F, r * r - v0 * v0));
                     double h1 = Math.sqrt(Math.max((double)0.0F, r * r - v1 * v1));
                     int c0 = LiveSky.synthColor(v0 / r);
                     int c1 = LiveSky.synthColor(v1 / r);
                     quad(disc(B, -h0, v0, d), disc(B, h0, v0, d), disc(B, h1, v1, d), disc(B, -h1, v1, d), c0, vis, c0, vis, c1, vis, c1, vis);
                  }
               }
            } else {
               int a1 = aurora1(p);
               int a2 = aurora2(p);
               bodyRing(B, d, (double)0.0F, r, 262664, vis, 262664, vis, 48, (double)0.0F, t);
               bodyRing(B, d, r, r * 1.035, 16774364, vis, 16774364, vis, 64, (double)0.25F, t);
               bodyRing(B, d, r * 1.035, r * 1.2, Gfx.lerpColor(a1, 16777215, 0.4F), vis * 0.95F, a1, 0.0F, 64, (double)0.5F, t);
               bodyRing(B, d, r * 1.2, r * 2.4, a2, vis * 0.25F, a2, 0.0F, 64, 0.8, t);
            }

         }
      }
   }

   private static double[] disc(double[] B, double u, double v, double d) {
      double x = B[0] + B[3] * u + B[6] * v;
      double y = B[1] + B[4] * u + B[7] * v;
      double z = B[2] + B[5] * u + B[8] * v;
      double l = Math.sqrt(x * x + y * y + z * z);
      return p(x / l * d, y / l * d, z / l * d);
   }

   private static void bodyRing(double[] B, double d, double r0, double r1, int c0, float a0, int c1, float a1, int seg, double flick, double t) {
      double s0 = Math.sin(r0);
      double k0 = Math.cos(r0);
      double s1 = Math.sin(r1);
      double k1 = Math.cos(r1);

      for(int i = 0; i < seg; ++i) {
         double th0 = (double)i * Math.PI * (double)2.0F / (double)seg;
         double th1 = (double)(i + 1) * Math.PI * (double)2.0F / (double)seg;
         float f0 = flick > (double)0.0F ? (float)((double)1.0F - flick + flick * ((double)0.5F + (double)0.5F * Math.sin(th0 * (double)7.0F + t * 0.9) * Math.sin(th0 * (double)3.0F - t * (double)0.5F))) : 1.0F;
         float f1 = flick > (double)0.0F ? (float)((double)1.0F - flick + flick * ((double)0.5F + (double)0.5F * Math.sin(th1 * (double)7.0F + t * 0.9) * Math.sin(th1 * (double)3.0F - t * (double)0.5F))) : 1.0F;
         double c0x = Math.cos(th0);
         double c0y = Math.sin(th0);
         double c1x = Math.cos(th1);
         double c1y = Math.sin(th1);
         quad(p((B[0] * k0 + (B[3] * c0x + B[6] * c0y) * s0) * d, (B[1] * k0 + (B[4] * c0x + B[7] * c0y) * s0) * d, (B[2] * k0 + (B[5] * c0x + B[8] * c0y) * s0) * d), p((B[0] * k0 + (B[3] * c1x + B[6] * c1y) * s0) * d, (B[1] * k0 + (B[4] * c1x + B[7] * c1y) * s0) * d, (B[2] * k0 + (B[5] * c1x + B[8] * c1y) * s0) * d), p((B[0] * k1 + (B[3] * c1x + B[6] * c1y) * s1) * d, (B[1] * k1 + (B[4] * c1x + B[7] * c1y) * s1) * d, (B[2] * k1 + (B[5] * c1x + B[8] * c1y) * s1) * d), p((B[0] * k1 + (B[3] * c0x + B[6] * c0y) * s1) * d, (B[1] * k1 + (B[4] * c0x + B[7] * c0y) * s1) * d, (B[2] * k1 + (B[5] * c0x + B[8] * c0y) * s1) * d), c0, a0 * f0, c0, a0 * f1, c1, a1 * f1, c1, a1 * f0);
      }

   }

   private static void drawPlayerFx(class_310 mc, Config c, class_4597 buffers, class_243 cam, float pt, double t, SkyPreset p) {
      class_746 pl = mc.field_1724;
      if (pl != null && !pl.method_5767()) {
         class_243 pos = pl.method_30950(pt);
         long now = System.currentTimeMillis();
         NowPlaying np = SpotifyClient.now();
         float beat = np.playing ? np.beatPulse(np.progressNow(c.lyricsOffsetMs + 120)) : 0.0F;
         int acc = Theme.accent();
         int skyCol = p != null ? aurora1(p) : acc;
         if (c.trail > 0 && SkyTextures.spritesReady()) {
            double mvx = pos.field_1352 - lastTx;
            double mvz = pos.field_1350 - lastTz;
            if (now - lastTrail > 35L && mvx * mvx + mvz * mvz > 9.0E-4) {
               lastTrail = now;
               lastTx = pos.field_1352;
               lastTz = pos.field_1350;
               double jx = (Math.random() - (double)0.5F) * 0.35;
               double jz = (Math.random() - (double)0.5F) * 0.35;
               TRAIL.addLast(new double[]{pos.field_1352 + jx, pos.field_1351 + 0.12 + Math.random() * (double)0.25F, pos.field_1350 + jz, (double)now, (double)now / (double)1400.0F % (double)1.0F});
            }

            while(!TRAIL.isEmpty() && (double)now - ((double[])TRAIL.peekFirst())[3] > (double)1300.0F) {
               TRAIL.pollFirst();
            }

            if (!TRAIL.isEmpty()) {
               class_4588 ts = buffers.method_73477(class_12249.method_76022(SkyTextures.SPRITES));

               for(double[] q : TRAIL) {
                  float age = (float)(((double)now - q[3]) / (double)1300.0F);
                  int col = c.trail == 2 ? Gfx.hsv((float)q[4], 0.65F, 1.0F) : (c.trail == 3 ? skyCol : acc);
                  double rise = (double)age * 0.35;
                  sprite(ts, q[0] - cam.field_1352, q[1] + rise - cam.field_1351, q[2] - cam.field_1350, 0.32 * ((double)1.0F - (double)age * 0.6) * ((double)1.0F + 0.4 * (double)beat), 2, col, (1.0F - age) * 0.9F);
               }
            }
         } else if (!TRAIL.isEmpty()) {
            TRAIL.clear();
         }

         if (c.aura) {
            quads = buffers.method_73477(class_12249.method_76023());
            double fx0 = pos.field_1352 - cam.field_1352;
            double fy0 = pos.field_1351 + 0.03 - cam.field_1351;
            double fz0 = pos.field_1350 - cam.field_1350;
            int seg = 40;
            float pulse = 0.35F + 0.65F * beat;
            double r0 = 0.55 + 0.08 * (double)beat;
            double r1 = r0 + 0.16;

            for(int i = 0; i < seg; ++i) {
               double a0 = (double)i * Math.PI * (double)2.0F / (double)seg + t * 0.6;
               double a1 = (double)(i + 1) * Math.PI * (double)2.0F / (double)seg + t * 0.6;
               float k = (float)((double)0.5F + (double)0.5F * Math.cos(a0 * (double)3.0F - t * 2.4));
               float al = (0.18F + 0.45F * k) * pulse;
               int col = c.trail == 2 ? Gfx.hsv((float)(((double)i / (double)seg + t * 0.1) % (double)1.0F), 0.6F, 1.0F) : acc;
               quad(p(fx0 + Math.cos(a0) * r0, fy0, fz0 + Math.sin(a0) * r0), p(fx0 + Math.cos(a1) * r0, fy0, fz0 + Math.sin(a1) * r0), p(fx0 + Math.cos(a1) * r1, fy0, fz0 + Math.sin(a1) * r1), p(fx0 + Math.cos(a0) * r1, fy0, fz0 + Math.sin(a0) * r1), col, al, col, al, col, 0.0F, col, 0.0F);
            }

            quads = null;
         }

      }
   }

   private static double skyEl() {
      double base = (double)(-camPitch + 3.0F);
      return NeonLyrics.cfg().lyricsUnderground && !skyOpen ? base : Math.max((double)-6.0F, Math.min((double)60.0F, base));
   }

   private static double degPerPx(class_310 mc, Config c) {
      double guiH = (double)mc.method_22683().method_4502();
      double focalRef = Math.max((double)1.0F, guiH) / (double)2.0F / Math.tan(Math.toRadians((double)35.0F));
      return Math.toDegrees((double)c.lyricsSize / focalRef);
   }

   private static void drawLyrics(class_310 mc, Config c, class_4597 buffers, int color, float dt) {
      NowPlaying np = SpotifyClient.now();
      long now = System.currentTimeMillis();
      int li = -1;
      long prog = 0L;
      if (np.hasTrack() && np.lyricsState == NowPlaying.LyricsState.SYNCED && np.playing) {
         prog = np.progressNow(c.lyricsOffsetMs + 120);
         li = np.lineIndex(prog);
         if (li >= 0 && prog > np.lineEnd(li) + 400L) {
            li = -1;
         }
      }

      double dpp = degPerPx(mc, c);
      if (li != activeIdx || !String.valueOf(np.trackId).equals(activeTrack)) {
         if (li >= 0 || !String.valueOf(np.trackId).equals(activeTrack)) {
            exiting.clear();
         } else if (active != null) {
            active.exitAt = now;
            exiting.add(active);
         }

         active = null;
         activeIdx = li;
         activeTrack = String.valueOf(np.trackId);
         if (li >= 0 && !((NowPlaying.Line)np.lines.get(li)).text().isBlank()) {
            active = new SkyLine((NowPlaying.Line)np.lines.get(li), (double)camYaw, skyEl(), dpp);
         }
      }

      exiting.removeIf((sx) -> now - sx.exitAt > 520L);

      while(exiting.size() > 1) {
         exiting.remove(0);
      }

      for(SkyLine s : exiting) {
         drawLine(mc, c, buffers, s, color, -1.0F, now, dt, dpp);
      }

      if (active != null) {
         drawLine(mc, c, buffers, active, color, np.wordPosition(li, prog), now, dt, dpp);
      }

   }

   private static double angDiff(double a, double b) {
      return ((a - b) % (double)360.0F + (double)540.0F) % (double)360.0F - (double)180.0F;
   }

   private static void drawLine(class_310 mc, Config c, class_4597 buffers, SkyLine s, int color, float wp, long now, float dt, double dpp) {
      if (c.lyricsFollow && !c.lyricsViewLock && s.exitAt == 0L) {
         double dAz = angDiff((double)camYaw, s.baseAz);
         double kh = (double)1.0F - Math.exp((double)-3.0F * (double)dt);
         if (Math.abs(dAz) > (double)26.0F) {
            s.baseAz += (dAz - Math.signum(dAz) * (double)26.0F) * kh;
         }

         double dEl = skyEl() - s.baseEl;
         double kv = (double)1.0F - Math.exp(-(Math.abs(dEl) > (double)6.0F ? (double)4.0F : (double)1.5F) * (double)dt);
         s.baseEl += dEl * kv;
      }

      float exit = s.exitAt == 0L ? 0.0F : Anim.clamp((float)(now - s.exitAt) / 480.0F);
      float lineA = (1.0F - Anim.outCubic(exit)) * c.lyricsOpacity;
      if (!(lineA <= 0.01F)) {
         String[] words = s.line.words();
         int cur = wp < 0.0F ? words.length : (int)Math.floor((double)wp);
         class_327 font = mc.field_1772;
         double d = dist * 0.9;
         float k = (float)(Math.toRadians(dpp) * d);
         int space = Gfx.w(" ", Gfx.LYRICS);
         int shadow = Gfx.lerpColor(color, 656916, 0.75F);
         long startDelay = 0L;
         NowPlaying npB = SpotifyClient.now();
         float beat = c.fxBeatPulse ? npB.beatPulse(npB.progressNow(c.lyricsOffsetMs + 120)) : 0.0F;
         boolean through = c.lyricsUnderground && !skyOpen;
         int glowCol = c.lyricsGlowColor < 0 ? color : LYRIC_COLORS[Math.floorMod(c.lyricsGlowColor, LYRIC_COLORS.length)];

         for(Chunk ch : s.chunks) {
            if (s.exitAt != 0L || ch.from <= cur) {
               float kk = k * ch.size;
               double az = Math.toRadians(s.baseAz + ch.offAz);
               double el = Math.toRadians(s.baseEl + ch.offEl + (double)(Anim.outCubic(exit) * 3.0F));
               double dx = -Math.sin(az) * Math.cos(el);
               double dy = Math.sin(el);
               double dz = Math.cos(az) * Math.cos(el);
               double r0x = -Math.cos(az);
               double r0z = -Math.sin(az);
               double u0x = -r0z * dy;
               double u0y = r0z * dx - r0x * dz;
               double u0z = r0x * dy;
               double ct = Math.cos((double)ch.yawTilt);
               double st = Math.sin((double)ch.yawTilt);
               double rX = r0x * ct + dx * st;
               double rY = dy * st;
               double rZ = r0z * ct + dz * st;
               double cr = Math.cos((double)ch.roll);
               double sr = Math.sin((double)ch.roll);
               double Rx = rX * cr + u0x * sr;
               double Ry = rY * cr + u0y * sr;
               double Rz = rZ * cr + u0z * sr;
               double Ux = u0x * cr - rX * sr;
               double Uy = u0y * cr - rY * sr;
               double Uz = u0z * cr - rZ * sr;
               double Nx = Ry * Uz - Rz * Uy;
               double Ny = Rz * Ux - Rx * Uz;
               double Nz = Rx * Uy - Ry * Ux;
               if (Nx * dx + Ny * dy + Nz * dz > (double)0.0F) {
                  Nx = -Nx;
                  Ny = -Ny;
                  Nz = -Nz;
               }

               Matrix4f m0 = M0.set(base).mul(TMP.set((float)Rx * kk, (float)Ry * kk, (float)Rz * kk, 0.0F, (float)(-Ux) * kk, (float)(-Uy) * kk, (float)(-Uz) * kk, 0.0F, (float)Nx * kk, (float)Ny * kk, (float)Nz * kk, 0.0F, (float)(dx * d), (float)(dy * d), (float)(dz * d), 1.0F));
               float lx = (float)(-ch.widthPx) / 2.0F;

               for(int i = ch.from; i < ch.to; ++i) {
                  String word = words[i];
                  int ww = Gfx.w(word, Gfx.LYRICS);
                  boolean on = s.exitAt != 0L || i <= cur;
                  if (on && s.shown[i] == 0L) {
                     s.shown[i] = Math.max(now, s.born + startDelay);
                  }

                  if (!on) {
                     lx += (float)(ww + space);
                  } else {
                     float raw = Anim.since(s.shown[i], 125L);
                     float e = Anim.outCubic(raw);
                     float a = e * lineA;
                     boolean current = s.exitAt == 0L && i == cur;
                     Matrix4f m = WM.set(m0);
                     if (current && beat > 0.01F) {
                        float bs = 1.0F + 0.07F * beat;
                        m.translate(lx + (float)ww / 2.0F, 0.0F, 0.0F).scale(bs, bs, 1.0F).translate(-(lx + (float)ww / 2.0F), 0.0F, 0.0F);
                     }

                     switch (c.lyricsAnim) {
                        case 1:
                           float ps = 1.3F - 0.3F * Anim.outBack(raw);
                           m.translate(lx + (float)ww / 2.0F, 0.0F, 0.0F).scale(ps, ps, 1.0F).translate((float)(-ww) / 2.0F, -4.5F, 0.0F);
                           break;
                        case 2:
                           m.translate(lx - (1.0F - e) * 10.0F, -4.5F, 0.0F);
                           break;
                        default:
                           m.translate(lx, -4.5F + (1.0F - e) * 3.0F, 0.0F);
                     }

                     int glowN = Q_GLOW[q()];
                     boolean glowOn = c.lyricsGlow && AutoPerf.allow(3);
                     if (glowOn && glowN > 0) {
                        float gs = c.lyricsGlowStrength * (current ? 1.25F : 1.0F) * (8.0F / (float)glowN) * 0.75F;

                        for(int qi = 0; qi < glowN; ++qi) {
                           double ang = (double)qi * Math.PI * (double)2.0F / (double)glowN + (Math.PI / 8D);
                           float r = 1.0F;
                           word(font, buffers, m, word, (float)Math.cos(ang) * r, (float)Math.sin(ang) * r, 0.04F, glowCol, a * 0.16F * gs, through);
                        }
                     } else if (glowOn) {
                        word(font, buffers, m, word, 0.0F, 0.6F, 0.04F, glowCol, a * 0.45F * c.lyricsGlowStrength, through);
                     } else {
                        word(font, buffers, m, word, 0.0F, 0.9F, 0.0F, shadow, a * 0.55F, through);
                     }

                     int col = current ? Gfx.lerpColor(color, 16777215, 0.6F) : Gfx.lerpColor(color, 16777215, 0.2F);
                     word(font, buffers, m, word, 0.0F, 0.0F, 0.12F, col, a, through);
                     lx += (float)(ww + space);
                  }
               }
            }
         }

      }
   }

   private static class_2561 lyricComp(String w) {
      int f = NeonLyrics.cfg().lyricsFont;
      if (f != compFont || COMP.size() > 400) {
         COMP.clear();
         compFont = f;
      }

      return (class_2561)COMP.computeIfAbsent(w, (k) -> Gfx.comp(k, Gfx.LYRICS));
   }

   private static void word(class_327 font, class_4597 buffers, Matrix4f m, String w, float x, float y, float z, int rgb, float a, boolean through) {
      x *= 0.27F;
      y *= 0.27F;
      z *= 0.12F;
      if (!(a <= 0.03F)) {
         Matrix4f var10 = SCR.set(m).translate(x, y, z);
         font.method_27522(lyricComp(w), 0.0F, 0.0F, Gfx.argbRaw(rgb, a), false, var10, buffers, through ? class_6415.field_33994 : class_6415.field_33993, 0, 15728880);
      }
   }

   static {
      DOME_A = new float[DOME_EL.length];
      DOME_C = new int[DOME_EL.length];
      domeGridStep = -1;
      flashNext = (double)0.0F;
      flashT0 = (double)-10.0F;
      bolt = new double[0][0];
      PALETTES = new int[][]{{10719743, 16184063}, {16740036, 16769266}, {3073750, 10155775}, {4652976, 8186111}, {16757596, 16739950}, {10475775, 16777215}, {13716479, 4970751}};
      PALETTE_KEYS = new String[]{"purple", "pink", "ocean", "mint", "sunset", "ice", "neon"};
      CONST = new double[][][]{{{(double)30.0F, (double)48.0F}, {(double)36.0F, (double)50.0F}, {(double)42.0F, (double)49.0F}, {(double)47.0F, (double)46.0F}, {(double)50.0F, (double)41.0F}, {(double)57.0F, (double)42.0F}, {(double)56.0F, (double)47.0F}}, {{(double)160.0F, (double)38.0F}, {(double)165.0F, (double)44.0F}, {(double)171.0F, (double)40.0F}, {(double)177.0F, (double)46.0F}, {(double)183.0F, (double)41.0F}}, {{(double)250.0F, (double)30.0F}, {(double)254.0F, (double)36.0F}, {(double)258.0F, (double)30.0F}, {(double)251.0F, (double)25.0F}, {(double)257.0F, (double)24.0F}, {(double)254.0F, (double)36.0F}, {(double)254.0F, (double)43.0F}}, {{(double)320.0F, (double)55.0F}, {(double)326.0F, (double)58.0F}, {(double)331.0F, (double)55.0F}, {(double)326.0F, (double)52.0F}, {(double)320.0F, (double)55.0F}}};
      introTrack = "";
      introStart = 0L;
      introAz = (double)0.0F;
      introEl = (double)0.0F;
      TEX_EL = new double[]{(double)-8.0F, (double)-3.0F, (double)2.0F, (double)8.0F, (double)15.0F, (double)24.0F, (double)35.0F, (double)48.0F, (double)62.0F, (double)76.0F, (double)90.0F};
      meshVer = -1;
      meshStep = (double)0.0F;
      frameNo = 0;
      liveStep = (double)0.0F;
      SUB_COL = new int[16];
      SUB_P = new float[16][3];
      TRAIL = new ArrayDeque();
      lastTrail = 0L;
      lastSide = (double)0.0F;
      exiting = new ArrayList();
      activeIdx = -2;
      activeTrack = "";
      M0 = new Matrix4f();
      TMP = new Matrix4f();
      WM = new Matrix4f();
      SCR = new Matrix4f();
      COMP = new HashMap();
      compFont = -1;
      LYRIC_COLORS = new int[]{13219327, 16777215, 16747224, 9098495, 9240520, 16765562, 16743034, 11635967};
   }

   private static final class Chunk {
      int from;
      int to;
      int widthPx;
      double offAz;
      double offEl;
      float yawTilt;
      float roll;
      float size = 1.0F;
   }

   private static final class SkyLine {
      final NowPlaying.Line line;
      final long[] shown;
      final List<Chunk> chunks = new ArrayList();
      double baseAz;
      double baseEl;
      final long born = System.currentTimeMillis();
      long exitAt = 0L;

      SkyLine(NowPlaying.Line l, double az, double el, double degPerPx) {
         this.line = l;
         this.shown = new long[l.words().length];
         this.baseAz = az;
         this.baseEl = el;
         String[] w = l.words();
         int space = Gfx.w(" ", Gfx.LYRICS);

         int j;
         for(int i = 0; i < w.length; i = j) {
            j = i + 1;

            for(int chars = w[i].length(); j < w.length && j - i < 3 && chars + w[j].length() <= (j - i == 1 ? 12 : 9); ++j) {
               chars += w[j].length();
            }

            Chunk c = new Chunk();
            c.from = i;
            c.to = j;

            for(int k = i; k < j; ++k) {
               c.widthPx += Gfx.w(w[k], Gfx.LYRICS) + (k > i ? space : 0);
            }

            this.chunks.add(c);
         }

         double gap = (double)space * 2.4 * degPerPx;
         int n = this.chunks.size();
         int rowsN = n <= 2 ? 1 : (n >= 6 && WorldSky.RND.nextFloat() < 0.35F ? 3 : 2);
         if (n == 3 && WorldSky.RND.nextFloat() < 0.35F) {
            rowsN = 1;
         }

         List<List<Chunk>> rows = new ArrayList();
         int idx = 0;

         for(int r = 0; r < rowsN; ++r) {
            int left = n - idx;
            int rowsLeft = rowsN - r;
            int take = rowsLeft == 1 ? left : Math.max(1, Math.min(left - (rowsLeft - 1), Math.round((float)left / (float)rowsLeft + (WorldSky.RND.nextFloat() - 0.5F) * 1.2F)));
            rows.add(new ArrayList(this.chunks.subList(idx, idx + take)));
            idx += take;
         }

         int big = WorldSky.RND.nextInt(n);

         for(int k = 0; k < n; ++k) {
            ((Chunk)this.chunks.get(k)).size = (k == big ? 1.22F : 0.86F) + WorldSky.RND.nextFloat() * 0.2F;
         }

         double rowH = (double)17.0F * degPerPx;
         double side = (WorldSky.RND.nextDouble() * (double)2.0F - (double)1.0F) * (double)20.0F;
         if (Math.signum(side) == WorldSky.lastSide && WorldSky.RND.nextFloat() < 0.65F) {
            side = -side;
         }

         WorldSky.lastSide = Math.signum(side);
         double lift = (double)2.5F + WorldSky.RND.nextDouble() * (double)6.0F;
         double stair = (double)(WorldSky.RND.nextBoolean() ? 1 : -1) * ((double)5.0F + WorldSky.RND.nextDouble() * (double)8.0F);

         for(int r = 0; r < rows.size(); ++r) {
            List<Chunk> rr = (List)rows.get(r);
            double total = -gap;

            for(Chunk c : rr) {
               total += gap + (double)c.widthPx * degPerPx * (double)c.size;
            }

            if (total > (double)58.0F) {
               float f = (float)((double)58.0F / total);

               for(Chunk c : rr) {
                  c.size *= f;
               }

               total = (double)58.0F;
            }

            double rowShift = side + (double)r * stair + (WorldSky.RND.nextDouble() - (double)0.5F) * (double)4.0F;
            double maxShift = Math.max((double)0.0F, (double)46.0F - total / (double)2.0F);
            rowShift = Math.max(-maxShift, Math.min(maxShift, rowShift));
            double y = lift + (double)(rows.size() - 1 - r) * rowH + (WorldSky.RND.nextDouble() - (double)0.5F) * rowH * 0.15;
            double x = rowShift - total / (double)2.0F;

            for(int k = 0; k < rr.size(); ++k) {
               Chunk c = (Chunk)rr.get(k);
               double cw = (double)c.widthPx * degPerPx * (double)c.size;
               c.offAz = x + cw / (double)2.0F;
               c.offEl = y + (k % 2 == 0 ? 0.8 : -0.6) + (WorldSky.RND.nextDouble() - (double)0.5F) * 0.8;
               x += cw + gap;
               c.yawTilt = (float)Math.toRadians((double)((float)(WorldSky.RND.nextFloat() < 0.5F ? -1 : 1) * (5.0F + WorldSky.RND.nextFloat() * 14.0F)));
               c.roll = (float)Math.toRadians((double)((WorldSky.RND.nextFloat() - 0.5F) * 9.0F));
            }
         }

      }
   }
}
