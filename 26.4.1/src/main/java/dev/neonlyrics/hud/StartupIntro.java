package dev.neonlyrics.hud;

import dev.neonlyrics.NeonLyrics;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class StartupIntro {
   private static long start = -1L;
   private static boolean done = false;

   private StartupIntro() {
   }

   public static void register() {
      ScreenEvents.AFTER_INIT.register((ScreenEvents.AfterInit)(client, screen, w, h) -> {
         if (!done && screen instanceof TitleScreen && NeonLyrics.cfg().fxStartup) {
            if (start < 0L) {
               start = System.currentTimeMillis();
            }

            ScreenEvents.afterExtract(screen).register(StartupIntro::adapt5);
         }
      });
   }

   // $FF: synthetic method
   private static void lambda$register$1(Screen scr, GuiGraphicsExtractor g, int mx, int my, float delta) {
      if (!done) {
         float t = (float)(System.currentTimeMillis() - start) / 1000.0F;
         if (t > 2.4F) {
            done = true;
         } else {
            int sw = g.guiWidth();
            int sh = g.guiHeight();
            float old = Gfx.alpha;
            float out = t > 1.7F ? 1.0F - (t - 1.7F) / 0.7F : 1.0F;
            Gfx.alpha = 1.0F;
            Gfx.rect(g, 0, 0, sw, sh, 199175, 0.96F * out);
            float in = Anim.outBack(Math.min(1.0F, t / 0.6F));
            float glow = (float)((double)0.5F + (double)0.5F * Math.sin((double)(t * 4.0F)));
            int acc = Theme.accent();
            g.pose().pushMatrix();
            g.pose().translate((float)sw / 2.0F, (float)sh / 2.0F - 6.0F);
            float sc = 2.6F * (0.7F + 0.3F * in);
            g.pose().scale(sc, sc);
            String logo = "SpotifyCraft";
            int lw = Gfx.w(logo, Gfx.BOLD);
            Gfx.alpha = out * Math.min(1.0F, t / 0.3F);
            Gfx.aaRound(g, (float)(-lw) / 2.0F - 8.0F, -7.0F, (float)(lw + 16), 17.0F, 8.5F, acc, 0.18F + 0.12F * glow);
            Gfx.textBold(g, logo, -lw / 2, -3, 16777215, 1.0F, false);
            g.pose().popMatrix();
            String sub = "";
            int n = Math.max(0, Math.min(sub.length(), (int)((t - 0.5F) / 0.05F)));
            Gfx.center(g, sub.substring(0, n), sw / 2, sh / 2 + 22, 8826011, out, false);
            float pw = Math.min(1.0F, t / 1.6F);
            Gfx.aaRound(g, (float)sw / 2.0F - 40.0F, (float)sh / 2.0F + 36.0F, 80.0F, 2.0F, 1.0F, 16777215, 0.12F * out);
            Gfx.aaRound(g, (float)sw / 2.0F - 40.0F, (float)sh / 2.0F + 36.0F, 80.0F * pw, 2.0F, 1.0F, acc, out);
            Gfx.alpha = old;
         }
      }
   }

   private static void adapt5(Screen var0, GuiGraphicsExtractor var1) {
      lambda$register$1(var0, var1, var1.mouseX(), var1.mouseY(), var1.partialTicks());
   }
}
