package dev.neonlyrics.sky;

import dev.neonlyrics.config.Config;
import java.util.Random;

public final class LiveSky {
   public static final LiveSky MAIN = new LiveSky();
   private SkyPreset P;
   private float tr;
   private float tg;
   private float tb;
   private float hr;
   private float hg;
   private float hb;
   private float ar1;
   private float ag1;
   private float ab1;
   private float ar2;
   private float ag2;
   private float ab2;
   private double T;
   private float pattern = 1.0F;
   private float lively = 0.6F;
   private float breath = 1.0F;
   private float auroraOn = 1.0F;
   private double sunX;
   private double sunY;
   private double sunZ;
   private Body body;
   private float R;
   private float G;
   private float B;
   private static final double[][] PILLAR = new double[16][];

   public static Body body(SkyPreset p) {
      Body var10000;
      switch (p) {
         case SYNTHWAVE -> var10000 = new Body((double)180.0F, (double)12.0F, (double)12.0F, 16765803, 3);
         case GOLDEN_HOUR -> var10000 = new Body((double)200.0F, (double)4.0F, 3.6, 16761466, 0);
         case COTTON_CANDY -> var10000 = new Body((double)120.0F, (double)38.0F, 2.4, 16774368, 0);
         case SAKURA -> var10000 = new Body((double)60.0F, (double)9.0F, 2.6, 16769774, 0);
         case COSMOS -> var10000 = new Body((double)60.0F, (double)28.0F, (double)5.0F, 12166911, 1);
         case BLACK_HOLE -> var10000 = new Body((double)165.0F, (double)24.0F, 5.2, 16757850, 2);
         case BLOOD_MOON -> var10000 = new Body((double)200.0F, (double)22.0F, 4.4, 16728120, 1);
         case FROST -> var10000 = new Body((double)210.0F, (double)30.0F, 2.6, p.moon, 1);
         default -> var10000 = p.moon != 0 ? new Body((double)200.0F, (double)26.0F, 2.4, p.moon, 1) : null;
      }

      return var10000;
   }

   public static boolean synthGap(double v, double t) {
      if (v > 0.45) {
         return false;
      } else {
         double s = -v * (double)6.0F + t * 0.12;
         s -= Math.floor(s);
         return s < 0.06 + 0.46 * Math.max((double)0.0F, Math.min((double)1.0F, (0.45 - v) / 1.45));
      }
   }

   public void prepare(SkyPreset p, int a1, int a2, double t, Config c) {
      this.P = p;
      this.tr = r(p.top);
      this.tg = g(p.top);
      this.tb = b(p.top);
      this.hr = r(p.horizon);
      this.hg = g(p.horizon);
      this.hb = b(p.horizon);
      this.ar1 = r(a1);
      this.ag1 = g(a1);
      this.ab1 = b(a1);
      this.ar2 = r(a2);
      this.ag2 = g(a2);
      this.ab2 = b(a2);
      this.T = t * 2.2;
      if (c != null) {
         this.pattern = Math.max(0.2F, Math.min(1.5F, c.skyPattern));
         this.lively = Math.max(0.0F, Math.min(1.0F, c.skyLively));
         this.breath = c.skyBreath <= 0.01F ? 1.0F : 0.85F + 0.15F * (float)Math.sin(t * 0.45 * (double)Math.max(0.2F, c.skyBreath));
         this.auroraOn = c.fxAurora ? 1.0F : 0.0F;
      }

      this.body = body(p);
      if (this.body != null) {
         double a = Math.toRadians(this.body.az());
         double e = Math.toRadians(this.body.el());
         this.sunX = -Math.sin(a) * Math.cos(e);
         this.sunY = Math.sin(e);
         this.sunZ = Math.cos(a) * Math.cos(e);
      }

   }

   public static int synthColor(double v) {
      float k = (float)Math.max((double)0.0F, Math.min((double)1.0F, (v + (double)1.0F) / (double)2.0F));
      int lo = 16727450;
      int mid = 16747100;
      int hi = 16769658;
      return k < 0.5F ? mix(lo, mid, k * 2.0F) : mix(mid, hi, (k - 0.5F) * 2.0F);
   }

   private static int mix(int a, int b, float t) {
      int r = Math.round((float)(a >> 16 & 255) + (float)((b >> 16 & 255) - (a >> 16 & 255)) * t);
      int g = Math.round((float)(a >> 8 & 255) + (float)((b >> 8 & 255) - (a >> 8 & 255)) * t);
      int bl = Math.round((float)(a & 255) + (float)((b & 255) - (a & 255)) * t);
      return r << 16 | g << 8 | bl;
   }

   private static float r(int c) {
      return (float)(c >> 16 & 255) / 255.0F;
   }

   private static float g(int c) {
      return (float)(c >> 8 & 255) / 255.0F;
   }

   private static float b(int c) {
      return (float)(c & 255) / 255.0F;
   }

   private void add(float r, float g, float b, float k) {
      this.R += r * k;
      this.G += g * k;
      this.B += b * k;
   }

   private void over(float r, float g, float b, float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      this.R += (r - this.R) * k;
      this.G += (g - this.G) * k;
      this.B += (b - this.B) * k;
   }

