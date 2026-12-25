package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.client.AureliosShow;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clears the sky for Aurelios. Only on the client. */
@SuppressWarnings({"unused", "DataFlowIssue"}) // called by the game; "this" is the class it is mixed into
@Mixin(Level.class)
public abstract class LevelRainMixin {
    @Inject(method = "getRainLevel", at = @At("RETURN"), cancellable = true)
    private void codex_spellbrew$clear(float partialTick, CallbackInfoReturnable<Float> info) {
        if (((Level) (Object) this).isClientSide()) {
            info.setReturnValue(AureliosShow.rain(info.getReturnValue()));
        }
    }
}
