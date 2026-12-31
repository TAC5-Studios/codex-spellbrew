package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.NotNull;

/** Runs alongside vanilla Poison and stops all healing while it does. */
public class NightshadeEffect extends MobEffect {
    public NightshadeEffect() {
        super(MobEffectCategory.HARMFUL, 0x7A3FB8);
    }

    @Override
    public @NotNull ParticleOptions createParticleOptions(@NotNull MobEffectInstance instance) {
        return ModParticles.NIGHTSHADE_SPORE.get();
    }
}
