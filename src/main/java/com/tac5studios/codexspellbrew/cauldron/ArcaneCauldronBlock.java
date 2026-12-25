package com.tac5studios.codexspellbrew.cauldron;

import com.tac5studios.codexspellbrew.attune.ArcaneBlock;
import com.tac5studios.codexspellbrew.attune.ArcaneBlockEntity;
import com.tac5studios.codexspellbrew.attune.Attunement;
import com.tac5studios.codexspellbrew.config.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

/** A cauldron of rainbow brew, for potions. */
public class ArcaneCauldronBlock extends Block implements ArcaneBlock {
    private static final VoxelShape SHAPE = Shapes.join(box(0, 0, 0, 16, 15.5, 16),
            Shapes.or(box(2.5, 4, 2.5, 13.5, 16, 13.5), box(4, 0, 0, 12, 3, 16), box(0, 0, 4, 16, 3, 12)), BooleanOp.ONLY_FIRST);

    public ArcaneCauldronBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(Attunement.AWAKE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(Attunement.AWAKE);
    }

    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return defaultBlockState().setValue(Attunement.AWAKE, Attunement.placedAwake(context));
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType type) {
        return false;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                                                        @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!Features.arcaneCauldron) {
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
                new ArcaneCauldronMenu(id, inventory, ContainerLevelAccess.create(level, pos)), Component.translatable(getDescriptionId()));
    }

    /** Bubbles, coloured glitter over the brew and a quiet simmer. */
    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        for (int i = 0; i < 3; i++) {
            double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
            double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
            int rgb = Mth.hsvToRgb(random.nextFloat(), 0.65F, 1F);
            level.addParticle(new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F), 0.55F),
                    x, pos.getY() + 0.9 + random.nextDouble() * 0.25, z, 0, 0.04, 0);
            if (i == 0) {
                level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.88, z, 0, 0.01, 0);
            }
        }
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS,
                    0.25F, 0.7F + random.nextFloat() * 0.4F, false);
        }
    }
}
