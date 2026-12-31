package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tac5studios.codexspellbrew.compat.Seen;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dragon wings are seen instead of an elytra, which still works. */
@SuppressWarnings("unused") // called by the game
@Mixin(WingsLayer.class)
public class WingsLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V", at = @At("HEAD"), cancellable = true)
    private void spellbrew$hide(PoseStack pose, SubmitNodeCollector out, int light, HumanoidRenderState state, float headYaw, float headPitch, CallbackInfo ci) {
        if (Seen.in(state) instanceof LivingEntity wearer && Wings.on(wearer) != null) {
            ci.cancel();
        }
    }
}
