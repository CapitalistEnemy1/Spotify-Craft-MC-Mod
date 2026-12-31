package dev.neonlyrics.hud;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.gui.LyricsScreen;
import dev.neonlyrics.lyrics.NowPlaying;
import dev.neonlyrics.lyrics.SpotifyClient;
import dev.neonlyrics.lyrics.Translator;
import dev.neonlyrics.util.AutoPerf;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class Island {
   private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
   private static final Spring W = new Spring(60.0F, 170.0F, 19.0F);
   private static final Spring H = new Spring(14.0F, 170.0F, 19.0F);
   private static final Spring HL_X = new Spring(0.0F, 260.0F, 30.0F);
   private static final Spring HL_W = new Spring(0.0F, 260.0F, 30.0F);
   private static final Spring SCROLL = new Spring(0.0F, 90.0F, 18.0F);
   private static final Spring SHOW = new Spring(0.0F, 120.0F, 20.0F);
   static String note = null;
   private static boolean noteOk = true;
   static long noteTime = 0L;
   private static String curKey = "";
   private static long switchTime = 0L;
   private static Kind prevKind;
   private static String prevText;
   private static Kind curKind;
   private static String curText;
   private static long lastNanos;

   private Island() {
   }

   public static void notify(String text, boolean ok) {
      note = text;
      noteOk = ok;
      noteTime = System.currentTimeMillis();
   }

   public static boolean screenOpen(Minecraft mc) { return mc.gui.screen() != null; }
   static boolean hidden(Minecraft mc) { return mc.gui.hud.isHidden(); }

   public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
      {
         Minecraft mc = Minecraft.getInstance();
         Config c = NeonLyrics.cfg();
         if (!mc.gui.hud.isHidden() && mc.player != null) {
            var members=dev.neonlyrics.gui.PartyPanel.roster();
            for(int index=0;index<members.size();index++){
               int x=6+20*(index%4), y=6+20*(index/4);
               Gfx.aaRound(g,x-2,y-2,20,20,3,0x06100f,.87f);
               Gfx.aaRound(g,x-1,y-1,18,18,2,index==0?Theme.accent():0x96acaa,.96f);
               int[] pixels=dev.neonlyrics.gui.PartyPanel.pixels(members.get(index));
               for(int k=0;k<64;k++)Gfx.rect(g,x+k%8*2,y+k/8*2,2,2,pixels[k],1f);
            }
         }
         if (!mc.gui.hud.isHidden() && mc.player != null && c.islandEnabled) {
            if (!(mc.gui.screen() instanceof LyricsScreen)) {
               AutoPerf.begin();

               try {
                  int room = Math.max(0, g.guiWidth() - (c.islandBig ? 436 : 320));
                  int height = Math.max(0, g.guiHeight() - (c.islandBig ? 56 : 92));
                  g.pose().pushMatrix();
                  try {
                     g.pose().translate(Math.round((c.barX - 0.5F)*room), Math.round(c.barY*height));
                     renderIsland(g, mc, c);
                  } finally { g.pose().popMatrix(); }
               } finally {
                  AutoPerf.end();
               }

            }
         }
      }
   }

   static void renderIslandOld(GuiGraphicsExtractor g, Minecraft mc, Config c) {
      long nowNs = System.nanoTime();
      float dt = Math.min(0.05F, (float)(nowNs - lastNanos) / 1.0E9F);
      lastNanos = nowNs;
      long now = System.currentTimeMillis();
      int sw = g.guiWidth();
      int cx = sw / 2;
      int top = 5;
      float old = Gfx.alpha;
      Gfx.alpha = 1.0F;
      int acc = Theme.accent();
      boolean noteActive = note != null && now - noteTime < 2400L;
      NowPlaying np = SpotifyClient.now();
      boolean hasSong = c.lyricsIsland && np.hasTrack();
      long prog = np.progressNow(c.lyricsOffsetMs + 120);
      int li = hasSong && np.lyricsState == NowPlaying.LyricsState.SYNCED && np.playing ? np.lineIndex(prog) : -1;
      NowPlaying.Line line = li >= 0 ? (NowPlaying.Line)np.lines.get(li) : null;
      boolean hasLine = line != null && !line.text().isBlank() && prog <= np.lineEnd(li) + 400L;
      Kind kind;
      String text;
      String key;
      if (noteActive) {
         kind = Island.Kind.NOTE;
         text = note;
         key = "n" + noteTime;
      } else if (hasLine) {
         kind = Island.Kind.LYRIC;
         text = line.text();
         key = "l" + np.trackId + li;
      } else if (hasSong) {
         kind = Island.Kind.SONG;
         String var10000 = np.title;
         text = var10000 + (np.artist.isBlank() ? "" : "  ·  " + np.artist);
         key = "s" + np.trackId;
      } else {
         kind = Island.Kind.IDLE;
         text = "";
         key = "i";
      }

      if (!key.equals(curKey)) {
         prevKind = curKind;
         prevText = curText;
         curKey = key;
         curKind = kind;
         curText = text;
         switchTime = now;
         if (kind == Island.Kind.LYRIC) {
            SCROLL.snap(0.0F);
            HL_X.snap(0.0F);
            HL_W.snap(0.0F);
         }
      }

      int musicW = (int)Math.max(200.0F, Math.min(300.0F, (float)sw * 0.42F));
      float targetW;
      float targetH;
      switch (kind.ordinal()) {
         case 1:
            targetW = (float)Math.min(musicW, Gfx.w(text) + 40);
            targetH = 18.0F;
            break;
         case 2:
         case 3:
            targetW = (float)Math.max(110, Math.min(musicW, Gfx.w(text) + 58));
            targetH = 18.0F;
            break;
         default:
            targetW = 40.0F;
            targetH = 14.0F;
      }

      boolean idleHidden = kind == Island.Kind.IDLE && !c.showClock && !c.showPing;
      float show = SHOW.update(idleHidden ? 0.0F : 1.0F, dt);
      float w = W.update(targetW, dt);
      float h = H.update(targetH, dt);
      if (show < 0.02F) {
         Gfx.alpha = old;
      } else {
         int pw = Math.max(12, Math.round(w));
         int ph = Math.max(8, Math.round(h));
         int px = cx - pw / 2;
         int r = ph / 2;
         int midY = top + ph / 2;
         Gfx.alpha = show;
         if (c.showClock) {
            String t = LocalTime.now().format(HM);
            Gfx.textBold(g, t, px - 10 - Gfx.w(t, Gfx.BOLD), midY - 4, 16777215, 0.95F, true);
         }

         int rx = px + pw + 10;
         if (c.showPing && mc.getConnection() != null) {
            PlayerInfo pi = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            int ping = pi == null ? 0 : pi.getLatency();
            int bars = ping <= 0 ? 0 : (ping < 60 ? 4 : (ping < 120 ? 3 : (ping < 250 ? 2 : 1)));
            float[] ax = new float[9];
            float[] ay = new float[9];

            for(int i = 0; i < 9; ++i) {
               double an = Math.PI + (double)i * Math.PI / (double)8.0F;
               ax[i] = (float)rx + 3.5F + (float)Math.cos(an) * 3.0F;
               ay[i] = (float)midY + 0.5F + (float)Math.sin(an) * 3.0F;
            }

            Gfx.aaStroke(g, ax, ay, 1.1F, Finish.surface(8826011), 0.9F);
            String ps = Integer.toString(ping);
            Gfx.textBold(g, ps, rx + 9, midY - 4, 16777215, 0.95F, true);
            int bx = rx + 9 + Gfx.w(ps, Gfx.BOLD) + 5;

            for(int i = 0; i < 4; ++i) {
               int bh = 2 + i * 2;
               Gfx.aaRound(g, (float)(bx + i * 3), (float)(midY + 4 - bh), 2.0F, (float)bh, 1.0F, 16777215, i < bars ? 0.95F : 0.22F);
            }

            rx = bx + 16;
         }

         if (c.showFps) {
            Gfx.text(g, mc.getFps() + " fps", rx, midY - 4, Finish.surface(8826011), 0.85F, true);
         }

         float fx = (float)cx - w / 2.0F;
         float fh = h;
         float fr = h / 2.0F;
         if (AutoPerf.allow(2)) {
            for(int k = 3; k >= 1; --k) {
               Gfx.aaRound(g, fx - (float)k, (float)(top - k) + 1.5F, w + (float)(k * 2), fh + (float)(k * 2), fr + (float)k, 0, 0.05F);
            }
         }

         Gfx.aaRound(g, fx - 0.75F, (float)top - 0.75F, w + 1.5F, fh + 1.5F, fr + 0.75F, Finish.surface(5229464), 0.38F);
         Gfx.aaRound(g, fx, (float)top, w, fh, fr, Finish.surface(726803), 0.94F);
         g.enableScissor(px + 2, top, px + pw - 2, top + ph);
         float e = Anim.outCubic(Anim.since(switchTime, 380L));
         if (e < 1.0F && prevKind != Island.Kind.IDLE && !prevText.isEmpty()) {
            float oa = show * (1.0F - e);
            Gfx.alpha = oa * 0.5F;
            drawSimple(g, prevKind, prevText, px - Math.round(e * 3.0F), top, pw, ph, acc, np, now, false);
            drawSimple(g, prevKind, prevText, px + Math.round(e * 3.0F), top, pw, ph, acc, np, now, false);
         }

         Gfx.alpha = show * e;
         switch (kind.ordinal()) {
            case 0:
               float br = 0.5F + 0.5F * (float)Math.sin((double)now / (double)900.0F);
               Gfx.aaCircle(g, (float)cx, (float)top + h / 2.0F, 2.2F, acc, 0.55F + 0.35F * br);
               break;
            case 3:
               drawLyric(g, line, np, li, prog, px, top, pw, ph, acc, dt, e);
               break;
            default:
               drawSimple(g, kind, text, px, top, pw, ph, acc, np, now, true);
         }

         g.disableScissor();
         if (kind == Island.Kind.LYRIC && c.translate) {
            String tr = Translator.get(line.text());

            for(int k2 = 1; k2 <= 2 && li + k2 < np.lines.size(); ++k2) {
               Translator.prefetch(((NowPlaying.Line)np.lines.get(li + k2)).text());
            }

            if (tr != null) {
               Gfx.alpha = show * e;
               g.pose().pushMatrix();
               g.pose().translate((float)cx, (float)(top + ph + 4));
               g.pose().scale(0.85F, 0.85F);
               Gfx.center(g, Gfx.ellipsize(tr, Math.round((float)pw / 0.85F)), 0, 0, Finish.surface(13035221), 0.9F, true);
               g.pose().popMatrix();
            }
         }

         Gfx.alpha = old;
      }
   }

   private static void cover(GuiGraphicsExtractor g, int cx, int cy, int acc, boolean playing, long now) {
      if (!Cover.draw(g, cx - 6, cy - 6, 12, 1.0F)) {
         Gfx.aaCircle(g, (float)cx, (float)cy, 6.0F, Gfx.lerpColor(acc, Finish.surface(2050616), 0.35F), 1.0F);
         Gfx.aaCircle(g, (float)cx, (float)cy, 4.6F, Gfx.lerpColor(acc, 16777215, 0.25F), 0.9F);
         double an = playing ? (double)now / (double)450.0F : 0.8;
         Gfx.aaCircle(g, (float)((double)cx + Math.cos(an) * (double)3.0F), (float)((double)cy + Math.sin(an) * (double)3.0F), 1.1F, 16777215, 0.75F);
         Gfx.aaCircle(g, (float)cx, (float)cy, 1.4F, Finish.surface(726803), 1.0F);
      }
   }

   private static void drawSimple(GuiGraphicsExtractor g, Kind kind, String text, int px, int top, int pw, int ph, int acc, NowPlaying np, long now, boolean live) {
      int midY = top + ph / 2;
      int ty = midY - 4;
      if (kind == Island.Kind.NOTE) {
         int col = noteOk ? Finish.surface(6022299) : 16735354;
         float pop = live ? Anim.outBack(Anim.since(noteTime, 380L)) : 1.0F;
         float ccx = (float)(px + 11);
         float ccy = (float)top + (float)ph / 2.0F;
         Gfx.aaCircle(g, ccx, ccy, 5.0F * pop, col, 1.0F);
         if (noteOk) {
            Gfx.aaStroke(g, new float[]{ccx - 2.3F, ccx - 0.6F, ccx + 2.4F}, new float[]{ccy + 0.1F, ccy + 1.8F, ccy - 1.8F}, 1.3F * pop, 16777215, 1.0F);
         } else {
            Gfx.aaRound(g, ccx - 2.5F, ccy - 0.7F, 5.0F, 1.4F, 0.7F, 16777215, 1.0F);
         }

         Gfx.text(g, Gfx.ellipsize(text, pw - 30), px + 21, ty, 16777215, 1.0F, false);
      } else if (kind == Island.Kind.SONG || kind == Island.Kind.LYRIC) {
         cover(g, px + 11, midY, acc, np.playing, now);
         equalizer(g, px + pw - 20, midY, acc, np.playing, now);
         Gfx.text(g, Gfx.ellipsize(text, pw - 50), px + 22, ty, 16777215, kind == Island.Kind.SONG ? 0.95F : 0.45F, false);
      }

   }

   private static void equalizer(GuiGraphicsExtractor g, int x, int cy, int acc, boolean playing, long now) {
      if (!AutoPerf.allow(4)) {
         playing = false;
      }

      double t = (double)now / (double)1000.0F;
      NowPlaying np = SpotifyClient.now();
      float beat = np.beatPulse(np.progressNow(NeonLyrics.cfg().lyricsOffsetMs));

      for(int i = 0; i < 4; ++i) {
         float hh = playing ? (float)((double)3.0F + (double)3.5F * Math.abs(Math.sin(t * (2.6 + (double)i * 1.1) + (double)i * 1.7)) + (double)3.5F * (double)beat * (i % 2 == 0 ? (double)1.0F : 0.7)) : 2.5F;
         int bh = Math.round(hh);
         Gfx.aaRound(g, (float)(x + i * 3), (float)cy - hh / 2.0F, 2.0F, hh, 1.0F, acc, 0.95F);
      }

   }

   private static void drawLyric(GuiGraphicsExtractor g, NowPlaying.Line line, NowPlaying np, int li, long prog, int px, int top, int pw, int ph, int acc, float dt, float in) {
      long now = System.currentTimeMillis();
      int midY = top + ph / 2;
      cover(g, px + 11, midY, acc, np.playing, now);
      equalizer(g, px + pw - 20, midY, acc, np.playing, now);
      int tx = px + 22;
      int tw = pw - 22 - 26;
      String[] words = line.words();
      float wp = np.wordPosition(li, prog);
      int cw = (int)Math.floor((double)wp);
      int space = Gfx.w(" ");
      int[] wx = new int[words.length];
      int[] ww = new int[words.length];
      int x = 0;

      for(int i = 0; i < words.length; ++i) {
         wx[i] = x;
         ww[i] = Gfx.w(words[i]);
         x += ww[i] + space;
      }

      int full = x - space;
      int a0 = Math.max(0, Math.min(words.length - 1, cw - 1));
      int a1 = Math.max(0, Math.min(words.length - 1, cw));
      int curX = cw >= 0 ? wx[a0] : 0;
      int curW = cw >= 0 ? wx[a1] + ww[a1] - wx[a0] : 0;
      float sx = full > tw ? Math.max(0.0F, Math.min((float)(full - tw), (float)wx[a1] + (float)ww[a1] / 2.0F - (float)tw * 0.55F)) : 0.0F;
      float scroll = SCROLL.update(sx, dt);
      float hx = HL_X.update((float)curX, dt);
      float hw = HL_W.update((float)curW, dt);
      int base = tx - Math.round(scroll);
      int ty = midY - 4;
      g.enableScissor(tx - 2, top, tx + tw + 2, top + ph);
      if (cw >= 0 && cw < words.length) {
         Gfx.aaRound(g, (float)base + hx - 3.0F, (float)(top + 3), hw + 6.0F, (float)(ph - 6), 3.5F, acc, 0.85F);
      }

      for(int i = 0; i < words.length; ++i) {
         boolean sung = i <= cw;
         Gfx.text(g, words[i], base + wx[i], ty, 16777215, sung ? 1.0F : 0.42F, false);
      }

      g.disableScissor();
   }

   static {
      prevKind = Island.Kind.IDLE;
      prevText = "";
      curKind = Island.Kind.IDLE;
      curText = "";
      lastNanos = System.nanoTime();
   }

   private static void renderIsland(GuiGraphicsExtractor var0, Minecraft var1, Config var2) {
      if (var2.islandBig) renderIslandOld(var0, var1, var2);
      else IslandCard.render(var0, var1, var2);
   }

   private static final class Spring {
      float x;
      float v;
      final float k;
      final float d;

      Spring(float x, float stiffness, float damping) {
         this.x = x;
         this.k = stiffness;
         this.d = damping;
      }

      float update(float target, float dt) {
         int steps = Math.max(1, (int)Math.ceil((double)(dt / 0.008F)));
         float h = dt / (float)steps;

         for(int i = 0; i < steps; ++i) {
            float a = this.k * (target - this.x) - this.d * this.v;
            this.v += a * h;
            this.x += this.v * h;
         }

         return this.x;
      }

      void snap(float t) {
         this.x = t;
         this.v = 0.0F;
      }
   }

   private static enum Kind {
      IDLE,
      NOTE,
      SONG,
      LYRIC;

      // $FF: synthetic method
      private static Kind[] $values() {
         return new Kind[]{IDLE, NOTE, SONG, LYRIC};
      }
   }
}