   public int color(double x, double y, double z, float elDeg) {
      SkyPreset p = this.P;
      double az = Math.toDegrees(Math.atan2(-x, z));
      if (az < (double)0.0F) {
         az += (double)360.0F;
      }

      double t = this.T;
      float k = (float)Math.pow((double)clamp(elDeg / 72.0F), 0.55);
      this.R = this.hr + (this.tr - this.hr) * k;
      this.G = this.hg + (this.tg - this.hg) * k;
      this.B = this.hb + (this.tb - this.hb) * k;
      if (elDeg < 0.0F) {
         float d = clamp(-elDeg / 6.0F) * 0.55F;
         this.R *= 1.0F - d;
         this.G *= 1.0F - d;
         this.B *= 1.0F - d;
      }

      float lowGlow = (float)Math.exp((double)(-Math.max(0.0F, elDeg)) / (double)9.0F);
      switch (p) {
         case SYNTHWAVE:
            this.synth(elDeg);
            break;
         case GOLDEN_HOUR:
            this.add(1.0F, 0.55F, 0.28F, 0.5F * lowGlow);
            this.clouds(x, y, z, 0.54F, 0.85F, 16761994, 5909598, 0.02);
            break;
         case COTTON_CANDY:
            this.add(1.0F, 0.8F, 0.92F, 0.14F * lowGlow);
            this.clouds(x, y, z, 0.6F, 0.92F, 16777215, 15907032, 0.025);
            break;
         case SAKURA:
            this.add(1.0F, 0.61F, 0.8F, 0.4F * lowGlow);
            this.clouds(x, y, z, 0.57F, 0.6F, 16771314, 13144248, 0.02);
            break;
         case COSMOS:
            this.galaxyBand(x, y, z);
            this.add(this.ar2, this.ag2, this.ab2, 0.08F * lowGlow);
            break;
         case BLACK_HOLE:
            this.milkyWay(x, y, z, 0.22F);
            this.accretion(az, elDeg);
            break;
         case BLOOD_MOON:
            this.add(1.0F, 0.23F, 0.16F, 0.25F * lowGlow);
            this.clouds(x, y, z, 0.6F, 0.75F, 12070970, 1704968, 0.03);
            break;
         case FROST:
            this.iceBands(az, elDeg);
            this.curtains(az, elDeg, 0.45F);
            this.milkyWay(x, y, z, 0.2F);
            break;
         case AURORA:
         case CUSTOM:
            this.milkyWay(x, y, z, 0.16F);
            this.curtains(az, elDeg, 1.0F);
            this.add(this.ar1, this.ag1, this.ab1, 0.06F * lowGlow);
            break;
         case NEBULA:
            this.swirl(x, y, z);
            this.add(this.ar1, this.ag1, this.ab1, 0.1F * lowGlow);
            break;
         case NEON_CITY:
            this.cityGlow(az, elDeg);
            this.clouds(x, y, z, 0.62F, 0.55F, 6958202, 789022, 0.03);
            break;
         case MIDNIGHT:
            this.milkyWay(x, y, z, 0.5F);
            this.add(0.16F, 0.23F, 0.56F, 0.18F * lowGlow);
            break;
         case DEEP_SEA:
            this.caustics(x, y, z, elDeg);
            this.add(this.ar2, this.ag2, this.ab2, 0.16F * lowGlow);
            break;
         case STORM:
            this.clouds(x, y, z, 0.3F, 0.97F, 5923960, 1185311, 0.11);
            break;
         case INFERNO:
            this.lava(x, y, z, elDeg);
            this.add(1.0F, 0.35F, 0.08F, 0.35F * lowGlow);
            break;
         case MATRIX:
            this.code(az, elDeg);
            break;
         case PRISM:
            this.prism(az, elDeg);
            break;
         case PULSAR:
            this.milkyWay(x, y, z, 0.25F);
            this.pulsar(x, y, z);
            break;
         case AQUARELL:
            this.paint(x, y, z, elDeg);
      }

      if (this.body != null) {
         this.bodyGlow(x, y, z, az, elDeg);
      }

      int ri = Math.round(soft(this.R) * 255.0F);
      int gi = Math.round(soft(this.G) * 255.0F);
      int bi = Math.round(soft(this.B) * 255.0F);
      return ri << 16 | gi << 8 | bi;
   }

   private static float soft(float v) {
      if (v <= 0.8F) {
         return Math.max(0.0F, v);
      } else {
         float o = v - 0.8F;
         return 0.8F + 0.2F * (o / (o + 0.2F));
      }
   }

   private void synth(float el) {
      float glow = (float)Math.exp((double)(-Math.max(0.0F, el)) / (double)9.0F);
      this.add(this.ar1, this.ag1, this.ab1, 0.5F * glow);
      double line = Math.exp(-Math.pow(((double)el - 0.7) / 0.6, (double)2.0F));
      float pulse = 0.75F + 0.25F * (float)Math.sin(this.T * 1.6);
      this.add(this.ar2, this.ag2, this.ab2, (float)(line * 0.85 * (double)pulse));
      this.add(this.ar2, this.ag2, this.ab2, 0.08F * (float)Math.exp((double)(-Math.max(0.0F, el)) / (double)3.0F));
      if (el > 20.0F) {
         double sl = (double)0.5F + (double)0.5F * Math.sin((double)el * 1.3 - this.T * (double)0.5F);
         this.add(this.ar1, this.ag1, this.ab1, (float)(0.03 * sl * smooth((double)20.0F, (double)40.0F, (double)el) * (double)this.pattern));
      }

   }

   private void curtains(double az, float el, float strength) {
      if (!(this.auroraOn <= 0.0F) && !(el < -2.0F)) {
         double azr = Math.toRadians(az);
         double t = this.T * (0.3 + (double)this.lively * 0.45);

         for(int k = 0; k < 2; ++k) {
            double base = (double)(17 + k * 11) + (double)7.0F * Math.sin(azr * (double)2.0F + t * 0.22 + (double)k * 1.7) + (double)3.0F * Math.sin(azr * (double)5.0F - t * 0.35 + (double)k);
            double h = (double)el - base;
            double vert = h < (double)0.0F ? Math.exp(-h * h / (double)3.0F) : Math.exp(-h / ((double)15.0F + (double)(6 * k)));
            if (!(vert < 0.01)) {
               double fold = 0.55 + 0.45 * Math.sin(azr * (double)9.0F + (double)2.5F * Math.sin(azr * (double)2.0F + t * 0.45) + t * 0.7 + (double)(k * 3));
               double where = smooth((double)0.25F, 0.65, noise(Math.cos(azr) * 0.6876 + (double)(k * 5), Math.sin(azr) * 0.6876 + t * 0.04, (double)k + 0.3));
               float in = (float)(vert * (0.35 + 0.65 * fold) * ((double)0.25F + (double)0.75F * where) * (k == 0 ? (double)1.0F : 0.6) * (double)strength * (double)this.pattern * (double)this.breath);
               float m = clamp((float)(h / (double)18.0F));
               this.add(this.ar1 + (this.ar2 - this.ar1) * m, this.ag1 + (this.ag2 - this.ag1) * m, this.ab1 + (this.ab2 - this.ab1) * m, in * 0.85F);
            }
         }

      }
   }

