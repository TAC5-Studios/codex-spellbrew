package com.tac5studios.codexspellbrew.cauldron;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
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
public record BrewingRecipe(List<Ingredient> parts, ItemStack result) implements Recipe<CraftingInput> {
    public static final int SIZE = 9;

    @Override
    public boolean matches(CraftingInput input, @NotNull Level level) {
        return input.ingredientCount() == SIZE && RecipeMatcher.findMatches(input.items(), parts) != null;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
        return result.copy();
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return result;
    }

    @Override
    public @NotNull NonNullList<Ingredient> getIngredients() {
        return NonNullList.copyOf(parts);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= SIZE;
    }

    /** Keeps the recipes out of the vanilla recipe book: potions are for players to discover. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.BREWING_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return ModRecipes.BREWING.get();
    }

    public static class Serializer implements RecipeSerializer<BrewingRecipe> {
        private static final Codec<List<Ingredient>> PARTS = Ingredient.CODEC_NONEMPTY.listOf(SIZE, SIZE);

        private static final MapCodec<BrewingRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                PARTS.fieldOf("ingredients").forGetter(BrewingRecipe::parts),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(BrewingRecipe::result)
        ).apply(inst, BrewingRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, BrewingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(SIZE)), BrewingRecipe::parts,
                ItemStack.STREAM_CODEC, BrewingRecipe::result,
                BrewingRecipe::new);

        @Override
        public @NotNull MapCodec<BrewingRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, BrewingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
