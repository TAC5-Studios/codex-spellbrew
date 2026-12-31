package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A pair of dragon wings to wear, or to hang on a wall. */
public class DragonWingsItem extends BlockItem {
    private final Dragon dragon;

    public DragonWingsItem(Dragon dragon, Properties properties) {
        super(ModBlocks.WING_DISPLAY.get(), properties);
        this.dragon = dragon;
    }

    public Dragon dragon() {
        return dragon;
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        Player player = context.getPlayer();
        if (context.getClickedFace().getAxis().isHorizontal() || player == null) {
            InteractionResult hung = super.useOn(context);
            if (hung.consumesAction() || player == null) {
                return hung;
            }
        }
        return use(context.getLevel(), player, context.getHand());
    }

    @Nullable
    @Override
    protected BlockState getPlacementState(@NotNull BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(WingDisplayBlock.DRAGON, dragon);
    }

    @Override
    public @NotNull InteractionResult use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.CONSUME;
        }
        ItemStack before = Wings.swap(player, dragon);
        ItemStack rest = held.copy();
        rest.consume(1, player);
        if (rest.isEmpty()) {
            return InteractionResult.CONSUME.heldItemTransformedTo(before);
        }
        if (!before.isEmpty() && !player.getInventory().add(before)) {
            player.drop(before, false);
        }
        return InteractionResult.CONSUME.heldItemTransformedTo(rest);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("item.codex_spellbrew.dragon_wings.wear").withStyle(ChatFormatting.GRAY));
    }
}
