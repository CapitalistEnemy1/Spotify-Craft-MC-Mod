package dev.neonlyrics.hud;

import dev.neonlyrics.NeonLyrics;

public final class Theme {
   public static final int BG = 528910;
   public static final int PANEL = 924181;
   public static final int CARD = 1319965;
   public static final int CARD_HI = 1980974;
   public static final int LINE = 3036742;
   public static final int TEXT = 14939884;
   public static final int MUTED = 8826011;
   public static final int GREEN = 6022299;
   public static final int RED = 16735354;
   public static final int GOLD = 16762460;
   public static final int[] ACCENTS = new int[]{6085030, 16740036, 8162559, 6022336, 16762460, 16747084};
   public static final String[] ACCENT_NAMES = new String[]{"Green", "Pink", "Indigo", "Mint", "Gold", "Orange"};

   private Theme() {
   }

   public static int accent() {
      if (NeonLyrics.cfg().palette == 1) return 0xffce60;
      if (NeonLyrics.cfg().palette == 2) return 0x66edff;
      if (NeonLyrics.cfg().palette == 4) return 0xafdaff;
      if (NeonLyrics.cfg().palette == 3) return 0xffda89;
      return NeonLyrics.cfg().rgbAccent ? Gfx.hsv((float)(System.currentTimeMillis() % 6000L) / 6000.0F, 0.75F, 1.0F) : ACCENTS[Math.floorMod(NeonLyrics.cfg().accent, ACCENTS.length)];
   }

   public static int accent2() {
      if (NeonLyrics.cfg().palette != 0) return Finish.secondary();
      return NeonLyrics.cfg().rgbAccent ? Gfx.hsv((float)((System.currentTimeMillis() + 2000L) % 6000L) / 6000.0F, 0.75F, 1.0F) : ACCENTS[Math.floorMod(NeonLyrics.cfg().accent + 1, ACCENTS.length)];
   }
}
