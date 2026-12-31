package com.tac5studios.codexspellbrew.wish;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** The light around a Lightbearer: air that shines, for a moment. */
public class WishLight extends AirBlock {
    private static final int STAYS = 14;
    private static final double NEAR = 1.6;

    public WishLight(Properties properties) {
        super(properties);
    }

    @Override
    protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        boolean needed = level.players().stream().anyMatch(player -> Blessings.has(player, Wish.LIGHTBEARER) && player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) < NEAR * NEAR);
        if (needed) {
            level.scheduleTick(pos, this, STAYS);
        } else {
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return Shapes.empty();
    }
}
