package com.tac5studios.codexspellbrew.lectern;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.grimoire.GrimoireLectern;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Runes drifting up out of an open book, thicker the rarer it is. */
final class LecternRunes {
    private static final int VANILLA = 0xB56AFF;
    private static final int READING = 0x6FE8F2;
    /** One in so many ticks, by rarity. */
    private static final int[] EVERY = {12, 10, 8, 6, 5, 3};

    static void tick(Level level, BlockPos pos, MaterialLecternBlockEntity lectern) {
        lectern.unfold();
        if (lectern.open(1) < 1) {
            return;
        }
        Tier tier = GrimoireLectern.tier(lectern.book());
        RandomSource random = level.random;
        if (random.nextInt(tier == null ? EVERY[0] : EVERY[tier.ordinal()]) != 0) {
            return;
        }
        int color = tier != null ? tier.color().getValue() : GrimoireLectern.isOne(lectern.book()) ? READING : VANILLA;
        level.addParticle(ColorParticleOption.create(ModParticles.PAGE_RUNE.get(), 0xFF000000 | color),
                pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6, pos.getY() + 1.1, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6, 0, 0.012 + random.nextDouble() * 0.01, 0);
    }

    private LecternRunes() {
    }
}
