package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.client.AureliosShow;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The sky of a frame is worked out before the event for it. */
@SuppressWarnings("unused") // called by the game
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "update", at = @At("HEAD"))
    private void codex_spellbrew$dusk(DeltaTracker time, boolean moves, CallbackInfo ci) {
        AureliosShow.darken(time.getGameTimeDeltaPartialTick(true));
    }
}
