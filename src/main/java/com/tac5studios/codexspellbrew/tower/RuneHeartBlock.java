package com.tac5studios.codexspellbrew.tower;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.client.RuneRise;
import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Sits on the tip of a Magus tower and sends up the runes that rise around it. */
public class RuneHeartBlock extends BaseEntityBlock {
    public static final MapCodec<RuneHeartBlock> CODEC = simpleCodec(RuneHeartBlock::new);

    public RuneHeartBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @NotNull BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new RuneHeartBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModBlockEntities.RUNE_HEART.get(), (world, pos, at, heart) -> RuneRise.tick(world, pos, heart)) : null;
    }
}
