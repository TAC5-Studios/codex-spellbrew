package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Wish;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Piglin's friend: as good as wearing gold. */
@SuppressWarnings("unused") // called by the game
@Mixin(PiglinAi.class)
public abstract class PiglinAiMixin {
    @Inject(method = "isWearingSafeArmor", at = @At("HEAD"), cancellable = true)
    private static void spellbrew$friend(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Blessings.has(entity, Wish.PIGLINS_FRIEND)) {
            cir.setReturnValue(true);
        }
    }
}
