package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import org.jetbrains.annotations.NotNull;

/** A crafting recipe with rules of its own. */
public abstract class SpellRecipe extends CustomRecipe {
    protected SpellRecipe() {
        super(CraftingBookCategory.MISC);
    }

    protected abstract ItemStack make(CraftingInput input);

    @Override
    public final @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
        return make(input);
    }
}
