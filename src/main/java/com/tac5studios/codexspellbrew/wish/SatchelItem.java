package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Holds everything one potion needs. Opening it pours it all out. */
public class SatchelItem extends Item {
    public SatchelItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack satchel = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            List<ItemStack> inside = satchel.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().map(ItemStack::copy).toList();
            satchel.shrink(1);
            inside.forEach(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1, 0.9F);
        }
        return InteractionResultHolder.sidedSuccess(satchel, level.isClientSide());
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        Item potion = stack.get(ModComponents.BREWS.get());
        if (potion != null) {
            lines.add(Component.translatable(getDescriptionId() + ".brews", new ItemStack(potion).getHoverName()).withStyle(ChatFormatting.BLUE));
        }
    }
}
