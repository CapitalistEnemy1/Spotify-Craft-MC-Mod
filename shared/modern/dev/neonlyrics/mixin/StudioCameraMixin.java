package dev.neonlyrics.mixin;

import dev.neonlyrics.NeonLyrics;
import dev.neonlyrics.hud.Studio;
import dev.neonlyrics.lyrics.SpotifyClient;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class StudioCameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setRotation(float yaw,float pitch);
    @Shadow protected abstract void setPosition(double x,double y,double z);
    @Shadow protected abstract void move(float forward,float up,float left);
    @Shadow private float getMaxZoom(float distance) { throw new AssertionError(); }

    @Inject(method="alignWithEntity",at=@At("TAIL"))
    private void spotifycraft$frame(float pt, CallbackInfo ci) {
        int mode = Studio.camera();
        if (mode==0) return;
        var p=Minecraft.getInstance().player;
        var pos=p.getPosition(pt);
        float seconds=(Studio.now()%36000L)/1000F;
        float yaw=mode==2 ? seconds*20 : p.getViewYRot(pt)+(mode==3?145:0);
        float pitch=mode==1?48:mode==3?8:14+9*(float)Math.sin(seconds*Math.PI/6);
        detached=true;
        setRotation(yaw,pitch);
        setPosition(pos.x,pos.y+p.getEyeHeight(),pos.z);
        move(-getMaxZoom(mode==1?6F:mode==2?4F:2.8F),0,0);
    }

    @Inject(method="calculateFov",at=@At("RETURN"),cancellable=true)
    private void spotifycraft$pulse(float pt, CallbackInfoReturnable<Float> cir) {
        if (!NeonLyrics.cfg().bassZoom || dev.neonlyrics.hud.Island.screenOpen(Minecraft.getInstance())) return;
        var track=SpotifyClient.now();
        if (track.playing && track.hasTrack()) {
            float pulse=Math.clamp(track.beatPulse(track.progressNow(0)),0F,1F);
            cir.setReturnValue(cir.getReturnValue()*(1F-0.035F*pulse));
        }
    }
}
