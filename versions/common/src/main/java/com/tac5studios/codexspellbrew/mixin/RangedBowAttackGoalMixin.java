package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.effect.FrozenAttacks;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frozen mobs shoot slower. */
@SuppressWarnings("unused") // called by the game
@Mixin(RangedBowAttackGoal.class)
public abstract class RangedBowAttackGoalMixin {
    @Shadow
    @Final
    private Mob mob;
    @Shadow
    private int attackTime;

    @Inject(method = "tick", at = @At("HEAD"))
    private void spellbrew$slow(CallbackInfo ci) {
        if (attackTime > 0 && FrozenAttacks.loseTick(mob)) {
            attackTime++;
        }
    }
}
