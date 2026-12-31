package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.client.AureliosShow;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No clouds in front of Aurelios. */
@SuppressWarnings("unused") // called by the game
@Mixin(CloudRenderer.class)
public abstract class CloudRendererMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$clear(CallbackInfo info) {
        if (AureliosShow.hidesClouds()) {
            info.cancel();
        }
    }
}
