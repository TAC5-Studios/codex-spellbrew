package com.tac5studios.codexspellbrew.lectern;

import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

public class MaterialLecternItem extends BlockItem {
    public MaterialLecternItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public @NotNull Component getName(@NotNull ItemStack stack) {
        return MaterialLecternBlock.name(stack.getOrDefault(ModComponents.MATERIAL.get(), Blocks.STONE));
    }
}
