package com.tac5studios.codexspellbrew.tower;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.NotNull;

/** Crying obsidian with a glowing rune cut into it, a different one each time it is placed. */
public class RunedObsidianBlock extends Block {
    public static final int RUNES = 6;
    public static final IntegerProperty RUNE = IntegerProperty.create("rune", 0, RUNES - 1);

    public RunedObsidianBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RUNE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RUNE);
    }

    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return defaultBlockState().setValue(RUNE, context.getLevel().random.nextInt(RUNES));
    }
}
