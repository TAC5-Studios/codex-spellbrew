package com.tac5studios.codexspellbrew.attune;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.extensions.IBlockExtension;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** What the Arcane Table, Anvil and Cauldron have in common for whoever walks past: no one climbs on them, the Magus least of all. */
public interface ArcaneBlock extends EntityBlock, IBlockExtension {
    /** Lava is the one kind of block mobs neither walk through nor stand on. */
    @Override
    default PathType getBlockPathType(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @Nullable Mob mob) {
        return PathType.LAVA;
    }

    /** But standing beside it is fine. */
    @Override
    default PathType getAdjacentBlockPathType(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @Nullable Mob mob, @NotNull PathType original) {
        return PathType.WALKABLE;
    }
}
