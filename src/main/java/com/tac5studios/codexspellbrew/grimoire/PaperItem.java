package com.tac5studios.codexspellbrew.grimoire;

import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** A paper that goes into the Grimoire its reader carries. */
abstract class PaperItem extends Item {
    PaperItem(Properties properties) {
        super(properties);
    }

    /** True when the paper is used up. */
    abstract boolean put(ServerPlayer reader, ItemStack paper);

    static void tell(Player player, Component text) {
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.AQUA), true);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack paper = player.getItemInHand(hand);
        if (player instanceof ServerPlayer reader) {
            if (!player.getInventory().contains(stack -> stack.is(ModItems.GRIMOIRE.get()))) {
                tell(player, Component.translatable("message.codex_spellbrew.needs_grimoire"));
            } else if (put(reader, paper)) {
                player.awardStat(Stats.ITEM_USED.get(this));
                paper.consume(1, player);
            }
        }
        return InteractionResultHolder.sidedSuccess(paper, level.isClientSide());
    }
}
