package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only there so that the wings can be drawn. */
public class WingDisplayBlockEntity extends BlockEntity {
    public WingDisplayBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WING_DISPLAY.get(), pos, state);
    }
}