   private void swirl(double x, double y, double z) {
      double t = this.T * 0.012 * ((double)0.5F + (double)this.lively);
      double ca = Math.cos(t);
      double sa = Math.sin(t);
      double rx = x * ca - z * sa;
      double rz = x * sa + z * ca;
      double w1 = fbm(rx * 1.2 + (double)3.0F, y * 1.2, rz * 1.2, 2);
      double w2 = fbm(rx * 1.2, y * 1.2 + (double)7.0F, rz * 1.2 + (double)1.0F, 2);
      double n = fbm(rx * 1.8 + w1 * 2.2, y * 1.8 + w2 * 2.2, rz * 1.8 - w1 * (double)1.5F + t * (double)2.0F, 3);
      double cloud = smooth(0.36, 0.78, n);
      double core = smooth(0.58, 0.86, n);
      if (!(cloud < 0.01)) {
         float mm = (float)smooth(0.3, 0.7, w1);
         float k = (float)(cloud * 0.6 * (double)this.pattern * (double)this.breath);
         this.add(this.ar2 + (this.ar1 - this.ar2) * mm, this.ag2 + (this.ag1 - this.ag2) * mm, this.ab2 + (this.ab1 - this.ab2) * mm, k);
         this.add(1.0F, 0.92F, 1.0F, (float)(core * 0.22 * (double)this.pattern));
      }
   }

