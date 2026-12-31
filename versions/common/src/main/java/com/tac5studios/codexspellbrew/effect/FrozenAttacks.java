package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.config.EnchantSettings;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import net.minecraft.world.entity.Mob;

/** Slows a frozen mob's attacks by taking back that share of the ticks it waits between them. Stunned mobs lose all of them. */
public final class FrozenAttacks {
    public static boolean loseTick(Mob mob) {
        return mob.hasEffect(ModEffects.STUNNED) || mob.hasEffect(ModEffects.FROZEN) && mob.getRandom().nextDouble() * 100 < EnchantSettings.rimefangAttackSlow;
    }

    private FrozenAttacks() {
    }
}
