package com.tac5studios.codexspellbrew.mixin;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import com.tac5studios.codexspellbrew.compat.Seen;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wraithstep: a ghost is drawn see-through, the way the game draws invisible teammates. */
@SuppressWarnings("unused") // called by the game
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "isBodyVisible", at = @At("HEAD"), cancellable = true)
    private void spellbrew$ghost(LivingEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
        if (Seen.in(state) instanceof LivingEntity entity && entity.hasEffect(ModEffects.WRAITH)) {
            cir.setReturnValue(false);
        }
    }
}
