package com.tac5studios.codexspellbrew.lectern;

import com.tac5studios.codexspellbrew.config.Features;
import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.grimoire.GrimoireLectern;
import com.tac5studios.codexspellbrew.item.BookItem;
import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** A lectern of any stone, metal or crystal that shows an enchant book open. No villager works at it. */
public class MaterialLecternBlock extends BaseEntityBlock {
    public static final MapCodec<MaterialLecternBlock> CODEC = simpleCodec(MaterialLecternBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    public MaterialLecternBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public static ItemStack of(Block material, int count) {
        ItemStack lectern = new ItemStack(ModItems.LECTERN.get(), count);
        lectern.set(ModComponents.MATERIAL.get(), material);
        return lectern;
    }

    public static Component name(Block material) {
        String own = "lectern." + material.getDescriptionId();
        return Language.getInstance().has(own) ? Component.translatable(own) : Component.translatable("item.codex_spellbrew.lectern.of", material.getName());
    }

    /** Books that can lie on it. */
    public static boolean takes(ItemStack stack) {
        return stack.getItem() instanceof BookItem || Features.vanillaBooksOnLecterns && stack.is(Items.ENCHANTED_BOOK) || GrimoireLectern.isOne(stack);
    }

    private static Block material(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MaterialLecternBlockEntity lectern ? lectern.material() : Blocks.STONE;
    }

    @Override protected @NotNull MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull BlockState rotate(BlockState state, Rotation turn) {
        return state.setValue(FACING, turn.rotate(state.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    /** The game's own lectern standing the same way: ours has its shape. */
    private static BlockState plain(BlockState state) {
        return Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, state.getValue(FACING));
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return plain(state).getCollisionShape(level, pos, context);
    }

    @Override
    protected @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return plain(state).getShape(level, pos, context);
    }

    @Override
    protected @NotNull VoxelShape getOcclusionShape(@NotNull BlockState state) {
        return plain(state).getOcclusionShape();
    }

    @Override
    protected boolean isPathfindable(@NotNull BlockState state, @NotNull PathComputationType type) {
        return false;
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
    public @NotNull BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new MaterialLecternBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state, @NotNull BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, ModBlockEntities.LECTERN.get(), (at, pos, now, lectern) -> LecternRunes.tick(at, pos, lectern)) : null;
    }

    @Override
    protected @NotNull InteractionResult useItemOn(@NotNull ItemStack stack, @NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (!takes(stack) || !(level.getBlockEntity(pos) instanceof MaterialLecternBlockEntity lectern) || !lectern.book().isEmpty()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!player.mayBuild()) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            lectern.lay(stack.consumeAndReturn(1, player));
            level.playSound(null, pos, ModSounds.GRIMOIRE_PAGE.get(), SoundSource.BLOCKS, 1, 0.95F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MaterialLecternBlockEntity lectern) || lectern.book().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (GrimoireLectern.isOne(lectern.book()) && !player.isSecondaryUseActive()) {
            GrimoireLectern.readOnLectern(player, lectern.book());
        } else if (!player.mayBuild() || !player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        } else if (!level.isClientSide()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, lectern.book());
            lectern.lay(ItemStack.EMPTY);
            level.playSound(null, pos, ModSounds.GRIMOIRE_PAGE.get(), SoundSource.BLOCKS, 0.8F, 1.1F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Up to 1.21.4. After that the game asks the block entity itself. */
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof MaterialLecternBlockEntity lectern) {
            lectern.preRemoveSideEffects(pos, state);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
