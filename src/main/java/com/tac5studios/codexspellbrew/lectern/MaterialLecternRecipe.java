package com.tac5studios.codexspellbrew.lectern;

import com.tac5studios.codexspellbrew.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import org.jetbrains.annotations.NotNull;

/** The game's own lectern pattern, for every slab that isn't wood. */
public class MaterialLecternRecipe extends CustomRecipe {
    private static final int[] SLABS = {0, 1, 2, 7};
    private static final int[] EMPTY = {3, 5, 6, 8};

    public MaterialLecternRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (input.width() != 3 || input.height() != 3 || !input.getItem(4).is(Items.BOOKSHELF)) {
            return false;
        }
        ItemStack slab = input.getItem(0);
        if (slab.is(ItemTags.WOODEN_SLABS) || !(slab.getItem() instanceof BlockItem block) || !(block.getBlock() instanceof SlabBlock)) {
            return false;
        }
        for (int i : SLABS) {
            if (!input.getItem(i).is(slab.getItem())) {
                return false;
            }
        }
        for (int i : EMPTY) {
            if (!input.getItem(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** The whole block a slab is cut from; the slab itself when nothing matches. */
    private static Block whole(Block slab) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(slab);
        String base = id.getPath().replaceFirst("_slab$", "");
        for (String path : new String[]{base, base + "s", base + "_block"}) {
            Block block = BuiltInRegistries.BLOCK.getOptional(id.withPath(path)).orElse(Blocks.AIR);
            if (block != Blocks.AIR && block != slab) {
                return block;
            }
        }
        return slab;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
        return input.getItem(0).getItem() instanceof BlockItem slab ? MaterialLecternBlock.of(whole(slab.getBlock()), 1) : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.LECTERN_SERIALIZER.get();
    }
}
