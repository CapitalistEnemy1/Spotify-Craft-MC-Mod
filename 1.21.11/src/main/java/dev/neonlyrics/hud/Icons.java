package dev.neonlyrics.hud;

import net.minecraft.class_332;

public final class Icons {
   private static final int U = 4;
   private static class_332 G;
   private static int C;
   private static float A;

   private Icons() {
   }

   public static void draw(class_332 g, Icon icon, float cx, float cy, float size, int rgb, float a) {
      if (!(a * Gfx.alpha <= 0.02F)) {
         G = g;
         C = rgb;
         A = a;
         g.method_51448().pushMatrix();
         g.method_51448().translate(cx - size / 2.0F, cy - size / 2.0F);
         float s = size / 16.0F / 4.0F;
         g.method_51448().scale(s, s);
         switch (icon.ordinal()) {
            case 0:
               line(2.0F, 8.0F, 8.0F, 2.5F);
               line(8.0F, 2.5F, 14.0F, 8.0F);
               line(3.8F, 7.0F, 3.8F, 13.5F);
               line(12.2F, 7.0F, 12.2F, 13.5F);
               line(3.8F, 13.5F, 12.2F, 13.5F);
               break;
            case 1:
               line(6.0F, 12.0F, 6.0F, 3.2F);
               line(13.0F, 10.5F, 13.0F, 2.0F);
               line(6.0F, 3.2F, 13.0F, 2.0F, 2.2F);
               dot(4.3F, 12.3F, 2.0F);
               dot(11.3F, 10.8F, 2.0F);
               break;
            case 2:
               line(2.5F, 4.0F, 13.5F, 4.0F, 1.7F);
               line(2.5F, 8.0F, 11.0F, 8.0F, 1.7F);
               line(2.5F, 12.0F, 8.5F, 12.0F, 1.7F);
               break;
            case 3:
               ring(7.0F, 8.5F, 4.6F);
               dot(12.5F, 3.5F, 1.1F);
               dot(14.0F, 7.0F, 0.8F);
               dot(10.5F, 1.8F, 0.7F);
               break;
            case 4:
               arc(8.0F, 13.0F, 9.0F, 1.5F);
               arc(8.0F, 13.0F, 6.0F, 1.5F);
               arc(8.0F, 13.0F, 3.0F, 1.6F);
               break;
            case 5:
               box(2.0F, 3.0F, 14.0F, 11.5F);
               line(6.0F, 14.0F, 10.0F, 14.0F);
               line(8.0F, 11.5F, 8.0F, 14.0F);
               break;
            case 6:
               line(9.5F, 1.8F, 4.5F, 9.0F);
               line(4.5F, 9.0F, 11.5F, 7.0F);
               line(11.5F, 7.0F, 6.5F, 14.2F);
               break;
            case 7:
               line(4.0F, 2.0F, 12.0F, 2.0F);
               line(4.0F, 2.0F, 4.0F, 14.0F);
               line(12.0F, 2.0F, 12.0F, 14.0F);
               line(4.0F, 14.0F, 8.0F, 10.5F);
               line(12.0F, 14.0F, 8.0F, 10.5F);
               break;
            case 8:
               line(2.0F, 4.5F, 14.0F, 4.5F);
               line(2.0F, 8.0F, 14.0F, 8.0F);
               line(2.0F, 11.5F, 14.0F, 11.5F);
               dot(5.0F, 4.5F, 1.6F);
               dot(11.0F, 8.0F, 1.6F);
               dot(7.0F, 11.5F, 1.6F);
               break;
            case 9:
               tri(4.5F, 2.5F, 13.0F, 8.0F, 4.5F, 13.5F);
               break;
            case 10:
               fill(4.0F, 3.0F, 6.6F, 13.0F);
               fill(9.4F, 3.0F, 12.0F, 13.0F);
               break;
            case 11:
               tri(3.0F, 3.0F, 10.5F, 8.0F, 3.0F, 13.0F);
               fill(11.0F, 3.0F, 13.0F, 13.0F);
               break;
            case 12:
               tri(13.0F, 3.0F, 5.5F, 8.0F, 13.0F, 13.0F);
               fill(3.0F, 3.0F, 5.0F, 13.0F);
               break;
            case 13:
               line(4.0F, 4.0F, 12.0F, 12.0F, 1.7F);
               line(12.0F, 4.0F, 4.0F, 12.0F, 1.7F);
               break;
            case 14:
               line(10.0F, 3.0F, 5.0F, 8.0F, 1.8F);
               line(5.0F, 8.0F, 10.0F, 13.0F, 1.8F);
               break;
            case 15:
               line(6.0F, 3.0F, 11.0F, 8.0F, 1.8F);
               line(11.0F, 8.0F, 6.0F, 13.0F, 1.8F);
               break;
            case 16:
               line(3.0F, 8.5F, 6.5F, 12.0F, 2.0F);
               line(6.5F, 12.0F, 13.0F, 4.5F, 2.0F);
               break;
            case 17:
               arc(8.0F, 8.0F, 5.5F, 1.6F);
               line(13.5F, 8.0F, 11.6F, 6.0F, 1.6F);
               line(13.5F, 8.0F, 15.2F, 6.0F, 1.6F);
               break;
            case 18:
               line(1.5F, 11.5F, 14.5F, 11.5F, 1.8F);
               line(4.5F, 11.5F, 5.2F, 4.5F);
               line(11.5F, 11.5F, 10.8F, 4.5F);
               line(5.2F, 4.5F, 10.8F, 4.5F);
               line(4.9F, 9.0F, 11.1F, 9.0F, 1.2F);
         }

         g.method_51448().popMatrix();
      }
   }

