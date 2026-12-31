package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

/** Fills a shelf in a world that is still being made, where it can't tell anyone about it. */
public final class Shelves {
    public static void fill(ChiseledBookShelfBlockEntity shelf, NonNullList<ItemStack> books, HolderLookup.Provider registries) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        ContainerHelper.saveAllItems(out, books);
        shelf.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, out.buildResult()));
    }

    private Shelves() {
    }
}
