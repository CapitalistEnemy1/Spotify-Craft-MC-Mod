package dev.neonlyrics;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.neonlyrics.config.Config;
import dev.neonlyrics.config.Storage;
import dev.neonlyrics.cosmetic.DeathFx;
import dev.neonlyrics.cosmetic.PhoneMenu;
import dev.neonlyrics.hud.BeatGlow;
import dev.neonlyrics.hud.Crosshair;
import dev.neonlyrics.hud.GlassHotbar;
import dev.neonlyrics.hud.Island;
import dev.neonlyrics.hud.StartupIntro;
import dev.neonlyrics.lyrics.Favorites;
import dev.neonlyrics.lyrics.SpotifyClient;
import dev.neonlyrics.sky.SkyRenderer;
import dev.neonlyrics.sky.WorldSky;
import dev.neonlyrics.util.AutoPerf;
import dev.neonlyrics.util.Fx;
import dev.neonlyrics.util.Profiles;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NeonLyrics implements ClientModInitializer {
   public static final String MOD_ID = "neonlyrics";
   public static final Logger LOG = LoggerFactory.getLogger("NeonLyrics");
   private static Config config = new Config();
   public static KeyMapping keyMenu;
   public static KeyMapping keySkip;
   public static KeyMapping keyPrev;
   public static KeyMapping keyPause;
   public static KeyMapping keyEmote;
   public static KeyMapping keyLyrics;
   public static KeyMapping keySync;
   public static KeyMapping keyFav;
   public static KeyMapping keyClip;
   public static KeyMapping keyProfile;

   public static Config cfg() {
      return config;
   }

   public static void saveConfig() {
      config.clamp();
      Storage.save("config.json", config);
   }

   public void onInitializeClient() {
      Storage.migrateFromAuction();
      config = (Config)Storage.load("config.json", Config.class, Config::new);
      config.clamp();
      saveConfig();
      KeyMapping.Category cat = Category.register(Identifier.fromNamespaceAndPath("neonlyrics", "main"));
      keyMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.openmenu", Type.KEYBOARD, 13, cat));
      keySkip = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.skip", Type.KEYBOARD, 66, cat));
      keyPrev = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.prev", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), cat));
      keyPause = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.pause", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), cat));
      keyFav = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.fav", Type.KEYBOARD, 17, cat));
      keyClip = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.clip", Type.KEYBOARD, 67, cat));
      keyProfile = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.profile", Type.KEYBOARD, 65, cat));
      keySync = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.sync", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), cat));
      keyLyrics = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.lyrics", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), cat));
      keyEmote = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.neonlyrics.emote", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), cat));
      HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath("neonlyrics", "sky"), NeonLyrics::adapt7);
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("neonlyrics", "island"), NeonLyrics::adapt8);
      HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, GlassHotbar::wrap);
      HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, Crosshair::wrap);
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("neonlyrics", "beatglow"), NeonLyrics::adapt9);
      LevelRenderEvents.COLLECT_SUBMITS.register(WorldSky::render);
      SpotifyClient.init();
      StartupIntro.register();
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, level, hand, entity, hit) -> {
         DeathFx.onAttack(entity);
         return InteractionResult.PASS;
      });
      ClientTickEvents.END_CLIENT_TICK.register(this::tick);
      ClientTickEvents.START_CLIENT_TICK.register(PhoneMenu::startTick);
      LOG.info("SpotifyCraft geladen");
   }

   private void tick(Minecraft mc) {
      {
         dev.neonlyrics.lyrics.Listening.tick();
         AutoPerf.tick(mc);
         PhoneMenu.tick(mc);
         dev.neonlyrics.hud.Studio.tick(mc);
         DeathFx.tick(mc);
         SkyRenderer.tick(mc);

         while(keyMenu.consumeClick()) {
            if (mc.gui.screen() == null) {
               PhoneMenu.open(mc);
            }
         }

         while(keySkip.consumeClick()) {
            SpotifyClient.control(SpotifyClient.Cmd.NEXT);
         }

         while(keyPrev.consumeClick()) {
            SpotifyClient.control(SpotifyClient.Cmd.PREVIOUS);
         }

         while(keyPause.consumeClick()) {
            SpotifyClient.control(SpotifyClient.Cmd.PLAYPAUSE);
         }

         while(keySync.consumeClick()) {
            SpotifyClient.syncHere();
         }

         while(keyFav.consumeClick()) {
            Favorites.saveCurrent();
         }

         while(keyClip.consumeClick()) {
            mc.gui.hud.toggle();
         }

         while(keyProfile.consumeClick()) {
            Profiles.toggle();
         }

         while(keyLyrics.consumeClick()) {
            config.lyricsSky = !config.lyricsSky;
            saveConfig();
            Island.notify(Fx.t(config.lyricsSky ? "neonlyrics.media.lyricson" : "neonlyrics.media.lyricsoff"), config.lyricsSky);
         }

      }
   }

   private static void adapt7(GuiGraphicsExtractor var0) {
      SkyRenderer.render(var0, var0.deltaTracker());
   }

   private static void adapt8(GuiGraphicsExtractor var0) {
      Island.render(var0, var0.deltaTracker());
   }

   private static void adapt9(GuiGraphicsExtractor var0) {
      BeatGlow.render(var0, var0.deltaTracker());
   }
}