   private static void line(float x0, float y0, float x1, float y1) {
      line(x0, y0, x1, y1, 1.5F);
   }

   private static void line(float x0, float y0, float x1, float y1, float w) {
      float dx = (x1 - x0) * 4.0F;
      float dy = (y1 - y0) * 4.0F;
      float len = (float)Math.sqrt((double)(dx * dx + dy * dy));
      int hw = Math.max(1, Math.round(w * 4.0F / 2.0F));
      G.method_51448().pushMatrix();
      G.method_51448().translate(x0 * 4.0F, y0 * 4.0F);
      G.method_51448().rotate((float)Math.atan2((double)dy, (double)dx));
      G.method_25294(-hw + 1, -hw, Math.round(len) + hw - 1, hw, Gfx.argb(C, A));
      G.method_51448().popMatrix();
   }

   private static void box(float x0, float y0, float x1, float y1) {
      line(x0, y0, x1, y0);
      line(x1, y0, x1, y1);
      line(x1, y1, x0, y1);
      line(x0, y1, x0, y0);
   }

   private static void fill(float x0, float y0, float x1, float y1) {
      Gfx.round(G, Math.round(x0 * 4.0F), Math.round(y0 * 4.0F), Math.round((x1 - x0) * 4.0F), Math.round((y1 - y0) * 4.0F), 2, C, A);
   }

   private static void tri(float ax, float ay, float bx, float by, float cx, float cy) {
      float minY = Math.min(ay, Math.min(by, cy));
      float maxY = Math.max(ay, Math.max(by, cy));
      int col = Gfx.argb(C, A);

      for(int yy = Math.round(minY * 4.0F); yy < Math.round(maxY * 4.0F); ++yy) {
         float y = ((float)yy + 0.5F) / 4.0F;
         float lo = Float.MAX_VALUE;
         float hi = -Float.MAX_VALUE;
         float[][] e = new float[][]{{ax, ay, bx, by}, {bx, by, cx, cy}, {cx, cy, ax, ay}};

         for(float[] s : e) {
            if (y >= s[1] && y <= s[3] || y >= s[3] && y <= s[1]) {
               float t = s[3] == s[1] ? 0.0F : (y - s[1]) / (s[3] - s[1]);
               float x = s[0] + (s[2] - s[0]) * t;
               lo = Math.min(lo, x);
               hi = Math.max(hi, x);
            }
         }

         if (hi > lo) {
            G.method_25294(Math.round(lo * 4.0F), yy, Math.round(hi * 4.0F), yy + 1, col);
         }
      }

   }

   private static void dot(float x, float y, float r) {
      Gfx.circle(G, x * 4.0F, y * 4.0F, r * 4.0F, C, A);
   }

   private static void ring(float x, float y, float r) {
      int n = 14;

      for(int i = 0; i < n; ++i) {
         double a0 = (double)i * Math.PI * (double)2.0F / (double)n;
         double a1 = (double)(i + 1) * Math.PI * (double)2.0F / (double)n;
         line(x + (float)Math.cos(a0) * r, y + (float)Math.sin(a0) * r, x + (float)Math.cos(a1) * r, y + (float)Math.sin(a1) * r);
      }

   }

   private static void arc(float x, float y, float r, float w) {
      int n = 8;

      for(int i = 0; i < n; ++i) {
         double a0 = 3.6128315516282616 + (double)i * Math.PI * 0.7 / (double)n;
         double a1 = 3.6128315516282616 + (double)(i + 1) * Math.PI * 0.7 / (double)n;
         line(x + (float)Math.cos(a0) * r, y + (float)Math.sin(a0) * r, x + (float)Math.cos(a1) * r, y + (float)Math.sin(a1) * r, w);
      }

   }

   public static enum Icon {
      HOME,
      LYRICS,
      TEXT,
      SKY,
      SPOTIFY,
      DISPLAY,
      PERF,
      FAV,
      SETTINGS,
      PLAY,
      PAUSE,
      NEXT,
      PREV,
      CLOSE,
      BACK,
      CHEVRON,
      CHECK,
      SYNC,
      HAT;

      // $FF: synthetic method
      private static Icon[] $values() {
         return new Icon[]{HOME, LYRICS, TEXT, SKY, SPOTIFY, DISPLAY, PERF, FAV, SETTINGS, PLAY, PAUSE, NEXT, PREV, CLOSE, BACK, CHEVRON, CHECK, SYNC, HAT};
      }
   }
}
