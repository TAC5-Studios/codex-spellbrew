package com.tac5studios.codexspellbrew.compat.v4;

import com.tac5studios.codexspellbrew.compat.Era;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;

@SuppressWarnings("unused") // picked by name in Era
public final class Era4 implements Era {
    @Override
    public void sendFar(ServerLevel level, ServerPlayer player, ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {
        level.sendParticles(player, particle, true, false, x, y, z, 0, dx, dy, dz, 1);
    }

    @Override
    public void passDoors(FlyingPathNavigation path) {
        // always so on this version
    }
}
