package com.tac5studios.codexspellbrew.item;

import com.tac5studios.codexspellbrew.client.GuideScreen;
import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.registry.ModItems;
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
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** How everything works. Every player gets one the first time they join. */
@SuppressWarnings("resource") // levels are the game's to close
public class GuideBookItem extends Item {
    public GuideBookItem(Properties properties) {
        super(properties);
    }

    public static void read(Player player) {
        if (player.level().isClientSide()) {
            GuideScreen.open();
        } else {
            player.level().playSound(null, player, ModSounds.GRIMOIRE_OPEN.get(), SoundSource.PLAYERS, 0.7F, 1.12F);
        }
    }

    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (Features.guideOnJoin && event.getEntity() instanceof ServerPlayer player && Discoveries.firstGuide(player)) {
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.GUIDE_BOOK.get()));
        }
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        read(player);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