   private void accretion(double az, float el) {
      Body bd = this.body;
      if (bd != null) {
         double du = ((az - bd.az()) % (double)360.0F + (double)540.0F) % (double)360.0F - (double)180.0F;
         du *= Math.cos(Math.toRadians((double)el));
         double dv = (double)el - bd.el();
         double R = bd.radius();
         double flat = 0.2;
         double rr = Math.sqrt(du * du + Math.pow(dv / flat, (double)2.0F));
         double dist = Math.sqrt(du * du + dv * dv);
         if (dist > R) {
            this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-(dist - R) / (R * 0.9)) * 0.35 * (double)this.pattern));
         }

         if (!(rr < R * 1.1) && !(rr > R * (double)6.5F)) {
            double band = smooth(R * 1.1, R * 1.35, rr) * ((double)1.0F - smooth(R * (double)3.0F, R * (double)6.5F, rr));
            double ang = Math.atan2(dv / flat, du);
            double a2 = ang - this.T * 0.3;
            double streak = (double)0.5F + (double)0.5F * noise(Math.cos(a2) * (double)3.0F, Math.sin(a2) * (double)3.0F + rr * 0.3, 4.2);
            double doppler = (double)1.0F + (double)0.75F * (-du / rr);
            float in = (float)(band * streak * doppler * (double)this.pattern);
            float hot = clamp((float)((double)1.0F - (rr - R * 1.1) / (R * (double)3.0F)));
            this.add(this.ar2 + (1.0F - this.ar2) * hot * 0.7F, this.ag2 + (this.ag1 - this.ag2) * hot + (1.0F - this.ag1) * hot * 0.3F, this.ab2 + (this.ab1 - this.ab2) * hot, in * 1.1F);
         }
      }
   }

   private void galaxyBand(double x, double y, double z) {
      double t = this.T * 0.004;
      double nx = 0.36 * Math.cos(t) - 0.73 * Math.sin(t);
      double ny = 0.58;
      double nz = 0.36 * Math.sin(t) + 0.73 * Math.cos(t);
      double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
      double d = (x * nx + y * ny + z * nz) / l;
      double band = Math.exp(-d * d / 0.04);
      if (!(band < 0.01)) {
         double core = Math.exp(-d * d / 0.005);
         double tint = fbm(x * 2.2 + (double)5.0F, y * 2.2, z * 2.2, 2);
         this.add(this.ar1, this.ag1, this.ab1, (float)(band * smooth(0.45, (double)0.75F, tint) * 0.22 * (double)this.pattern));
         double n = fbm(x * (double)5.0F + (double)2.0F, y * (double)5.0F, z * (double)5.0F - (double)1.0F, 3);
         double dust = Math.exp(-d * d / 0.0025) * smooth(0.45, 0.7, fbm(x * (double)11.0F, y * (double)11.0F + (double)3.0F, z * (double)11.0F, 2));
         float in = (float)(band * (0.4 + 0.8 * n) * ((double)1.0F - 0.7 * dust) * (double)this.pattern);
         float m = (float)smooth(0.3, 0.8, n);
         this.add(this.ar2 + (this.ar1 - this.ar2) * m, this.ag2 + (this.ag1 - this.ag2) * m, this.ab2 + (this.ab1 - this.ab2) * m, in * 0.45F);
         this.add(1.0F, 0.9F, 0.8F, (float)(core * ((double)1.0F - 0.7 * dust) * 0.35 * (double)this.pattern));
      }
   }

   private void cityGlow(double az, float el) {
      float low = (float)Math.exp((double)(-Math.max(0.0F, el)) / (double)10.0F);
      this.add(this.ar1, this.ag1, this.ab1, 0.42F * low);
      this.add(this.ar2, this.ag2, this.ab2, 0.22F * (float)Math.exp((double)(-Math.max(0.0F, el)) / (double)3.5F));
      double azc = Math.toRadians(az);
      double city = smooth(0.4, 0.8, noise(Math.cos(azc) * 2.865, (double)0.5F + Math.sin(azc) * 2.865, 1.3));
      this.add(this.ar1, this.ag1, this.ab1, (float)(0.22 * city * Math.exp((double)(-Math.max(0.0F, el)) / (double)5.0F)));
      if (!(el < -1.0F)) {
         for(int i = 0; i < 3; ++i) {
            double center = (double)(60 + i * 120) + (double)28.0F * Math.sin(this.T * (double)0.25F + (double)i * 2.1);
            double tilt = (double)18.0F * Math.sin(this.T * 0.18 + (double)i);
            double daz = ((az - center - tilt * (double)el / (double)60.0F) % (double)360.0F + (double)540.0F) % (double)360.0F - (double)180.0F;
            double w = 1.8 + (double)el * 0.06;
            double beam = Math.exp(-(daz * daz) / (w * w)) * Math.exp((double)(-Math.max(0.0F, el)) / (double)50.0F) * smooth((double)-1.0F, (double)3.0F, (double)el);
            if (!(beam < 0.005)) {
               float br = (float)(beam * (double)0.5F * (double)this.pattern);
               if (i == 1) {
                  this.add(this.ar2, this.ag2, this.ab2, br);
               } else if (i == 0) {
                  this.add(this.ar1, this.ag1, this.ab1, br);
               } else {
                  this.add(0.9F, 0.9F, 1.0F, br * 0.8F);
               }
            }
         }

      }
   }

   private void iceBands(double az, float el) {
      if (!(el < 2.0F)) {
         double azi = Math.toRadians(az);
         double n = noise(Math.cos(azi) * 1.719, this.T * 0.05 + Math.sin(azi) * 1.719, 2.2);
         double band = Math.pow((double)0.5F + (double)0.5F * Math.sin((double)el * 0.35 + n * (double)3.0F - this.T * 0.15), (double)6.0F);
         this.add(this.ar1, this.ag1, this.ab1, (float)(0.16 * band * smooth((double)5.0F, (double)25.0F, (double)el) * (double)this.pattern));
      }
   }

   private void lava(double x, double y, double z, float el) {
      double t = this.T * 0.03 * (0.6 + (double)this.lively);
      double w = fbm(x * 1.6 + (double)3.0F, y * 1.6 - t, z * 1.6, 2);
      double n = fbm(x * 2.4 + w * 1.6 + t, y * 2.4 - t * 0.7, z * 2.4 - w * 1.2, 3);
      double vein = Math.pow((double)1.0F - Math.abs((double)2.0F * n - (double)1.0F), (double)6.0F);
      double pulse = (double)0.75F + (double)0.25F * Math.sin(this.T * 1.3 + n * (double)12.0F);
      float k = (float)(vein * pulse * (double)this.pattern * (double)this.breath * (0.4 + 0.6 * smooth((double)-2.0F, (double)20.0F, (double)el)));
      this.add(this.ar1, this.ag1, this.ab1, k * 1.1F);
      this.add(this.ar2, this.ag2, this.ab2, (float)(Math.pow(vein, (double)3.0F) * 0.8 * (double)this.pattern));
      this.add(0.5F, 0.06F, 0.02F, (float)(smooth(0.45, 0.8, n) * 0.18));
   }

   private void code(double az, float el) {
      if (!(el < -2.0F)) {
         double colW = (double)4.0F;
         double col = Math.floor(az / colW);
         double h1 = hash3((int)col, 7, 3);
         double h2 = hash3((int)col, 11, 5);
         double speed = (double)0.25F + h1 * (double)0.5F * ((double)0.5F + (double)this.lively);
         double head = (double)90.0F - (this.T * speed * 0.35 + h2) % (double)1.0F * (double)110.0F;
         double d = head - (double)el;
         double cell = Math.floor((double)el / (double)3.0F);
         double flick = hash3((int)col, (int)cell, (int)Math.floor(this.T * (double)3.0F + h1 * (double)7.0F)) > (double)0.25F ? (double)1.0F : 0.35;
         double edge = Math.abs(az / colW - col - (double)0.5F) < 0.38 ? (double)1.0F : 0.2;
         if (d < (double)0.0F) {
            double trail = Math.exp(d / (double)14.0F) * flick * edge;
            this.add(this.ar1, this.ag1, this.ab1, (float)(trail * (double)0.75F * (double)this.pattern));
         }

         if (Math.abs(d) < 2.2) {
            this.add(this.ar2, this.ag2, this.ab2, (float)(((double)1.0F - Math.abs(d) / 2.2) * edge * (double)this.pattern));
         }

         this.add(this.ar1, this.ag1, this.ab1, (float)(0.05 * flick * edge * ((double)0.5F + (double)0.5F * Math.sin(this.T + col))));
      }
   }

   private void prism(double az, float el) {
      double azr = Math.toRadians(az);
      double t = this.T * (0.15 + (double)this.lively * 0.2);
      double beams = Math.pow((double)0.5F + (double)0.5F * Math.sin(azr * (double)7.0F + t + (double)el * 0.035), (double)14.0F);
      double beams2 = Math.pow((double)0.5F + (double)0.5F * Math.sin(azr * (double)11.0F - t * 1.3 + (double)el * 0.02 + (double)1.0F), (double)18.0F);
      double fall = smooth((double)0.0F, (double)75.0F, (double)el);
      double hue = (az / (double)360.0F + this.T * 0.02) % (double)1.0F;
      int c = hsv(hue, 0.6, (double)1.0F);
      int c2 = hsv((hue + 0.33) % (double)1.0F, 0.6, (double)1.0F);
      this.add(r(c), g(c), b(c), (float)(beams * fall * (double)0.5F * (double)this.pattern * (double)this.breath));
      this.add(r(c2), g(c2), b(c2), (float)(beams2 * fall * 0.35 * (double)this.pattern));
      double top = Math.exp((double)(-(90.0F - el)) / (double)18.0F);
      this.add(1.0F, 0.95F, 1.0F, (float)(top * (double)0.25F * (double)this.pattern));
   }

   private void pulsar(double x, double y, double z) {
      double a = Math.toRadians((double)30.0F);
      double e = Math.toRadians((double)50.0F);
      double px = -Math.sin(a) * Math.cos(e);
      double py = Math.sin(e);
      double pz = Math.cos(a) * Math.cos(e);
      double dot = x * px + y * py + z * pz;
      double ang = Math.toDegrees(Math.acos(Math.max((double)-1.0F, Math.min((double)1.0F, dot))));
      this.add(1.0F, 1.0F, 1.0F, (float)(Math.exp(-ang / 1.2) * 0.9 + Math.exp(-ang / (double)6.0F) * (double)0.25F));
      this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-ang / (double)14.0F) * 0.2));
      double t = this.T * ((double)0.5F + (double)this.lively * 0.6);
      double ux = -Math.sin(a + (Math.PI / 2D));
      double uz = Math.cos(a + (Math.PI / 2D));
      double vx = py * uz;
      double vy = pz * ux - px * uz;
      double vz = -py * ux;
      double nx = Math.cos(t) * ux + Math.sin(t) * vx;
      double ny = Math.sin(t) * vy;
      double nz = Math.cos(t) * uz + Math.sin(t) * vz;
      double band = x * nx + y * ny + z * nz;
      double beam = Math.exp(-band * band / 0.0025) * Math.exp(-ang / (double)55.0F);
      this.add(this.ar1, this.ag1, this.ab1, (float)(beam * 0.7 * (double)this.pattern));
      double ringR = this.T * (double)0.25F % (double)1.0F * (double)70.0F;
      double ring = Math.exp(-Math.pow((ang - ringR) / (double)2.0F, (double)2.0F)) * ((double)1.0F - ringR / (double)70.0F);
      this.add(this.ar2, this.ag2, this.ab2, (float)(ring * 0.45 * (double)this.pattern * (double)this.breath));
   }

   private void paint(double x, double y, double z, float el) {
      double t = this.T * 0.02 * ((double)0.5F + (double)this.lively);
      int[] cols = new int[]{16752329, 10475775, 16765850, 12186312, 13215487};

      for(int k = 0; k < 3; ++k) {
         double n = fbm(x * 1.3 + (double)(k * 7) + t, y * 1.3 - t * 0.6, z * 1.3 + (double)(k * 3), 3);
         double blob = smooth(0.44, 0.62, n);
         if (!(blob < 0.01)) {
            double rim = Math.exp(-Math.pow((n - (double)0.5F) / 0.05, (double)2.0F));
            int c = cols[(k * 2 + (int)Math.floor(n * (double)5.0F)) % cols.length];
            this.over(r(c), g(c), b(c), (float)(blob * 0.65 * (double)this.pattern));
            this.R *= 1.0F - 0.12F * (float)rim;
            this.G *= 1.0F - 0.12F * (float)rim;
            this.B *= 1.0F - 0.12F * (float)rim;
         }
      }

   }

   private static int hsv(double h, double s, double v) {
      double hh = (h % (double)1.0F + (double)1.0F) % (double)1.0F * (double)6.0F;
      double f = hh - Math.floor(hh);
      double p = v * ((double)1.0F - s);
      double q = v * ((double)1.0F - s * f);
      double u = v * ((double)1.0F - s * ((double)1.0F - f));
      double rr;
      double gg;
      double bb;
      switch ((int)Math.floor(hh)) {
         case 0:
            rr = v;
            gg = u;
            bb = p;
            break;
         case 1:
            rr = q;
            gg = v;
            bb = p;
            break;
         case 2:
            rr = p;
            gg = v;
            bb = u;
            break;
         case 3:
            rr = p;
            gg = q;
            bb = v;
            break;
         case 4:
            rr = u;
            gg = p;
            bb = v;
            break;
         default:
            rr = v;
            gg = p;
            bb = q;
      }

      return (int)Math.round(rr * (double)255.0F) << 16 | (int)Math.round(gg * (double)255.0F) << 8 | (int)Math.round(bb * (double)255.0F);
   }

   private void aurora(double az, float el, float strength) {
      if (!(this.auroraOn <= 0.0F) && !(el < -2.0F)) {
         double azr = Math.toRadians(az);
         double t = this.T * (0.6 + (double)this.lively * 0.8);

         for(int k = 0; k < 2; ++k) {
            double base = (double)(22 + k * 9) + (double)10.0F * Math.sin(azr * (double)2.0F + t * 0.3 + (double)k * 2.1) + (double)5.0F * Math.sin(azr * (double)5.0F - t * 0.55 + (double)k) + (double)2.5F * Math.sin(azr * (double)11.0F + t * 1.1);
            double h = (double)el - base;
            double vert = h < (double)0.0F ? Math.exp(-h * h / (double)5.0F) : Math.exp(-h / ((double)13.0F + (double)(5 * k)));
            if (!(vert < 0.01)) {
               double rays = noise(az * 0.2 + (double)(k * 41) + t * 0.35, t * 0.9, (double)k * 7.3);
               rays = 0.35 + 1.1 * rays * rays;
               double band = smooth(0.28, 0.72, noise(az * 0.018 + (double)(k * 3), t * 0.06, 1.7 + (double)k));
               double pulse = 0.65 + 0.9 * Math.pow((double)0.5F + (double)0.5F * Math.sin(azr * (double)3.0F - t * 1.4 + (double)(k * 2)), (double)3.0F);
               float in = (float)(vert * rays * pulse * ((double)0.25F + (double)0.75F * band) * (k == 0 ? (double)1.0F : 0.6) * (double)strength * (double)this.pattern * (double)this.breath);
               float m = clamp((float)(h / (double)20.0F));
               this.add(this.ar1 + (this.ar2 - this.ar1) * m, this.ag1 + (this.ag2 - this.ag1) * m, this.ab1 + (this.ab2 - this.ab1) * m, in * 0.9F);
            }
         }

      }
   }

   private void milkyWay(double x, double y, double z, float strength) {
      double nx = 0.36;
      double ny = 0.58;
      double nz = 0.73;
      double d = x * nx + y * ny + z * nz;
      double band = Math.exp(-d * d / 0.03);
      if (!(band < 0.01)) {
         double n = fbm(x * (double)4.0F + this.T * 0.03, y * (double)4.0F - this.T * 0.02, z * (double)4.0F + this.T * 0.015, 3);
         double dust = Math.exp(-d * d / 0.0035) * smooth(0.42, 0.7, fbm(x * (double)9.0F, y * (double)9.0F + (double)3.0F, z * (double)9.0F, 2));
         float in = (float)(band * (0.35 + 0.9 * n) * ((double)1.0F - (double)0.75F * dust) * (double)strength * (double)this.pattern);
         float m = (float)n;
         this.add(0.62F + 0.38F * m, 0.7F + 0.2F * m, 1.0F - 0.18F * m, in * 0.55F);
      }
   }

   private void nebula(double x, double y, double z, float strength, double scale) {
      double t = this.T * (0.035 + (double)this.lively * 0.05);
      double wx = noise(x * 1.3 + t * 0.7, y * 1.3, z * 1.3 - t * (double)0.5F) - (double)0.5F;
      double wy = noise(x * 1.3 + (double)7.0F, y * 1.3 + t * 0.6, z * 1.3 + (double)3.0F) - (double)0.5F;
      double n = fbm(x * scale + t + wx * 1.4, y * scale - t * 0.6 + wy * 1.4, z * scale + t * 0.4 - wx, 3);
      double cloud = smooth(0.42, 0.85, n);
      if (!(cloud < 0.01)) {
         double m = fbm(x * scale * 1.7 - t, y * scale * 1.7, z * scale * 1.7 + (double)5.0F, 2);
         float in = (float)(cloud * (double)strength * (double)this.pattern * (double)this.breath);
         float mm = (float)smooth(0.3, (double)0.75F, m);
         this.add(this.ar1 + (this.ar2 - this.ar1) * mm, this.ag1 + (this.ag2 - this.ag1) * mm, this.ab1 + (this.ab2 - this.ab1) * mm, in * 0.6F);
      }
   }

   private void pillars(double az, float el) {
      if (!(el < -2.0F)) {
         double t = this.T * ((double)0.5F + (double)this.lively);
         float sum = 0.0F;

         for(double[] q : PILLAR) {
            double da = Math.abs(((az - q[0] - (double)6.0F * Math.sin(t * 0.2 * q[3] + q[2])) % (double)360.0F + (double)540.0F) % (double)360.0F - (double)180.0F);
            if (!(da > q[1] * (double)4.0F)) {
               double w = Math.exp(-da * da / (q[1] * q[1]));
               double height = (double)18.0F + (double)22.0F * ((double)0.5F + (double)0.5F * Math.sin(t * (double)0.5F * q[3] + q[2]));
               double vert = Math.exp((double)(-Math.max(0.0F, el)) / height) * smooth((double)-2.0F, (double)1.0F, (double)el);
               sum += (float)(w * vert * ((double)0.75F + (double)0.25F * Math.sin(t * 2.2 * q[3] + q[2] * (double)3.0F)));
            }
         }

         if (!(sum <= 0.003F)) {
            float m = clamp(el / 35.0F);
            this.add(this.ar1 + (this.ar2 - this.ar1) * m, this.ag1 + (this.ag2 - this.ag1) * m, this.ab1 + (this.ab2 - this.ab1) * m, sum * 0.85F * this.pattern * this.breath);
         }
      }
   }

   private void caustics(double x, double y, double z, float el) {
      double t = this.T * (0.45 + (double)this.lively * (double)0.5F);
      double s = 3.2;
      double n1 = noise(x * s + t, y * s + t * 0.7, z * s - t * 0.4);
      double n2 = noise(x * s * 1.6 - t * 0.8, y * s * 1.6 + (double)4.0F, z * s * 1.6 + t * (double)0.5F);
      double w1 = (double)1.0F - Math.abs((double)2.0F * n1 - (double)1.0F);
      double w2 = (double)1.0F - Math.abs((double)2.0F * n2 - (double)1.0F);
      double c = Math.pow(w1, (double)7.0F) + 0.7 * Math.pow(w2, (double)9.0F);
      float high = smooth01((el - 5.0F) / 50.0F);
      this.add(this.ar1, this.ag1, this.ab1, (float)(c * (double)0.5F * (double)high * (double)this.pattern * (double)this.breath));
      double az = Math.atan2(-x, z) + t * 0.05;
      double sh = noise(Math.cos(az) * (double)3.0F, (double)2.5F + Math.sin(az) * (double)3.0F, (double)7.0F);
      this.add(this.ar2, this.ag2, this.ab2, (float)(Math.pow(sh, (double)4.0F) * 0.35 * (double)high * (double)this.pattern));
   }

   private void clouds(double x, double y, double z, float thr, float opacity, int light, int dark, double speed) {
      if (!(y < 0.01)) {
         double s = (double)1.0F / (y + 0.12);
         double px = x * s;
         double pz = z * s;
         double t = this.T * speed * (1.2 + (double)1.5F * (double)this.lively);
         double n = fbm(px * 0.85 + t, pz * 0.85 + t * 0.35, t * 0.6, 4);
         double cov = smooth((double)thr, (double)thr + 0.22, n) * smooth((double)0.0F, 0.14, y);
         if (!(cov < 0.01)) {
            double lit = smooth(0.35, 0.95, n + 0.15 * y);
            if (this.body != null && this.body.kind() == 0) {
               lit = Math.min((double)1.0F, lit + 0.35 * Math.max((double)0.0F, x * this.sunX + y * this.sunY + z * this.sunZ));
            }

            float lr = r(light);
            float lg = g(light);
            float lb = b(light);
            float dr = r(dark);
            float dg = g(dark);
            float db = b(dark);
            float l = (float)lit;
            this.over(dr + (lr - dr) * l, dg + (lg - dg) * l, db + (lb - db) * l, (float)cov * opacity);
         }
      }
   }

   private void bodyGlow(double x, double y, double z, double az, float el) {
      double dot = x * this.sunX + y * this.sunY + z * this.sunZ;
      double ang = Math.toDegrees(Math.acos(Math.max((double)-1.0F, Math.min((double)1.0F, dot))));
      Body bd = this.body;
      float cr = r(bd.color());
      float cg = g(bd.color());
      float cb = b(bd.color());
      double rad = bd.radius();
      if (bd.kind() == 0) {
         this.add(cr, cg, cb, (float)(Math.exp(-ang / (double)14.0F) * 0.55 + Math.exp(-ang / (double)4.0F) * 0.45));
         if (this.P == SkyPreset.GOLDEN_HOUR || this.P == SkyPreset.SAKURA) {
            double around = Math.atan2((double)el - bd.el(), ((az - bd.az()) % (double)360.0F + (double)540.0F) % (double)360.0F - (double)180.0F);
            double ray = Math.pow((double)0.5F + (double)0.5F * Math.sin(around * (double)11.0F + this.T * 0.3 + noise(Math.cos(around) * (double)2.0F, this.T * (double)0.25F + Math.sin(around) * (double)2.0F, (double)3.0F) * (double)3.0F), (double)5.0F);
            this.add(cr, cg, cb, (float)(ray * Math.exp(-ang / (double)26.0F) * 0.28 * smooth(rad, rad * (double)2.5F, ang) * (double)this.pattern));
         }
      } else if (bd.kind() == 1) {
         this.add(cr, cg, cb, (float)(Math.exp(-ang / (double)5.0F) * 0.32 + Math.exp(-ang / (double)22.0F) * 0.14));
      } else if (bd.kind() == 3) {
         double out = Math.max((double)0.0F, ang - rad);
         this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-out / (double)10.0F) * 0.45 + Math.exp(-out / (double)3.0F) * 0.35));
      } else {
         if (ang < rad) {
            this.over(0.008F, 0.004F, 0.02F, 1.0F);
            return;
         }

         double around = Math.atan2((double)el - bd.el(), ((az - bd.az()) % (double)360.0F + (double)540.0F) % (double)360.0F - (double)180.0F);
         double fl = 0.6 + (double)0.5F * noise(Math.cos(around) * (double)3.0F, this.T * 0.9 + Math.sin(around) * (double)3.0F, (double)5.0F);
         double a5 = around + this.T * 0.02;
         double streams = (double)0.5F + (double)1.0F * Math.pow(noise(Math.cos(a5) * (double)5.0F + (double)9.0F, this.T * 0.35 + Math.sin(a5) * (double)5.0F, (double)2.0F), (double)2.0F) * (double)2.0F;
         double out = ang - rad;
         this.add(this.ar1, this.ag1, this.ab1, (float)(Math.exp(-out / 1.6) * 1.2 * fl));
         this.add(this.ar2, this.ag2, this.ab2, (float)(Math.exp(-out / (double)7.0F) * 0.45 * streams * (double)this.pattern));
      }

   }

   public int[] view(SkyPreset p, int a1, int a2, double t, int w, int h, float yaw, float pitch, float fovDeg) {
      this.prepare(p, a1, a2, t, (Config)null);
      int[] out = new int[w * h];
      double f = (double)h / (double)2.0F / Math.tan(Math.toRadians((double)(fovDeg / 2.0F)));
      double ya = Math.toRadians((double)yaw);
      double pi = Math.toRadians((double)pitch);
      double fx0 = -Math.sin(ya) * Math.cos(pi);
      double fy0 = -Math.sin(pi);
      double fz0 = Math.cos(ya) * Math.cos(pi);
      double rx = -Math.cos(ya);
      double ry = (double)0.0F;
      double rz = -Math.sin(ya);
      double ux = ry * fz0 - rz * fy0;
      double uy = rz * fx0 - rx * fz0;
      double uz = rx * fy0 - ry * fx0;
      Random rr = new Random((long)p.name().hashCode());
      double ph0 = rr.nextDouble() * (double)10.0F;

      for(int yy = 0; yy < h; ++yy) {
         for(int xx = 0; xx < w; ++xx) {
            double sx = (double)xx + (double)0.5F - (double)w / (double)2.0F;
            double sy = -((double)yy + (double)0.5F - (double)h / (double)2.0F);
            double dx = fx0 * f + rx * sx + ux * sy;
            double dy = fy0 * f + ry * sx + uy * sy;
            double dz = fz0 * f + rz * sx + uz * sy;
            double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= l;
            dy /= l;
            dz /= l;
            float el = (float)Math.toDegrees(Math.asin(dy));
            int c = this.color(dx, dy, dz, el);
            float cr = r(c);
            float cg = g(c);
            float cb = b(c);
            if (p.stars > 0.0F && el > 3.0F) {
               double hs = hash3((int)Math.floor(dx * (double)260.0F), (int)Math.floor(dy * (double)260.0F), (int)Math.floor(dz * (double)260.0F));
               if (hs > (double)1.0F - 0.0045 * (double)p.stars) {
                  float st = (float)((hs - ((double)1.0F - 0.0045 * (double)p.stars)) / (0.0045 * (double)p.stars)) * 0.9F;
                  cr = Math.min(1.0F, cr + st);
                  cg = Math.min(1.0F, cg + st);
                  cb = Math.min(1.0F, cb + st);
               }
            }

            Body bd = this.body;
            if (bd != null) {
               double ang = Math.toDegrees(Math.acos(Math.max((double)-1.0F, Math.min((double)1.0F, dx * this.sunX + dy * this.sunY + dz * this.sunZ))));
               double edge = (double)clamp((float)((bd.radius() - ang) / (double)0.5F + (double)0.5F));
               if (bd.kind() == 3) {
                  double v = ((double)el - bd.el()) / bd.radius();
                  if (edge > (double)0.0F && !synthGap(v, this.T / 2.2)) {
                     int sc = synthColor(v);
                     cr = (float)((double)cr + (double)(r(sc) - cr) * edge);
                     cg = (float)((double)cg + (double)(g(sc) - cg) * edge);
                     cb = (float)((double)cb + (double)(b(sc) - cb) * edge);
                  }
               } else if (bd.kind() == 2) {
                  double ring = Math.exp(-Math.pow((ang - bd.radius()) / 0.35, (double)2.0F));
                  cr = (float)Math.min((double)1.0F, (double)cr * ((double)1.0F - edge) + ring);
                  cg = (float)Math.min((double)1.0F, (double)cg * ((double)1.0F - edge) + ring * 0.92);
                  cb = (float)Math.min((double)1.0F, (double)cb * ((double)1.0F - edge) + ring * 0.8);
               } else if (edge > (double)0.0F) {
                  float br = bd.kind() == 0 ? 1.0F : 0.92F;
                  cr = (float)((double)cr + (double)(Math.min(1.0F, r(bd.color()) * 0.3F + 0.7F * br) - cr) * edge);
                  cg = (float)((double)cg + (double)(Math.min(1.0F, g(bd.color()) * 0.6F + 0.4F * br) - cg) * edge);
                  cb = (float)((double)cb + (double)(Math.min(1.0F, b(bd.color()) * 0.6F + 0.4F * br) - cb) * edge);
               }
            }

            double az = Math.atan2(-dx, dz);
            double hill = (double)1.5F + 2.2 * Math.sin(az * (double)3.0F + ph0) + 1.2 * Math.sin(az * (double)7.0F + ph0 * (double)2.0F);
            double tree = Math.max((double)0.0F, Math.sin(az * (double)95.0F + ph0)) * Math.max((double)0.0F, Math.sin(az * (double)37.0F + ph0 * (double)3.0F)) * (double)4.5F;
            if ((double)el < hill + tree) {
               cr = 0.024F;
               cg = 0.016F;
               cb = 0.04F;
            }

            float dk = Math.max(0.0F, ((float)yy - (float)h * 0.6F) / ((float)h * 0.4F));
            dk = dk * dk * 0.55F;
            cr *= 1.0F - dk;
            cg *= 1.0F - dk;
            cb *= 1.0F - dk;
            out[yy * w + xx] = -16777216 | Math.round(clamp(cr) * 255.0F) << 16 | Math.round(clamp(cg) * 255.0F) << 8 | Math.round(clamp(cb) * 255.0F);
         }
      }

      return out;
   }

   private static double hash3(int x, int y, int z) {
      int h = x * 374761393 + y * 668265263 + z * 1274126177;
      h = (h ^ h >>> 13) * 1274126177;
      h ^= h >>> 16;
      return (double)(h & 16777215) / (double)1.6777215E7F;
   }

   static double noise(double x, double y, double z) {
      int ix = (int)Math.floor(x);
      int iy = (int)Math.floor(y);
      int iz = (int)Math.floor(z);
      double fx = x - (double)ix;
      double fy = y - (double)iy;
      double fz = z - (double)iz;
      double ux = fx * fx * ((double)3.0F - (double)2.0F * fx);
      double uy = fy * fy * ((double)3.0F - (double)2.0F * fy);
      double uz = fz * fz * ((double)3.0F - (double)2.0F * fz);
      double a = hash3(ix, iy, iz);
      double b = hash3(ix + 1, iy, iz);
      double c = hash3(ix, iy + 1, iz);
      double d = hash3(ix + 1, iy + 1, iz);
      double e = hash3(ix, iy, iz + 1);
      double f = hash3(ix + 1, iy, iz + 1);
      double g = hash3(ix, iy + 1, iz + 1);
      double h = hash3(ix + 1, iy + 1, iz + 1);
      double x00 = a + (b - a) * ux;
      double x10 = c + (d - c) * ux;
      double x01 = e + (f - e) * ux;
      double x11 = g + (h - g) * ux;
      double y0 = x00 + (x10 - x00) * uy;
      double y1 = x01 + (x11 - x01) * uy;
      return y0 + (y1 - y0) * uz;
   }

   static double fbm(double x, double y, double z, int oct) {
      double sum = (double)0.0F;
      double amp = (double)0.5F;
      double norm = (double)0.0F;

      for(int i = 0; i < oct; ++i) {
         sum += noise(x, y, z) * amp;
         norm += amp;
         x = x * 2.03 + 17.1;
         y = y * 2.03 - 9.7;
         z = z * 2.03 + 3.3;
         amp *= (double)0.5F;
      }

      return sum / norm;
   }

   private static double smooth(double a, double b, double x) {
      double t = Math.max((double)0.0F, Math.min((double)1.0F, (x - a) / (b - a)));
      return t * t * ((double)3.0F - (double)2.0F * t);
   }

   private static float smooth01(float x) {
      float t = clamp(x);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float clamp(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static double clamp(double v) {
      return Math.max((double)0.0F, Math.min((double)1.0F, v));
   }

   static {
      Random r = new Random(77L);

      for(int i = 0; i < PILLAR.length; ++i) {
         PILLAR[i] = new double[]{r.nextDouble() * (double)360.0F, 1.2 + r.nextDouble() * 2.2, r.nextDouble() * 6.28, 0.6 + r.nextDouble() * 0.8};
      }

   }

   public static record Body(double az, double el, double radius, int color, int kind) {
      public static final int SUN = 0;
      public static final int MOON = 1;
      public static final int ECLIPSE = 2;
      public static final int SYNTH = 3;
   }
}
