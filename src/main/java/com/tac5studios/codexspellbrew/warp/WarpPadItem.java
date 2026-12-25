package com.tac5studios.codexspellbrew.warp;

import com.tac5studios.codexspellbrew.config.TowerSettings;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class WarpPadItem extends BlockItem {
    public WarpPadItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return WarpPadBlock.name(stack.getOrDefault(ModComponents.MATERIAL.get(), Blocks.STONE));
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable("item.codex_spellbrew.warp_pad.use", TowerSettings.padRange).withStyle(ChatFormatting.BLUE));
        super.appendHoverText(stack, context, lines, flag);
    }
}
