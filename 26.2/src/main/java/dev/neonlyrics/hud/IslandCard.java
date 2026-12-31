package dev.neonlyrics.hud;

import dev.neonlyrics.config.Config;
import dev.neonlyrics.lyrics.NowPlaying;
import dev.neonlyrics.lyrics.SpotifyClient;
import dev.neonlyrics.lyrics.Translator;
import dev.neonlyrics.util.AutoPerf;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

final class IslandCard {
   private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
   private static final int SLOT_Y = 40;
   private static long lastNs = 0L;
   private static long lastDraw = 0L;
   private static float show = 0.0F;
   private static String lyricKey = "";
   private static long lyricSince = 0L;
   private static float scroll = 0.0F;
   private static float hlX = 0.0F;
   private static float hlW = 0.0F;
   private static boolean failed = false;
   private static final float S = 0.77F;

   private IslandCard() {
   }

   static void render(GuiGraphicsExtractor var0, Minecraft var1, Config var2) {
      if (failed) {
         Island.renderIslandOld(var0, var1, var2);
      } else {
         long var3 = System.currentTimeMillis();
         NowPlaying var5 = SpotifyClient.now();
         boolean var6 = Island.note != null && var3 - Island.noteTime < 2400L;
         boolean var7 = var2.lyricsIsland && var5 != null && var5.hasTrack() && !var6;
         if (!var7) {
            Island.renderIslandOld(var0, var1, var2);
         } else {
            float var8 = Gfx.alpha;

            try {
               draw(var0, var1, var2, var5, var3);
            } catch (Throwable var13) {
               failed = true;
               System.err.println("[SpotifyCraft] player card disabled after error: " + String.valueOf(var13));
               var13.printStackTrace();
            } finally {
               Gfx.alpha = var8;
            }

         }
      }
   }

   private static float u(float var0) {
      return var0 * 0.77F;
   }

   private static void txt(GuiGraphicsExtractor var0, String var1, float var2, float var3, int var4, float var5, boolean var6) {
      if (var1 != null && !var1.isEmpty()) {
         int var7 = Math.round(var2);
         int var8 = Math.round(var3);
         if (var6) {
            Gfx.textBold(var0, var1, var7, var8, var4, var5, false);
         } else {
            Gfx.text(var0, var1, var7, var8, var4, var5, false);
         }

      }
   }

   private static float tw(String var0) {
      return (float)Gfx.w(var0);
   }

