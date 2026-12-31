package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.client.AureliosShow;
import net.minecraft.client.ClientClockManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The night that comes with Aurelios. Only while a frame is drawn. */
@SuppressWarnings("unused") // called by the game
@Mixin(ClientClockManager.ClientClockInstance.class)
public abstract class ClientClockMixin {
    @Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
    private void codex_spellbrew$night(CallbackInfoReturnable<Long> info) {
        info.setReturnValue(AureliosShow.skyTime(info.getReturnValue()));
    }
}
