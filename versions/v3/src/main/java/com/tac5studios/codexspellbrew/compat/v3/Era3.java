package com.tac5studios.codexspellbrew.compat.v3;

import com.tac5studios.codexspellbrew.compat.Era;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;

@SuppressWarnings("unused") // picked by name in Era
public final class Era3 implements Era {
    @Override
    public void sendFar(ServerLevel level, ServerPlayer player, ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {
        level.sendParticles(player, particle, true, x, y, z, 0, dx, dy, dz, 1);
    }

    @Override
    public void passDoors(FlyingPathNavigation path) {
        path.setCanPassDoors(true);
    }
}