   private static void draw(GuiGraphicsExtractor var0, Minecraft var1, Config var2, NowPlaying var3, long var4) {
      long var6 = System.nanoTime();
      float var8 = Math.min(0.05F, (float)(var6 - lastNs) / 1.0E9F);
      lastNs = var6;
      if (var4 - lastDraw > 250L) {
         show = 0.0F;
      }

      lastDraw = var4;
      show += (1.0F - show) * Math.min(1.0F, var8 * 12.0F);
      if (!(show < 0.02F)) {
         int var9 = Theme.accent();
         int var10 = var0.guiWidth();
         int var11 = var10 / 2;
         int var12 = Math.max(180, Math.min(240, Math.round((float)var10 * 0.32F)));
         int var13 = Math.round(u((float)var12));
         byte var14 = 54;
         float var15 = 8.0F;
         int var16 = var11 - var13 / 2;
         int var17 = 5 - Math.round((1.0F - show) * 8.0F);
         int var18 = var17 + 9;
         Gfx.alpha = show;
         if (AutoPerf.allow(2)) {
            for(int var19 = 3; var19 >= 1; --var19) {
               Gfx.aaRound(var0, (float)(var16 - var19), (float)(var17 - var19) + 1.5F, (float)(var13 + 2 * var19), (float)(var14 + 2 * var19), var15 + (float)var19, 0, 0.05F);
            }
         }

         Gfx.aaRound(var0, (float)var16 - 0.75F, (float)var17 - 0.75F, (float)var13 + 1.5F, (float)var14 + 1.5F, var15 + 0.75F, var9, 0.5F);
         Gfx.aaRound(var0, (float)var16, (float)var17, (float)var13, (float)var14, var15, Finish.surface(726803), 0.94F);
         byte var58 = 7;
         byte var20 = 28;
         int var21 = var16 + var58;
         int var22 = var17 + 6;
         if (!Cover.drawSquare(var0, var21, var22, var20, 1.0F)) {
            Gfx.aaRound(var0, (float)var21, (float)var22, (float)var20, (float)var20, 6.0F, Gfx.lerpColor(var9, Finish.surface(726803), 0.65F), 1.0F);
            Gfx.aaCircle(var0, (float)var21 + (float)var20 / 2.0F, (float)var22 + (float)var20 / 2.0F, 5.0F, var9, 0.8F);
         }

         float var23 = (float)(var21 + var20 + var58);
         float var24 = (float)(var16 + var13 - var58);
         float var25 = Math.max(20.0F, var24 - var23);
         int var26 = Math.round(var25);
         String var27 = var3.title != null && !var3.title.isBlank() ? var3.title : "-";
         String var28 = var3.artist == null ? "" : var3.artist;
         txt(var0, Gfx.ellipsize(var27, var26), var23, (float)(var17 + 5), 16777215, 1.0F, true);
         if (!var28.isBlank()) {
            txt(var0, Gfx.ellipsize(var28, var26), var23, (float)(var17 + 16), var9, 0.95F, false);
         }

         long var29 = var3.progressNow(0);
         long var31 = var3.durationMs;
         float var33 = var31 > 0L ? Math.max(0.0F, Math.min(1.0F, (float)var29 / (float)var31)) : 0.0F;
         float var34 = (float)var17 + 26.0F;
         float var35 = 3.0F;
         Gfx.aaRound(var0, var23, var34, var25, var35, var35 / 2.0F, 16777215, 0.2F);
         Gfx.aaRound(var0, var23, var34, Math.max(var35, var25 * var33), var35, var35 / 2.0F, var9, 1.0F);
         Gfx.aaCircle(var0, var23 + var25 * var33, var34 + var35 / 2.0F, 3.4F, 16777215, 1.0F);
         float var36 = (float)(var17 + 32);
         txt(var0, fmt(var29), var23, var36, Finish.surface(8826011), 0.9F, false);
         if (var31 > 0L) {
            String var37 = "-" + fmt(Math.max(0L, var31 - var29));
            txt(var0, var37, var24 - tw(var37), var36, Finish.surface(8826011), 0.9F, false);
         }

         float var59 = (float)(var17 + 41);
         float var38 = 12.0F;
         Gfx.aaRound(var0, (float)(var16 + 5), var59, (float)(var13 - 10), var38, 5.0F, 0, 0.32F);
         long var39 = var3.progressNow(var2.lyricsOffsetMs + 120);
         int var41 = var3.lyricsState == NowPlaying.LyricsState.SYNCED && var3.playing ? var3.lineIndex(var39) : -1;
         NowPlaying.Line var42 = var41 >= 0 ? (NowPlaying.Line)var3.lines.get(var41) : null;
         boolean var43 = var42 != null && !var42.text().isBlank() && var39 <= var3.lineEnd(var41) + 400L;
         if (var43) {
            String var44 = var3.trackId + "#" + var41;
            if (!var44.equals(lyricKey)) {
               lyricKey = var44;
               lyricSince = var4;
               scroll = 0.0F;
               hlX = 0.0F;
               hlW = 0.0F;
            }

            float var45 = Anim.outCubic(Anim.since(lyricSince, 380L));
            drawLyric(var0, var42, var3, var41, var39, (float)(var16 + 8), var59, (float)(var13 - 16), var38, var9, var8, var45);
         } else {
            lyricKey = "";
            float var60 = var59 + var38 / 2.0F;
            float var64 = var60 - 4.0F;
            if (!var3.playing) {
               String var46 = "Paused";
               txt(var0, var46, (float)var11 - tw(var46) / 2.0F, var64, Finish.surface(8826011), 0.9F, false);
            } else if (var3.lyricsState != NowPlaying.LyricsState.NOT_FOUND && var3.lyricsState != NowPlaying.LyricsState.NONE) {
               for(int var68 = 0; var68 < 3; ++var68) {
                  float var47 = 0.5F + 0.5F * (float)Math.sin((double)var4 / (double)300.0F - (double)var68 * 0.9);
                  Gfx.aaCircle(var0, (float)var11 + (float)(var68 - 1) * 7.0F, var60, 1.7F, var9, 0.3F + 0.6F * var47);
               }
            } else {
               String var67 = "No synced lyrics";
               txt(var0, var67, (float)var11 - tw(var67) / 2.0F, var64, Finish.surface(8826011), 0.75F, false);
            }
         }

         Gfx.alpha = show;
         if (var43 && var2.translate) {
            String var61 = Translator.get(var42.text());

            for(int var65 = 1; var65 <= 2; ++var65) {
               if (var41 + var65 < var3.lines.size()) {
                  Translator.prefetch(((NowPlaying.Line)var3.lines.get(var41 + var65)).text());
               }
            }

            if (var61 != null) {
               var0.pose().pushMatrix();

               try {
                  var0.pose().translate((float)Math.round((float)var11), (float)Math.round((float)(var17 + var14 + 4)));
                  var0.pose().scale(0.85F, 0.85F);
                  Gfx.center(var0, Gfx.ellipsize(var61, Math.round((float)var13 / 0.85F)), 0, 0, Finish.surface(13035221), 0.9F, true);
               } finally {
                  var0.pose().popMatrix();
               }
            }
         }

         Gfx.alpha = show;
         if (var2.showClock) {
            String var62 = LocalTime.now().format(HM);
            Gfx.textBold(var0, var62, var16 - 10 - Gfx.w(var62, Gfx.BOLD), var18 - 4, 16777215, 0.95F, true);
         }

         int var63 = var16 + var13 + 10;
         if (var2.showPing && var1.getConnection() != null) {
            ClientPacketListener var66 = var1.getConnection();
            UUID var69 = var1.player == null ? null : var1.player.getUUID();
            PlayerInfo var70 = var69 == null ? null : var66.getPlayerInfo(var69);
            int var48 = var70 == null ? 0 : var70.getLatency();
            int var49 = var48 <= 0 ? 0 : (var48 < 60 ? 4 : (var48 < 120 ? 3 : (var48 < 250 ? 2 : 1)));
            float[] var50 = new float[9];
            float[] var51 = new float[9];

            for(int var52 = 0; var52 < 9; ++var52) {
               double var53 = Math.PI + (double)var52 * Math.PI / (double)8.0F;
               var50[var52] = (float)var63 + 3.5F + (float)Math.cos(var53) * 3.0F;
               var51[var52] = (float)var18 + 0.5F + (float)Math.sin(var53) * 3.0F;
            }

            Gfx.aaStroke(var0, var50, var51, 1.1F, Finish.surface(8826011), 0.9F);
            String var71 = Integer.toString(var48);
            Gfx.textBold(var0, var71, var63 + 9, var18 - 4, 16777215, 0.95F, true);
            int var72 = var63 + 9 + Gfx.w(var71, Gfx.BOLD) + 5;

            for(int var54 = 0; var54 < 4; ++var54) {
               int var55 = 2 + var54 * 2;
               Gfx.aaRound(var0, (float)(var72 + var54 * 3), (float)(var18 + 4 - var55), 2.0F, (float)var55, 1.0F, 16777215, var54 < var49 ? 0.95F : 0.22F);
            }

            var63 = var72 + 16;
         }

         if (var2.showFps) {
            Gfx.text(var0, var1.getFps() + " fps", var63, var18 - 4, Finish.surface(8826011), 0.85F, true);
         }

      }
   }

