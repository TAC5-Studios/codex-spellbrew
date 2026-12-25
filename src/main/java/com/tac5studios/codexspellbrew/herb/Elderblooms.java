package com.tac5studios.codexspellbrew.herb;

import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Elderblooms open on the main End island every time the dragon falls. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Elderblooms {
    private static final int BLOOMS = 6;
    private static final int TRIES = 80;
    private static final int NEAREST = 20;
    private static final int FARTHEST = 80;

    @SuppressWarnings("unused") // called by the event bus
    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (!Features.wildHerbs || !(event.getEntity() instanceof EnderDragon) || !(event.getEntity().level() instanceof ServerLevel level)
                || level.dimension() != Level.END) {
            return;
        }
        HerbBlock bloom = ModBlocks.HERBS.get(Herb.ELDERBLOOM).get();
        int planted = 0;
        for (int i = 0; i < TRIES && planted < BLOOMS; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double distance = NEAREST + level.random.nextDouble() * (FARTHEST - NEAREST);
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    BlockPos.containing(Math.cos(angle) * distance, 0, Math.sin(angle) * distance));
            // The obsidian pillars stay bare.
            if (level.isEmptyBlock(at) && level.getBlockState(at.below()).is(Tags.Blocks.END_STONES)) {
                level.setBlock(at, bloom.wild(), Block.UPDATE_ALL);
                planted++;
            }
        }
    }
}
