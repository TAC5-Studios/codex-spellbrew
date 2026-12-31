package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

/** Fills a shelf in a world that is still being made, where it can't tell anyone about it. */
public final class Shelves {
    public static void fill(ChiseledBookShelfBlockEntity shelf, NonNullList<ItemStack> books, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, books, registries);
        shelf.loadWithComponents(tag, registries);
    }

    private Shelves() {
    }
}
