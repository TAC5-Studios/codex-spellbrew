package com.tac5studios.codexspellbrew.magus;

import com.tac5studios.codexspellbrew.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import org.jetbrains.annotations.Nullable;

/** The Magus's job site: the Arcane Table in the corner of an L, the Arcane Cauldron and the Arcane Anvil on two neighbouring sides of it. */
public final class JobSite {
    /** The free spot inside the L around this table, or null when the L isn't complete. */
    public static @Nullable BlockPos inside(BlockGetter level, BlockPos table) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (Direction other : new Direction[]{side.getClockWise(), side.getCounterClockWise()}) {
                if (level.getBlockState(table.relative(side)).is(ModBlocks.ARCANE_CAULDRON.get()) && level.getBlockState(table.relative(other)).is(ModBlocks.ARCANE_ANVIL.get())) {
                    return table.relative(side).relative(other);
                }
            }
        }
        return null;
    }

    private JobSite() {
    }
}
