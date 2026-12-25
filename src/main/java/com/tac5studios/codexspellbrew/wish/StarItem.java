package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** One of the seven Celestial Stars, in the hand of whoever found it. */
@SuppressWarnings("resource") // levels are the game's to close
public class StarItem extends Item {
    private static final int[] COLORS = {0xFF3B4E, 0xFF8A2B, 0xFFD84A, 0x46E07A, 0x3FA2FF, 0x5B58F0, 0xB45CFF};
    private static final int FOREVER = Integer.MAX_VALUE;

    private final int number;

    public StarItem(int number, Properties properties) {
        super(properties);
        this.number = number;
    }

    /** Counts from 1, one for each rune in it. */
    public int number() {
        return number;
    }

    public static int color(int number) {
        return COLORS[number - 1];
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return Component.translatable(getDescriptionId()).withStyle(s -> s.withColor(color(number)));
    }

    /** With all seven in the pocket and the sky overhead, they rise. */
    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack star = player.getItemInHand(hand);
        if (player instanceof ServerPlayer caller) {
            Summoning.call(caller);
        }
        return InteractionResultHolder.sidedSuccess(star, level.isClientSide());
    }

    @Override
    public boolean canFitInsideContainerItems(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public int getEntityLifespan(@NotNull ItemStack stack, @NotNull Level level) {
        return FOREVER;
    }

    /** Dropped in the void it isn't gone, it hides again. */
    @Override
    public boolean onEntityItemUpdate(@NotNull ItemStack stack, @NotNull ItemEntity entity) {
        if (entity.level() instanceof ServerLevel level && entity.getY() < level.getMinBuildHeight() - 8) {
            StarKeeper.lost(level, number, stack.getOrDefault(ModComponents.STAR_STAMP.get(), -1));
            entity.discard();
            return true;
        }
        return false;
    }

    @Override
    public void onDestroyed(@NotNull ItemEntity entity, @NotNull DamageSource source) {
        if (entity.level() instanceof ServerLevel level) {
            StarKeeper.lost(level, number, entity.getItem().getOrDefault(ModComponents.STAR_STAMP.get(), -1));
        }
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable("item.codex_spellbrew.celestial_star.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable("item.codex_spellbrew.celestial_star.hint").withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
    }
}
