package com.tac5studios.codexspellbrew.anvil;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.attune.ArcaneBlock;
import com.tac5studios.codexspellbrew.attune.ArcaneBlockEntity;
import com.tac5studios.codexspellbrew.attune.Attunement;
import com.tac5studios.codexspellbrew.config.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/** The anvil enchant books are applied at. It never wears out. */
public class ArcaneAnvilBlock extends HorizontalDirectionalBlock implements ArcaneBlock {
    public static final MapCodec<ArcaneAnvilBlock> CODEC = simpleCodec(ArcaneAnvilBlock::new);
    private static final VoxelShape NORTH_SOUTH = Shapes.or(
            box(1.5, 0, 1.5, 14.5, 3, 14.5), box(3, 3, 2.5, 13, 5, 13.5), box(5, 5, 4, 11, 11, 12), box(3, 11, 0, 13, 16, 16));
    private static final VoxelShape EAST_WEST = Shapes.or(
            box(1.5, 0, 1.5, 14.5, 3, 14.5), box(2.5, 3, 3, 13.5, 5, 13), box(4, 5, 5, 12, 11, 11), box(0, 11, 3, 16, 16, 13));

    public ArcaneAnvilBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(Attunement.AWAKE, true));
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, Attunement.AWAKE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getClockWise()).setValue(Attunement.AWAKE, Attunement.placedAwake(context));
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                                        @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!Features.arcaneAnvil) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.openMenu(state.getMenuProvider(level, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Lights the runes after the binding. */
    @Override
    protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        BlockState now = Attunement.wake(state, level, pos);
        if (now != state) {
            level.setBlock(pos, now, Block.UPDATE_ALL);
        }
    }

    @Override
    public @NotNull BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new ArcaneBlockEntity(pos, state);
    }

    @Override
    protected MenuProvider getMenuProvider(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new ArcaneAnvilMenu(id, inventory, ContainerLevelAccess.create(level, pos)), Component.translatable(getDescriptionId()));
    }

    @Override
    protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType type) {
        return false;
    }
}
