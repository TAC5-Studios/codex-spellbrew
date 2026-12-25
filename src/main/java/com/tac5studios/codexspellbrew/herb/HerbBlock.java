package com.tac5studios.codexspellbrew.herb;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;

/**
 * A potion herb. Planted ones grow back after a right-click harvest; wild ones are picked once.
 * Grows on any solid ground, twice as fast on wet farmland. Hollowroot takes sculk only.
 */
public class HerbBlock extends BushBlock {
    public static final MapCodec<HerbBlock> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.BOOL.fieldOf("sculk_only").forGetter(block -> block.sculkOnly), propertiesCodec()).apply(inst, HerbBlock::new));
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final BooleanProperty WILD = BooleanProperty.create("wild");
    public static final int RIPE = 3;

    private static final int SLOW_GROWTH = 10;
    private static final int FAST_GROWTH = 5;
    private static final VoxelShape[] SHAPES = {box(5, 0, 5, 11, 5, 11), box(4, 0, 4, 12, 8, 12), box(3, 0, 3, 13, 12, 13), box(2, 0, 2, 14, 15, 14)};

    private final boolean sculkOnly;

    public HerbBlock(boolean sculkOnly, Properties properties) {
        super(properties);
        this.sculkOnly = sculkOnly;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(WILD, false));
    }

    @Override
    protected @NotNull MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, WILD);
    }

    /** Which herb this block is. */
    public Optional<Herb> herb() {
        return ModBlocks.HERBS.entrySet().stream().filter(entry -> entry.getValue().get() == this).map(Map.Entry::getKey).findFirst();
    }

    public BlockState wild() {
        return defaultBlockState().setValue(AGE, RIPE).setValue(WILD, true);
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    protected boolean mayPlaceOn(@NotNull BlockState ground, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return sculkOnly ? ground.is(Blocks.SCULK) : ground.getBlock() instanceof FarmBlock || ground.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    protected boolean canSurvive(@NotNull BlockState state, @NotNull LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return mayPlaceOn(level.getBlockState(below), level, below);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < RIPE;
    }

    @Override
    protected void randomTick(@NotNull BlockState state, @NotNull ServerLevel level, BlockPos pos, @NotNull RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        boolean wet = ground.getBlock() instanceof FarmBlock && ground.getValue(FarmBlock.MOISTURE) > 0;
        if (CommonHooks.canCropGrow(level, pos, state, random.nextInt(wet ? FAST_GROWTH : SLOW_GROWTH) == 0)) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (state.getValue(AGE) < RIPE || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            Block.dropResources(state, server, pos, null, player, ItemStack.EMPTY);
            if (state.getValue(WILD)) {
                herb().ifPresent(herb -> Discoveries.found(player, herb));
                level.removeBlock(pos, false);
            } else {
                level.setBlock(pos, state.setValue(AGE, 0), Block.UPDATE_CLIENTS);
            }
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8F + level.random.nextFloat() * 0.4F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
