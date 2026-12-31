package com.tac5studios.codexspellbrew.attune;

import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** For the Arcane Anvil and the Arcane Cauldron, which have nothing else to remember. */
public final class ArcaneBlockEntity extends AttunedBlockEntity {
    public ArcaneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCANE_BLOCK.get(), pos, state);
    }
}
