package dev.neonlyrics.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.neonlyrics.port.ClientHooks;
import dev.neonlyrics.cosmetic.*;
import dev.neonlyrics.hud.*;
import dev.neonlyrics.sky.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class PortTicks {
    @Inject(method="tick",at=@At("HEAD"))
    private void spotifycraft$start(CallbackInfo ci) {
        if(ClientHooks.ready) PhoneMenu.startTick((Minecraft)(Object)this);
    }
    @Inject(method="tick",at=@At("TAIL"))
    private void spotifycraft$end(CallbackInfo ci) { ClientHooks.tick((Minecraft)(Object)this); }
}

@Mixin(LevelRenderer.class)
abstract class PortWorld {
    @Inject(method="submitEntities",at=@At("TAIL"))
    private void spotifycraft$world(PoseStack pose, LevelRenderState state, SubmitNodeCollector collector, CallbackInfo ci) {
        if(ClientHooks.ready) WorldSky.render(new ClientHooks.Frame(pose,state,collector));
    }
}

@Mixin(Gui.class)
abstract class PortHud {
    @Inject(method="extractRenderState",at=@At("HEAD"))
    private void spotifycraft$sky(GuiGraphicsExtractor g,DeltaTracker dt,CallbackInfo ci) {
        if(ClientHooks.ready) dev.neonlyrics.sky.SkyRenderer.render(g,dt);
    }
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void spotifycraft$music(GuiGraphicsExtractor g,DeltaTracker dt,CallbackInfo ci) {
        if(ClientHooks.ready) { Island.render(g,dt); BeatGlow.render(g,dt); }
    }
    @Inject(method="extractCrosshair",at=@At("HEAD"),cancellable=true)
    private void spotifycraft$crosshair(GuiGraphicsExtractor g,DeltaTracker dt,CallbackInfo ci) {
        if(ClientHooks.ready && Crosshair.replace(g)) ci.cancel();
    }
    @Inject(method="extractItemHotbar",at=@At("HEAD"),cancellable=true)
    private void spotifycraft$hotbar(GuiGraphicsExtractor g,DeltaTracker dt,CallbackInfo ci) {
        if(ClientHooks.ready && GlassHotbar.replace(g)) ci.cancel();
    }
}

@Mixin(MultiPlayerGameMode.class)
abstract class PortCombat {
    @Inject(method="attack",at=@At("HEAD"))
    private void spotifycraft$attack(Player player,Entity entity,CallbackInfo ci) {
        if(ClientHooks.ready) DeathFx.onAttack(entity);
    }
}

@Mixin(TitleScreen.class)
abstract class PortTitle {
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void spotifycraft$title(GuiGraphicsExtractor g,int x,int y,float delta,CallbackInfo ci) {
        if(ClientHooks.ready) StartupIntro.draw(g);
    }
}
