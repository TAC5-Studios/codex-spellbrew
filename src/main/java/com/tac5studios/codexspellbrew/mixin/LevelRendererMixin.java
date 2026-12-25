package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.client.AureliosShow;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No clouds in front of Aurelios. */
@SuppressWarnings("unused") // called by the game
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$clear(CallbackInfo info) {
        if (AureliosShow.hidesClouds()) {
            info.cancel();
        }
    }
}
