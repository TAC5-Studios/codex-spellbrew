package com.tac5studios.codexspellbrew.item;

import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.network.GrimoirePages;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** The Magus's book. The pages belong to the reader, not to the copy. */
@SuppressWarnings("resource") // levels are the game's to close
public class GrimoireItem extends Item {
    public GrimoireItem(Properties properties) {
        super(properties);
    }

    /** Opens it at the reader's own discoveries. The first time also teaches the three recipes. */
    public static void read(ServerPlayer reader) {
        if (Discoveries.read(reader)) {
            reader.displayClientMessage(Component.translatable("message.codex_spellbrew.grimoire_read").withStyle(ChatFormatting.AQUA), true);
        }
        GrimoirePages.open(reader);
        reader.level().playSound(null, reader, ModSounds.GRIMOIRE_OPEN.get(), SoundSource.PLAYERS, 0.8F, 1);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        if (player instanceof ServerPlayer reader) {
            read(reader);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.BLUE));
    }
}
