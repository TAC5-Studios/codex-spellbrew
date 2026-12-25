package com.tac5studios.codexspellbrew.warp;

import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/** Warp pads out of any block that isn't wood and has a slab or a pressure plate of its own: three of those, Essence of Magic, three of the block. */
public class WarpPadRecipe extends CustomRecipe {
    private static final int MADE = 2;
    /** Blocks whose slab or plate goes by another name. */
    private static final Map<Item, Item> TOPS = Map.of(
            Items.COPPER_BLOCK, Items.CUT_COPPER_SLAB,
            Items.GOLD_BLOCK, Items.LIGHT_WEIGHTED_PRESSURE_PLATE,
            Items.IRON_BLOCK, Items.HEAVY_WEIGHTED_PRESSURE_PLATE,
            Items.AMETHYST_BLOCK, Items.AMETHYST_SHARD);

    public WarpPadRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (input.width() != 3 || input.height() != 3 || !input.getItem(3).isEmpty() || !input.getItem(5).isEmpty() || !input.getItem(4).is(ModItems.ESSENCE_OF_MAGIC.get())) {
            return false;
        }
        Item top = input.getItem(0).getItem();
        Item bottom = input.getItem(6).getItem();
        for (int i = 0; i < 3; i++) {
            if (!input.getItem(i).is(top) || !input.getItem(6 + i).is(bottom)) {
                return false;
            }
        }
        return bottom instanceof BlockItem block && fits(block.getBlock()) && isTopOf(top, bottom);
    }

    private static boolean fits(Block block) {
        BlockState state = block.defaultBlockState();
        return !(block instanceof EntityBlock) && !state.is(BlockTags.MINEABLE_WITH_AXE) && !state.is(BlockTags.PLANKS) && !state.is(BlockTags.LOGS)
                && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    private static boolean isTopOf(Item top, Item block) {
        Item known = TOPS.get(block);
        if (known != null) {
            return top == known;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(block);
        ResourceLocation topId = BuiltInRegistries.ITEM.getKey(top);
        if (!id.getNamespace().equals(topId.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        for (String base : new String[]{path, cut(path, "_block"), cut(path, "s"), cut(path, "_tiles") + "_tile"}) {
            if (topId.getPath().equals(base + "_slab") || topId.getPath().equals(base + "_pressure_plate")) {
                return true;
            }
        }
        return false;
    }

    private static String cut(String path, String end) {
        return path.endsWith(end) ? path.substring(0, path.length() - end.length()) : path;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
        return input.getItem(6).getItem() instanceof BlockItem block ? WarpPadBlock.of(block.getBlock(), MADE) : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.WARP_PAD_SERIALIZER.get();
    }
}
