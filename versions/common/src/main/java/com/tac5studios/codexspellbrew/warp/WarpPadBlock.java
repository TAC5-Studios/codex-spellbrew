package com.tac5studios.codexspellbrew.warp;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A thin plate made of any stone, metal or crystal. Standing on it opens the list of the others nearby. */
public class WarpPadBlock extends BaseEntityBlock {
    public static final MapCodec<WarpPadBlock> CODEC = simpleCodec(WarpPadBlock::new);
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 2, 16);

    public WarpPadBlock(Properties properties) {
        super(properties);
    }

    public static ItemStack of(Block material, int count) {
        ItemStack pad = new ItemStack(ModItems.WARP_PAD.get(), count);
        pad.set(ModComponents.MATERIAL.get(), material);
        return pad;
    }

    /** "Gold Warp Pad" rather than "Block of Gold Warp Pad", where someone wrote that down. */
    public static Component name(Block material) {
        String own = "warp_pad." + material.getDescriptionId();
        return Language.getInstance().has(own) ? Component.translatable(own) : Component.translatable("item.codex_spellbrew.warp_pad.of", material.getName());
    }

    public static Block material(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof WarpPadBlockEntity pad ? pad.material() : Blocks.STONE;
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
        return type == PathComputationType.LAND;
    }

    @Override
    public @NotNull BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new WarpPadBlockEntity(pos, state);
    }

    @Override
    public @NotNull SoundType getSoundType(@NotNull BlockState state, @NotNull LevelReader level, @NotNull BlockPos pos, @Nullable Entity entity) {
        return material(level, pos).defaultBlockState().getSoundType(level, pos, entity);
    }

    /** Up to 1.21.3. */
    public @NotNull ItemStack getCloneItemStack(@NotNull BlockState state, @NotNull HitResult target, @NotNull LevelReader level, @NotNull BlockPos pos, @NotNull Player player) {
        return of(material(level, pos), 1);
    }

    /** What 1.21.4 and later ask. */
    @SuppressWarnings("unused")
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state, boolean withData, @NotNull Player player) {
        return of(material(level, pos), 1);
    }

    @Override
    public void setPlacedBy(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof ServerPlayer player && !(player instanceof FakePlayer) && level.getBlockEntity(pos) instanceof WarpPadBlockEntity pad) {
            pad.own(player.getUUID());
        }
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            WarpPads.open(server, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
