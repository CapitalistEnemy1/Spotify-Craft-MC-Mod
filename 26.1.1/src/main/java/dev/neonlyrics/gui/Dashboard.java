package dev.neonlyrics.gui;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.hud.Cover;
import dev.neonlyrics.hud.Gfx;
import dev.neonlyrics.hud.Icons;
import dev.neonlyrics.hud.Theme;
import dev.neonlyrics.lyrics.NowPlaying;
import dev.neonlyrics.lyrics.SpotifyClient;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class Dashboard {
   static final int TEXT = 15269875;
   static final int MUTED = 11387834;
   static final int BG = 264201;
   static final int CARD = 1253404;
   static final String[] tabs = new String[]{"Sky", "Lyrics", "Style", "Spotify", "Display", "Menu", "Performance", "Radio", "Home"};
   static final String[] hints = new String[]{"World and sky", "Timing and text", "Hats and effects", "Connect and play", "HUD and top bar", "Layout and colours", "Quality and FPS", "Stations and saved", "Dashboard"};
   static final Icons.Icon[] icons;
   static final int[] order;
   static final int[] quick;
   static final Map<LyricsScreen, Dashboard> states;
   boolean home = true;
   boolean typing;
   String query = "";
   int accent;
   GuiGraphicsExtractor g;
   static final Identifier VINYL;
   static final Identifier TILE;
   static final Identifier PLAYER;
   static final Identifier SEARCH;
   static final Identifier SHELL;
   static final Identifier PROFILE;
   static final Identifier ACTIVE;
   static final Identifier SILK;
   static final Identifier OAK;
   static final Identifier PINE;
   static final Identifier RIBBON;
   static final int[] advance;
   static final int[][] trees;
   private double phase;
   private int backdropFrame;
   private int baseX;
   private int baseY;
   private int backWidth;
   private int backHeight;
   final float[] fades = new float[48];
   float speed;

   static Dashboard state(LyricsScreen var0) {
      return (Dashboard)states.computeIfAbsent(var0, (var0x) -> new Dashboard());
   }

   static boolean modern() {
      return !NeonLyrics.cfg().classicMenu;
   }

   static void blur(LyricsScreen var0) {
      state(var0).typing = false;
   }

   static void detail(LyricsScreen var0) {
      Dashboard var1 = state(var0);
      var1.home = false;
      var1.typing = false;
      var1.query = "";
   }

   static void select(LyricsScreen var0, boolean var1) {
      NeonLyrics.cfg().classicMenu = var1;
      NeonLyrics.saveConfig();
      state(var0).open(var0, 8);
   }

   static void choice(LyricsScreen var0) {
      var0.gStart("Interface", (String)null);
      var0.segRow("dashboard", "Layout", (String)null, new String[]{"Classic", "Green"}, modern() ? 1 : 0, (var1) -> select(var0, var1 == 0));
      var0.gEnd();
      SettingsIO.rows(var0);
   }

   static void sync(LyricsScreen var0) {
      Config var1 = NeonLyrics.cfg();
      var0.gStart("Fine timing", (String)null);
      var0.pickerRow("fineTune", "Lyric offset", "25 ms steps", var1.lyricsOffsetMs + " ms", -1, () -> var1.lyricsOffsetMs = Math.max(-5000, var1.lyricsOffsetMs - 25), () -> var1.lyricsOffsetMs = Math.min(5000, var1.lyricsOffsetMs + 25));
      if (var1.lyricsOffsetMs != 0) {
         var0.linkRow("Reset timing", (String)null, () -> {
            var1.lyricsOffsetMs = 0;
            NeonLyrics.saveConfig();
         });
      }

      var0.gEnd();
   }

   void open(LyricsScreen var1, int var2) {
      RadioPanel.blur(var1);
      var1.setFocused((GuiEventListener)null);
      this.query = "";
      this.typing = false;
      var1.scroll = var1.scrollTarget = 0.0F;
      this.home = var2 == 8;
      if (!this.home) {
         var1.openTab(var2);
      }

   }

   boolean matches(int var1) {
      String var10000 = tabs[var1];
      return (var10000 + " " + hints[var1]).toLowerCase(Locale.ROOT).contains(this.query.toLowerCase(Locale.ROOT));
   }

   static boolean keyPressed(LyricsScreen var0, KeyEvent var1) {
      if (!modern()) {
         return false;
      } else {
         Dashboard var2 = state(var0);
         if (!var2.typing) {
            return false;
         } else {
            switch (var1.key()) {
               case 256:
                  var2.query = "";
                  var2.typing = false;
                  break;
               case 257:
               case 335:
                  for(int var6 : order) {
                     if (var2.matches(var6)) {
                        var2.open(var0, var6);
                        return true;
                     }
                  }
                  break;
               case 259:
                  if (!var2.query.isEmpty()) {
                     var2.query = var2.query.substring(0, var2.query.offsetByCodePoints(var2.query.length(), -1));
                  }
            }

            return true;
         }
      }
   }

   static boolean charTyped(LyricsScreen var0, CharacterEvent var1) {
      if (!modern()) {
         return false;
      } else {
         Dashboard var2 = state(var0);
         if (!var2.typing) {
            return false;
         } else {
            if (var1.isAllowedChatCharacter() && var2.query.length() < 26) {
               String var10001 = var2.query;
               var2.query = var10001 + var1.codepointAsString();
            }

            return true;
         }
      }
   }

   static boolean draw(LyricsScreen var0, float var1) {
      if (!modern()) {
         return false;
      } else {
         Dashboard var2 = state(var0);
         var2.g = var0.gfx;
         var2.accent = Theme.accent();

         try {
            var2.render(var0, var1);
         } finally {
            var2.g = null;
         }

         return true;
      }
   }

   void box(int var1, int var2, int var3, int var4, int var5, int var6) {
      Gfx.aaRound(this.g, (float)var1, (float)var2, (float)var3, (float)var4, (float)var5, var6, 1.0F);
   }

   static Identifier asset(String var0) {
      return Identifier.fromNamespaceAndPath("neonlyrics", "textures/gui/" + var0 + ".png");
   }

   void glass(Identifier var1, int var2, int var3, int var4, int var5) {
      this.g.blit(RenderPipelines.GUI_TEXTURED, var1, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5);
   }

   void card(int var1, int var2, int var3, int var4, boolean var5) {
      if (var5) {
         Gfx.aaRound(this.g, (float)(var1 - 1), (float)(var2 - 1), (float)(var3 + 2), (float)(var4 + 2), 10.0F, this.accent, 0.85F);
      }

      this.glass(var4 > var3 ? PLAYER : (var3 > 6 * var4 ? SEARCH : TILE), var1, var2, var3, var4);
      this.reflection(var1, var2, var3, var4);
   }

   int widthOf(String var1) {
      int var2 = 0;

      for(int var3 = 0; var3 < var1.length(); ++var3) {
         int var4 = var1.charAt(var3) - 32;
         if (var4 < 0 || var4 >= advance.length) {
            return Gfx.w(var1);
         }

         var2 += advance[var4];
      }

      return (var2 + 4) / 8;
   }

   void text(String var1, int var2, int var3, int var4) {
      for(int var5 = 0; var5 < var1.length(); ++var5) {
         if (var1.charAt(var5) < ' ' || var1.charAt(var5) > '~') {
            Gfx.text(this.g, var1, var2, var3, var4, 1.0F, false);
            return;
         }
      }

      int var9 = 0;
      int var6 = Gfx.argb(var4, 1.0F);
      this.g.pose().pushMatrix();
      this.g.pose().translate((float)var2 - 1.0F, (float)var3 - 1.5F);
      this.g.pose().scale(0.125F, 0.125F);

      for(int var7 = 0; var7 < var1.length(); ++var7) {
         int var8 = var1.charAt(var7) - 32;
         if (var8 != 0) {
            this.g.blit(RenderPipelines.GUI_TEXTURED, SILK, var9, 0, (float)(var8 % 16) * 96.0F, (float)(var8 / 16) * 96.0F, 96, 96, 1536, 576, var6);
         }

         var9 += advance[var8];
      }

      this.g.pose().popMatrix();
   }

   void center(String var1, int var2, int var3, int var4) {
      this.text(var1, var2 - this.widthOf(var1) / 2, var3, var4);
   }

   private void ribbon(int var1, int var2, int var3, int var4, int var5, float var6) {
      this.g.blit(RenderPipelines.GUI_TEXTURED, RIBBON, var2, var3, (float)(var1 % 8) * 512.0F, (float)(var1 / 8) * 112.0F, var4, var5, 512, 112, 4096, 2016, Gfx.argb(16777215, var6));
   }

   private void reflection(int var1, int var2, int var3, int var4) {
      int var5 = Math.max(var1 + 5, this.baseX);
      int var6 = Math.max(var2 + 5, this.baseY);
      int var7 = Math.min(var1 + var3 - 5, this.baseX + this.backWidth);
      int var8 = Math.min(var2 + var4 - 5, this.baseY + this.backHeight);
      if (var7 > var5 && var8 > var6) {
         float var9 = 512.0F * (float)(var5 - this.baseX) / (float)this.backWidth;
         float var10 = 112.0F * (float)(var6 - this.baseY) / (float)this.backHeight;
         this.g.blit(RenderPipelines.GUI_TEXTURED, RIBBON, var5, var6, (float)(this.backdropFrame % 8 * 512) + var9, (float)(this.backdropFrame / 8 * 112) + var10, var7 - var5, var8 - var6, Math.max(1, Math.round(512.0F * (float)(var7 - var5) / (float)this.backWidth)), Math.max(1, Math.round(112.0F * (float)(var8 - var6) / (float)this.backHeight)), 4096, 2016, Gfx.argb(16777215, 0.13F));
      }
   }

   void landscape(int var1, int var2, int var3, int var4) {
      this.glass(VINYL, var1, var2, var3, var4);
      this.g.pose().pushMatrix();
      this.g.pose().translate((float)var1, (float)var2);
      this.g.pose().scale((float)var3 / 1600.0F, (float)var4 / 560.0F);

      for(int var5 = 0; var5 < trees.length; ++var5) {
         int[] var6 = trees[var5];
         int var7 = var6[2];
         int var8 = var7 * 3 / 4;
         this.g.pose().pushMatrix();
         this.g.pose().translate((float)var6[0], (float)var6[1]);
         this.g.pose().rotate((float)(0.052 * Math.sin((Math.PI * 2D) * ((double)var6[0] / (double)1600.0F - this.phase))));
         this.glass(var5 % 2 == 0 ? OAK : PINE, -var8 / 2, -var7, var8, var7);
         this.g.pose().popMatrix();
      }

      this.ribbon((int)(this.phase * (double)144.0F), 4, 320, 1592, 244, 0.89F);
      this.g.pose().popMatrix();
   }

   void icon(Icons.Icon var1, int var2, int var3, int var4, int var5) {
      Icons.draw(this.g, var1, (float)var2, (float)var3, (float)var4, var5, 1.0F);
   }

   void big(String var1, int var2, int var3, float var4) {
      this.g.pose().pushMatrix();
      this.g.pose().translate((float)var2, (float)var3);
      this.g.pose().scale(var4, var4);
      this.text(var1, 0, 0, 15269875);
      this.g.pose().popMatrix();
   }

   String trim(String var1, int var2) {
      if (var1 == null) {
         return "";
      } else if (this.widthOf(var1) <= var2) {
         return var1;
      } else {
         int var3;
         for(var3 = var1.length(); var3 > 0; var3 = var1.offsetByCodePoints(var3, -1)) {
            String var10001 = var1.substring(0, var3);
            if (this.widthOf(var10001 + "...") <= var2) {
               break;
            }
         }

         String var10000 = var1.substring(0, var3);
         return var10000 + "...";
      }
   }

   float ease(int var1, boolean var2) {
      float var3 = var2 ? 1.0F : 0.0F;
      float[] var10000 = this.fades;
      return var10000[var1] += (var3 - this.fades[var1]) * this.speed;
   }

   void light(int var1, int var2, int var3, int var4, float var5) {
      if (!(var5 < 0.01F)) {
         Gfx.aaRound(this.g, (float)(var1 - 3), (float)(var2 - 3), (float)(var3 + 6), (float)(var4 + 6), 12.0F, this.accent, 0.085F * var5);
         Gfx.aaRound(this.g, (float)(var1 - 1), (float)(var2 - 1), (float)(var3 + 2), (float)(var4 + 2), 10.0F, this.accent, 0.68F * var5);
      }
   }

   void render(LyricsScreen var1, float var2) {
      this.speed = NeonLyrics.cfg().fxMenuAnim ? 1.0F - (float)Math.exp((double)(-15.0F * Math.max(var2, 0.001F))) : 1.0F;
      int var3 = Math.min(var1.W - 20, 880);
      int var4 = Math.min(var1.H - 20, 494);
      int var5 = (var1.W - var3) / 2;
      int var6 = (var1.H - var4) / 2;
      int var7 = var6 + var4;
      int var8 = var5 + var3;
      int var9 = var3 / 5;
      int var10 = Math.max(140, var3 * 21 / 100);
      int var11 = var5 + var9 + 10;
      int var12 = var3 - var9 - var10 - 30;
      int var13 = var8 - var10 - 10;
      this.glass(SHELL, var5, var6, var3, var4);
      long var14 = NeonLyrics.cfg().fxMenuAnim ? System.nanoTime() : 0L;
      this.phase = (double)Math.floorMod(var14, 6000000000L) / (double)6.0E9F;
      this.backdropFrame = (int)(Math.floorMod(var14, 10000000000L) * 144L / 10000000000L);
      this.baseX = var5 + 3;
      this.baseY = var6 + var4 * 34 / 100;
      this.backWidth = var3 - 6;
      this.backHeight = var4 * 63 / 100;
      this.ribbon(this.backdropFrame, this.baseX, this.baseY, this.backWidth, this.backHeight, 0.27F);
      Gfx.rect(this.g, var5 + var9, var6 + 5, 1, var4 - 10, 9283482, 0.24F);
      this.icon(Icons.Icon.SPOTIFY, var5 + 20, var6 + 21, 15, this.accent);
      this.big("SpotifyCraft", var5 + 34, var6 + 16, 1.22F);
      int var16 = Math.min(94, var4 - 283);
      int var17 = Math.min(48, var16 - 18);
      this.glass(PROFILE, var5 + 10, var6 + 39, var9 - 20, var16);
      Minecraft var18 = Minecraft.getInstance();
      int var19 = var5 + var9 / 2;
      if (var18.player != null) {
         PlayerFaceExtractor.extractRenderState(this.g, var18.player.getSkin(), var19 - var17 / 2, var6 + 39 + (var16 - 14 - var17) / 2, var17);
      } else {
         this.icon(Icons.Icon.LYRICS, var19, var6 + 39 + (var16 - 14) / 2, 17, this.accent);
      }

      this.center(this.trim(var18.getUser().getName(), var9 - 28), var19, var6 + var16 + 26, 15269875);
      int var20 = (var4 - 86 - var16) / 9;

      for(int var21 = 0; var21 < order.length; ++var21) {
         int var22 = order[var21];
         int var23 = var6 + 44 + var16 + var21 * var20;
         boolean var24 = this.home ? var22 == 8 : var22 == var1.selectedTab();
         float var25 = this.ease(var22, var1.in(var5 + 8, var23, var9 - 16, var20 - 2));
         int var26 = Math.round(3.0F * var25);
         if (var24) {
            this.glass(ACTIVE, var5 + 8, var23, var9 - 16, var20 - 2);
         } else if (var25 > 0.01F) {
            Gfx.aaRound(this.g, (float)(var5 + 8), (float)var23, (float)(var9 - 16), (float)(var20 - 2), 8.0F, this.accent, 0.17F * var25);
         }

         int var27 = var23 + var20 / 2 - 1;
         this.icon(icons[var22], var5 + 22 + var26, var27, 9, var24 ? 15269875 : this.accent);
         this.text(tabs[var22], var5 + 35 + var26, var27 - 4, var24 ? 15269875 : Gfx.lerpColor(11387834, 15269875, var25));
         var1.hit(var5 + 8, var23, var9 - 16, var20 - 2, () -> this.open(var1, var22));
      }

      this.light(var5 + 8, var7 - 34, var9 - 16, 25, this.ease(9, var1.in(var5 + 8, var7 - 34, var9 - 16, 25)));
      this.card(var5 + 8, var7 - 34, var9 - 16, 25, false);
      this.center("Classic UI", var5 + var9 / 2, var7 - 25, 15269875);
      var1.hit(var5 + 8, var7 - 34, var9 - 16, 25, () -> select(var1, true));
      this.light(var11, var6 + 10, var12, 24, this.ease(10, this.typing || var1.in(var11, var6 + 10, var12, 24)));
      this.card(var11, var6 + 10, var12, 24, false);
      Gfx.aaCircle(this.g, (float)(var11 + 13), (float)(var6 + 21), 4.0F, 11387834, 1.0F);
      Gfx.aaCircle(this.g, (float)(var11 + 13), (float)(var6 + 21), 3.0F, 1253404, 1.0F);

      for(int var28 = 0; var28 < 4; ++var28) {
         Gfx.rect(this.g, var11 + 16 + var28, var6 + 24 + var28, 1, 1, 11387834, 1.0F);
      }

      this.text(this.typing ? this.query + "|" : (this.query.isBlank() ? "Search features..." : this.query), var11 + 25, var6 + 18, this.typing ? 15269875 : 11387834);
      var1.hit(var11, var6 + 10, var12, 24, () -> {
         this.open(var1, 8);
         this.typing = true;
      });
      this.text("NOW PLAYING", var13 + 5, var6 + 18, this.accent);
      this.icon(Icons.Icon.CLOSE, var8 - 20, var6 + 21, 8, var1.in(var8 - 32, var6 + 9, 24, 24) ? 15269875 : 11387834);
      int var10001 = var8 - 32;
      int var10002 = var6 + 9;
      Objects.requireNonNull(var1);
      var1.hit(var10001, var10002, 24, 24, var1::onClose);
      this.player(var1, var13, var6 + 42, var10, var4 - 52);
      if (this.home) {
         this.landing(var1, var11, var6 + 42, var12, var4 - 52);
      } else {
         this.settings(var1, var11, var6 + 42, var12, var4 - 52, var2);
      }

   }

   void landing(LyricsScreen var1, int var2, int var3, int var4, int var5) {
      if (!this.query.isBlank()) {
         int var19 = 0;

         for(int var23 : order) {
            if (this.matches(var23)) {
               int var24 = var3 + var5 / 9 * var19++;
               this.card(var2, var24, var4, var5 / 9 - 3, var1.in(var2, var24, var4, var5 / 9 - 3));
               this.text(tabs[var23], var2 + 13, var24 + var5 / 18 - 5, 15269875);
               this.text(hints[var23], var2 + var4 / 2 - 10, var24 + var5 / 18 - 5, 11387834);
               var1.hit(var2, var24, var4, var5 / 9 - 3, () -> this.open(var1, var23));
            }
         }

         if (var19 == 0) {
            this.text("No matching features", var2 + 10, var3 + 12, 11387834);
         }

      } else {
         int var6 = Math.min(var5 * 43 / 100, Math.max(108, Math.round((float)var4 * 0.35F)));
         this.landscape(var2, var3, var4, var6);
         this.big("SpotifyCraft", var2 + 15, var3 + var6 / 2 - 30, 2.32F);
         this.text("Music in your world", var2 + 16, var3 + var6 / 2 - 3, 15269875);
         int var7 = var3 + var6 - 31;
         float var8 = this.ease(11, var1.in(var2 + 14, var7, 88, 21));
         this.light(var2 + 14, var7, 88, 21, var8);
         this.glass(ACTIVE, var2 + 14, var7, 88, 21);
         this.center("Explore radio", var2 + 58, var7 + 7, 15269875);
         var1.hit(var2 + 14, var7, 88, 21, () -> this.open(var1, 7));
         this.box(var2 + 2, var3 + var6 + 10, 2, 12, 1, this.accent);
         this.big("Quick Access", var2 + 11, var3 + var6 + 11, 1.16F);
         int var9 = (var4 - 8) / 2;
         int var10 = (var5 - var6 - 38) / 2;

         for(int var11 = 0; var11 < 4; ++var11) {
            int var12 = var2 + var11 % 2 * (var9 + 8);
            int var13 = var3 + var6 + 30 + var11 / 2 * (var10 + 8);
            int var14 = quick[var11];
            boolean var15 = var1.in(var12, var13, var9, var10);
            float var16 = this.ease(12 + var11, var15);
            int var17 = Math.round(2.0F * var16);
            this.g.pose().pushMatrix();
            this.g.pose().translate(0.0F, -2.0F * var16);
            this.light(var12, var13, var9, var10, var16);
            this.card(var12, var13, var9, var10, false);
            Gfx.aaCircle(this.g, (float)(var12 + 22), (float)(var13 + var10 / 2), 14.0F, this.accent, 0.08F + var16 * 0.13F);
            this.icon(icons[var14], var12 + 22, var13 + var10 / 2, 14 + var17, Gfx.lerpColor(15269875, this.accent, var16));
            this.text(tabs[var14], var12 + 44, var13 + var10 / 2 - 11, 15269875);
            this.text(this.trim(hints[var14], var9 - 78), var12 + 44, var13 + var10 / 2 + 3, 11387834);
            int var18 = var12 + var9 - 19 + var17;
            Gfx.aaCircle(this.g, (float)var18, (float)(var13 + var10 / 2), 10.0F, 15269875, 0.12F + var16 * 0.08F);
            Gfx.aaCircle(this.g, (float)var18, (float)(var13 + var10 / 2), 9.0F, 264201, 0.85F);
            this.icon(Icons.Icon.CHEVRON, var18, var13 + var10 / 2, 6, Gfx.lerpColor(11387834, this.accent, var16));
            this.g.pose().popMatrix();
            var1.hit(var12, var13, var9, var10, () -> this.open(var1, var14));
         }

      }
   }

   void settings(LyricsScreen var1, int var2, int var3, int var4, int var5, float var6) {
      int var7 = var1.selectedTab();
      this.big(tabs[var7], var2 + 4, var3 + 4, 1.45F);
      var1.vx = var2 + 3;
      var1.vy = var3 + 21;
      var1.vw = var4 - 10;
      var1.vh = var5 - 23;
      int var8 = Math.max(0, var1.contentH - var1.vh + 6);
      var1.scrollTarget = Math.clamp(var1.scrollTarget, 0.0F, (float)var8);
      var1.scroll += (var1.scrollTarget - var1.scroll) * (1.0F - (float)Math.exp((double)(-18.0F * var6)));
      var1.ly = 0;
      var1.rowIdx = 0;
      var1.inContent = true;
      this.g.enableScissor(var2 - 1, var1.vy, var2 + var4, var1.vy + var1.vh);
      switch (var7) {
         case 0 -> var1.sky();
         case 1 -> var1.lyrics();
         case 2 -> var1.style();
         case 3 -> var1.spotify();
         case 4 -> var1.display();
         case 5 -> var1.menuPage();
         case 6 -> var1.perf();
         case 7 -> var1.fav();
      }

      this.g.disableScissor();
      var1.inContent = false;
      var1.contentH = var1.ly + 4;
      if (var8 > 0) {
         int var9 = Math.max(14, var1.vh * var1.vh / (var1.vh + var8));
         this.box(var2 + var4 - 3, var1.vy, 2, var1.vh, 1, 1253404);
         this.box(var2 + var4 - 3, var1.vy + Math.round((float)(var1.vh - var9) * Math.min(1.0F, var1.scroll / (float)var8)), 2, var9, 1, this.accent);
      }

   }

   String time(long var1) {
      long var3 = Math.max(0L, var1 / 1000L);
      return var3 / 60L + ":" + (var3 % 60L < 10L ? "0" : "") + var3 % 60L;
   }

   void player(LyricsScreen var1, int var2, int var3, int var4, int var5) {
      this.card(var2, var3, var4, var5, false);
      NowPlaying var6 = SpotifyClient.now();
      int var7 = var2 + var4 / 2;
      int var8 = Math.min(var4 - 26, var5 - 161);
      int var9 = var3 + var8 + 26;
      float var10 = this.ease(16, var1.in(var7 - var8 / 2, var3 + 16, var8, var8));

      for(int var11 = 3; var11 >= 1; --var11) {
         Gfx.aaRound(this.g, (float)(var7 - var8 / 2 - var11 * 2), (float)(var3 + 16 - var11 * 2), (float)(var8 + 4 * var11), (float)(var8 + 4 * var11), 9.0F, this.accent, (0.1F + 0.12F * var10) / (float)var11);
      }

      if (!var6.hasTrack() || !Cover.drawSquare(this.g, var7 - var8 / 2, var3 + 16, var8, 1.0F)) {
         Gfx.aaCircle(this.g, (float)var7, (float)(var3 + 16 + var8 / 2), (float)(var8 / 2), 264201, 1.0F);
         this.icon(Icons.Icon.LYRICS, var7, var3 + 16 + var8 / 2, 24, this.accent);
      }

      this.center(this.trim(var6.hasTrack() ? var6.title : "Nothing playing", var4 - 16), var7, var9, 15269875);
      this.center(this.trim(var6.hasTrack() ? var6.artist : "Choose a station", var4 - 16), var7, var9 + 15, 11387834);
      int var19 = var3 + var5 - 76;
      int var12 = var4 - 28;
      long var13 = var6.hasTrack() ? Math.max(0L, var6.progressNow(0)) : 0L;
      long var15 = Math.max(0L, var6.durationMs);
      if (var15 > 0L) {
         var13 = Math.min(var15, var13);
      }

      this.box(var2 + 14, var19, var12, 3, 1, 3232580);
      if (var15 > 0L) {
         int var17 = (int)((double)var12 * (double)var13 / (double)var15);
         if (var17 > 1) {
            this.box(var2 + 14, var19, var17, 3, 1, this.accent);
         }

         Gfx.aaCircle(this.g, (float)(var2 + 14 + var17), (float)(var19 + 1), 3.0F, this.accent, 1.0F);
      }

      this.text(this.time(var13), var2 + 14, var19 + 9, 11387834);
      this.text(this.time(var15), var2 + var4 - 14 - this.widthOf(this.time(var15)), var19 + 9, 11387834);
      int var20 = var3 + var5 - 30;
      if (!var6.hasTrack()) {
         this.box(var7 - 48, var20 - 12, 96, 24, 10, this.accent);
         this.center("Open radio", var7, var20 - 4, 264201);
         var1.hit(var7 - 48, var20 - 12, 96, 24, () -> this.open(var1, 7));
      } else {
         if (var19 - var9 > 58 && var6.lyricsState == NowPlaying.LyricsState.SYNCED) {
            int var18 = var6.lineIndex(var6.progressNow(NeonLyrics.cfg().lyricsOffsetMs));
            if (var18 >= 0 && var18 < var6.lines.size()) {
               this.center(this.trim(((NowPlaying.Line)var6.lines.get(var18)).text(), var4 - 18), var7, var9 + 36, this.accent);
            }
         }

         float var21 = this.ease(17, var1.in(var7 - 15, var20 - 15, 30, 30));
         Gfx.aaCircle(this.g, (float)var7, (float)var20, 18.0F + var21 * 3.0F, this.accent, 0.13F + var21 * 0.16F);
         Gfx.aaCircle(this.g, (float)var7, (float)var20, 15.0F + var21 * 2.0F, this.accent, 1.0F);
         this.icon(var6.playing ? Icons.Icon.PAUSE : Icons.Icon.PLAY, var7, var20, 10, 264201);
         this.icon(Icons.Icon.PREV, var7 - 38, var20, 9 + Math.round(3.0F * this.ease(18, var1.in(var7 - 51, var20 - 13, 26, 26))), 15269875);
         this.icon(Icons.Icon.NEXT, var7 + 38, var20, 9 + Math.round(3.0F * this.ease(19, var1.in(var7 + 25, var20 - 13, 26, 26))), 15269875);
         var1.hit(var7 - 15, var20 - 15, 30, 30, () -> SpotifyClient.control(SpotifyClient.Cmd.PLAYPAUSE));
         var1.hit(var7 - 51, var20 - 13, 26, 26, () -> SpotifyClient.control(SpotifyClient.Cmd.PREVIOUS));
         var1.hit(var7 + 25, var20 - 13, 26, 26, () -> SpotifyClient.control(SpotifyClient.Cmd.NEXT));
      }
   }

   static {
      icons = new Icons.Icon[]{Icons.Icon.SKY, Icons.Icon.LYRICS, Icons.Icon.HAT, Icons.Icon.SPOTIFY, Icons.Icon.DISPLAY, Icons.Icon.SETTINGS, Icons.Icon.PERF, Icons.Icon.FAV, Icons.Icon.HOME};
      order = new int[]{8, 1, 7, 0, 2, 3, 4, 6, 5};
      quick = new int[]{1, 7, 2, 4};
      states = new WeakHashMap();
      VINYL = asset("grove");
      TILE = asset("obsidian");
      PLAYER = asset("deck");
      SEARCH = asset("bar");
      SHELL = asset("shell");
      PROFILE = asset("portrait");
      ACTIVE = asset("active");
      SILK = asset("silk");
      OAK = asset("oak0");
      PINE = asset("oak1");
      RIBBON = asset("ribbon");
      advance = new int[]{18, 19, 23, 59, 42, 59, 54, 12, 28, 28, 35, 40, 15, 40, 15, 29, 50, 24, 42, 43, 45, 44, 45, 39, 44, 45, 16, 17, 40, 40, 40, 38, 73, 49, 44, 52, 50, 41, 39, 55, 50, 18, 37, 44, 39, 62, 51, 56, 43, 56, 44, 42, 41, 48, 49, 71, 45, 43, 40, 24, 29, 24, 46, 49, 16, 40, 46, 42, 46, 42, 25, 41, 42, 18, 18, 38, 17, 65, 42, 43, 46, 46, 28, 37, 29, 42, 39, 56, 37, 41, 34, 32, 18, 32, 40};
      trees = new int[][]{{738, 485, 94}, {802, 510, 127}, {865, 477, 167}, {950, 456, 110}, {1016, 463, 158}, {1092, 463, 102}, {1176, 480, 90}, {1274, 503, 141}, {1344, 508, 189}, {1426, 491, 129}, {1500, 470, 172}};
   }
}
