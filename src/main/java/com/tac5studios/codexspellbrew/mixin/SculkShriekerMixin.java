package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Wish;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hushed: shriekers don't notice. */
@SuppressWarnings("unused") // called by the game
@Mixin(SculkShriekerBlockEntity.class)
public abstract class SculkShriekerMixin {
    @Inject(method = "tryShriek", at = @At("HEAD"), cancellable = true)
    private void spellbrew$hush(ServerLevel level, @Nullable ServerPlayer player, CallbackInfo ci) {
        if (Blessings.has(player, Wish.HUSHED)) {
            ci.cancel();
        }
    }
}
