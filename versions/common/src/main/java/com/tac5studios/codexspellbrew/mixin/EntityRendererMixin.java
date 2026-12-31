package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.compat.Seen;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells every drawing state whose it is. */
@SuppressWarnings("unused") // mixin
@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void spellbrew$see(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        ((Seen) state).spellbrew$see(entity, partialTick);
    }
}
