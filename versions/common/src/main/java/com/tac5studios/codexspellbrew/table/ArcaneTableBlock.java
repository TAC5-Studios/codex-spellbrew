package com.tac5studios.codexspellbrew.table;

import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.attune.ArcaneBlock;
import com.tac5studios.codexspellbrew.attune.Attunement;
import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.magus.JobSite;
import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A rune table with a floating book, where shards go into enchant books. */
public class ArcaneTableBlock extends BaseEntityBlock implements ArcaneBlock {
    public static final MapCodec<ArcaneTableBlock> CODEC = simpleCodec(ArcaneTableBlock::new);

    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 4, 16), box(2.5, 4, 2.5, 13.5, 10, 13.5), box(0, 10, 0, 16, 13.5, 16));

    /** True while the Arcane Cauldron and the Arcane Anvil complete the L around it: the Magus works here. */
    public static final BooleanProperty JOB_SITE = BooleanProperty.create("job_site");

    public ArcaneTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(JOB_SITE, false).setValue(Attunement.AWAKE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(JOB_SITE, Attunement.AWAKE);
    }

    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return defaultBlockState().setValue(JOB_SITE, JobSite.inside(context.getLevel(), context.getClickedPos()) != null).setValue(Attunement.AWAKE, Attunement.placedAwake(context));
    }

    @Override
    protected @NotNull BlockState updateShape(@NotNull BlockState state, @NotNull LevelReader level, @NotNull ScheduledTickAccess ticks, @NotNull BlockPos pos, @NotNull Direction side, @NotNull BlockPos other, @NotNull BlockState neighbor, @NotNull RandomSource random) {
        return state.setValue(JOB_SITE, JobSite.inside(level, pos) != null);
    }

    /** Lights the runes after the binding. Also asked for by a table that was just loaded, in case the L was built before tables knew about it. */
    @Override
    protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        BlockState now = Attunement.wake(state, level, pos).setValue(JOB_SITE, JobSite.inside(level, pos) != null);
        if (now != state) {
            level.setBlock(pos, now, Block.UPDATE_ALL);
        }
    }

    @Override protected @NotNull MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType type) {
        return false;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                                        @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!Features.arcaneTable) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.openMenu(state.getMenuProvider(level, pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected MenuProvider getMenuProvider(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new ArcaneTableMenu(id, inventory, ContainerLevelAccess.create(level, pos)), Component.translatable(getDescriptionId()));
    }

    @Override
    public @NotNull BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new ArcaneTableBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModBlockEntities.ARCANE_TABLE.get(), ArcaneTableBlockEntity::animate) : null;
    }
}
