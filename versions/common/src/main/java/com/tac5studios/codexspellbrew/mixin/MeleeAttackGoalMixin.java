package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.effect.FrozenAttacks;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frozen mobs swing slower. */
@SuppressWarnings("unused") // called by the game
@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalMixin {
    @Shadow
    @Final
    protected PathfinderMob mob;
    @Shadow
    private int ticksUntilNextAttack;

    @Inject(method = "tick", at = @At("HEAD"))
    private void spellbrew$slow(CallbackInfo ci) {
        if (ticksUntilNextAttack > 0 && FrozenAttacks.loseTick(mob)) {
            ticksUntilNextAttack++;
        }
    }
}
