package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Wish;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Frostborn: walks on powder snow. */
@SuppressWarnings("unused") // called by the game
@Mixin(PowderSnowBlock.class)
public abstract class PowderSnowBlockMixin {
    @Inject(method = "canEntityWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void spellbrew$frostborn(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Blessings.has(entity, Wish.FROSTBORN)) {
            cir.setReturnValue(true);
        }
    }
}