   private static void drawLyric(GuiGraphicsExtractor var0, NowPlaying.Line var1, NowPlaying var2, int var3, long var4, float var6, float var7, float var8, float var9, int var10, float var11, float var12) {
      String[] var13 = var1.words();
      if (var13 != null && var13.length != 0) {
         float var14 = var2.wordPosition(var3, var4);
         int var15 = (int)Math.floor((double)var14);
         float var16 = (float)Gfx.w(" ");
         float[] var17 = new float[var13.length];
         float[] var18 = new float[var13.length];
         float var19 = 0.0F;

         for(int var20 = 0; var20 < var13.length; ++var20) {
            var17[var20] = var19;
            var18[var20] = (float)Gfx.w(var13[var20]);
            var19 += var18[var20] + var16;
         }

         float var35 = var19 - var16;
         int var21 = Math.max(0, Math.min(var13.length - 1, var15 - 1));
         int var22 = Math.max(0, Math.min(var13.length - 1, var15));
         float var23 = var15 >= 0 ? var17[var21] : 0.0F;
         float var24 = var15 >= 0 ? var17[var22] + var18[var22] - var17[var21] : 0.0F;
         float var25 = 0.0F;
         if (var35 > var8) {
            var25 = Math.max(0.0F, Math.min(var35 - var8, var17[var22] + var18[var22] / 2.0F - var8 * 0.55F));
         }

         float var26 = 1.0F - (float)Math.exp((double)(-var11 * 14.0F));
         scroll += (var25 - scroll) * var26;
         hlX += (var23 - hlX) * var26;
         hlW += (var24 - hlW) * var26;
         float var27 = var6 - scroll;
         if (var35 <= var8) {
            var27 += (var8 - var35) / 2.0F;
         }

         float var28 = var7 + 1.0F;
         float var29 = var28 + 2.0F;
         Gfx.alpha = show * var12;
         var0.enableScissor(Math.round(var6 - 2.0F), Math.round(var7), Math.round(var6 + var8 + 2.0F), Math.round(var7 + var9));

         try {
            if (var15 >= 0 && var15 < var13.length) {
               Gfx.aaRound(var0, var27 + hlX - 3.0F, var28, hlW + 6.0F, 10.0F, 3.0F, var10, 0.85F);
            }

            for(int var30 = 0; var30 < var13.length; ++var30) {
               boolean var31 = var30 <= var15;
               txt(var0, var13[var30], var27 + var17[var30], var29, 16777215, var31 ? 1.0F : 0.42F, false);
            }
         } finally {
            var0.disableScissor();
         }

         Gfx.alpha = show;
      }
   }

   private static String fmt(long var0) {
      long var2 = Math.max(0L, var0) / 1000L;
      return var2 / 60L + ":" + (var2 % 60L < 10L ? "0" : "") + var2 % 60L;
   }
}
