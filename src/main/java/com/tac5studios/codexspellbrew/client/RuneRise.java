package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.registry.ModParticles;
import com.tac5studios.codexspellbrew.tower.RuneHeartBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Runes drifting up around a Magus tower, thick at the ground and thinner the higher they get. */
public final class RuneRise {
    private static final int AQUA = 0x6FE8F2;
    private static final double SEEN_FROM = 96;
    /** How far from the walls they start. */
    private static final double AROUND = 4;
    private static final double PER_TICK = 0.9;

    public static void tick(Level level, BlockPos tip, RuneHeartBlockEntity heart) {
        if (heart.radius() <= 0 || ClientSettings.towerRunes <= 0) {
            return;
        }
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = eye.x - tip.getX();
        double dz = eye.z - tip.getZ();
        if (dx * dx + dz * dz > SEEN_FROM * SEEN_FROM) {
            return;
        }
        RandomSource random = level.random;
        for (double left = PER_TICK * ClientSettings.towerRunes; left > 0; left--) {
            if (left < 1 && random.nextDouble() > left) {
                break;
            }
            double angle = random.nextDouble() * Math.PI * 2;
            double out = heart.radius() + 0.8 + random.nextDouble() * AROUND;
            // From the ground to half the tower's height above its roof.
            double up = Math.pow(random.nextDouble(), 2.1) * heart.height() * 1.5;
            level.addParticle(ColorParticleOption.create(ModParticles.RISING_RUNE.get(), 0xFF000000 | AQUA),
                    tip.getX() + 0.5 + Math.cos(angle) * out, tip.getY() - heart.height() + 0.5 + up, tip.getZ() + 0.5 + Math.sin(angle) * out, 0, 0.035 + random.nextDouble() * 0.03, 0);
        }
    }

    private RuneRise() {
    }
}
