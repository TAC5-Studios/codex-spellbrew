package com.tac5studios.codexspellbrew.cauldron;

import com.tac5studios.codexspellbrew.compat.Made;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.PlacementInfo;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.RecipeMatcher;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** Nine ingredients in any order make one potion. */
public record BrewingRecipe(List<Ingredient> parts, Made made) implements Recipe<CraftingInput> {
    public static final int SIZE = 9;
    public static final MapCodec<BrewingRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Ingredient.CODEC.listOf(SIZE, SIZE).fieldOf("ingredients").forGetter(BrewingRecipe::parts),
            Made.CODEC.fieldOf("result").forGetter(BrewingRecipe::made)
    ).apply(inst, BrewingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BrewingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(SIZE)), BrewingRecipe::parts,
            Made.STREAM_CODEC, BrewingRecipe::made,
            BrewingRecipe::new);

    public ItemStack result() {
        return made.get();
    }

    @Override
    public boolean matches(CraftingInput input, @NotNull Level level) {
        return input.ingredientCount() == SIZE && RecipeMatcher.findMatches(input.items(), parts) != null;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
        return made.get();
    }

    /** Keeps the recipes out of the vanilla recipe book: potions are for players to discover. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public @NotNull String group() {
        return "";
    }

    @Override
    public @NotNull RecipeSerializer<BrewingRecipe> getSerializer() {
        return ModRecipes.BREWING_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<BrewingRecipe> getType() {
        return ModRecipes.BREWING.get();
    }

    @Override
    public @NotNull PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public @NotNull RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    /** Everything that fits this part, as real items: a potion comes with what is in it. */
    public static List<ItemStack> fitting(Ingredient part, Level level) {
        return part.display().resolveForStacks(SlotDisplayContext.fromLevel(level));
    }
}
