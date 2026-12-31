package dev.neonlyrics.mixin;

import dev.neonlyrics.hud.Studio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class StudioPoseMixin {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",at=@At("TAIL"))
    private void spotifycraft$pose(AvatarRenderState state,CallbackInfo ci) {
        int pose=Studio.emote();
        var p=Minecraft.getInstance().player;
        if (pose<0 || p==null || p.getId()!=state.id) return;
        PlayerModel m=(PlayerModel)(Object)this;
        float t=Studio.phase(), k=Math.clamp(Math.min(t,2.4F-t)*5,0F,1F);
        float wave=k*(float)Math.sin(t*10);
        switch (pose) {
            case 0 -> { m.rightArm.xRot=-2.8F*k; m.rightArm.zRot=-0.5F*k+wave*.5F; }
            case 1 -> { m.rightArm.xRot=m.leftArm.xRot=-2.65F*k+wave*.25F;
                        m.leftArm.zRot=.48F*k; m.rightArm.zRot=-.48F*k; }
            case 2 -> { m.body.zRot=wave*.2F; m.head.zRot=-wave*.25F;
                        m.rightArm.xRot=-1.5F*k+wave; m.leftArm.xRot=-1.5F*k-wave; }
            case 3 -> { m.head.xRot+=.8F*k; m.body.xRot+=.5F*k; }
        }
    }
}
