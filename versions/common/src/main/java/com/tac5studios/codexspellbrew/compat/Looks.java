package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.particle.ParticleRenderType;
import net.neoforged.bus.api.IEventBus;

/** How items, the blocks made of any material and glowing particles get their pictures. Minecraft 1.21.4 changed all of it. */
public interface Looks {
    Looks NOW = Era.load("Looks");

    void register(IEventBus modBus);

    /** Particle sprites that add light instead of covering what is behind them. */
    ParticleRenderType glow();
}
