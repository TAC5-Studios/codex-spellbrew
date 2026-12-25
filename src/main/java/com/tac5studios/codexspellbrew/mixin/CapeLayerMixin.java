package com.tac5studios.codexspellbrew.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A cape would cut through dragon wings. */
@SuppressWarnings("unused") // called by the game
@Mixin(CapeLayer.class)
public class CapeLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V", at = @At("HEAD"), cancellable = true)
    private void spellbrew$hide(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick,
                                float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (Wings.on(player) != null) {
            ci.cancel();
        }
    }
}
