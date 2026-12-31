package com.tac5studios.codexspellbrew.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.LivingEntity;
import com.tac5studios.codexspellbrew.compat.Seen;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A cape would cut through dragon wings. */
@SuppressWarnings("unused") // called by the game
@Mixin(CapeLayer.class)
public class CapeLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void spellbrew$hide(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float headYaw, float headPitch, CallbackInfo ci) {
        if (Seen.in(state) instanceof LivingEntity wearer && Wings.on(wearer) != null) {
            ci.cancel();
        }
    }
}
