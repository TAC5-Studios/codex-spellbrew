package com.tac5studios.codexspellbrew.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Wraithstep: mobs can't see, target or bump into a ghost. */
public class WraithEffect extends MobEffect {
    public WraithEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xBFD8E8);
    }
}
