package com.tac5studios.codexspellbrew.grimoire;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.config.MagusSettings;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A crafting recipe only a player who has read a Grimoire can use, at a crafting table.
 * The recipe book, recipe viewers and machines see nothing in it; only the Grimoire shows what it takes.
 */
public final class GrimoireRecipe extends CustomRecipe {
    /** Whoever the crafting table is working out a result for right now. */
    private static final ThreadLocal<Player> CRAFTER = new ThreadLocal<>();

    private final ShapedRecipePattern pattern;
    private final ItemStack result;

    public GrimoireRecipe(ShapedRecipePattern pattern, ItemStack result) {
        super(CraftingBookCategory.MISC);
        this.pattern = pattern;
        this.result = result;
    }

    public static void craftingFor(@Nullable Player player) {
        if (player == null) {
            CRAFTER.remove();
        } else {
            CRAFTER.set(player);
        }
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (!pattern.matches(input)) {
            return false;
        }
        // Taking the result asks again, and by then the game itself knows who is crafting.
        Player crafter = CRAFTER.get() != null ? CRAFTER.get() : CommonHooks.getCraftingPlayer();
        return !MagusSettings.lockCrafting || crafter != null && Discoveries.hasRead(crafter);
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, HolderLookup.@NotNull Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= pattern.width() && height >= pattern.height();
    }

    /** For the Grimoire: three rows of three. */
    public NonNullList<Ingredient> shown() {
        return pattern.ingredients();
    }

    public ItemStack makes() {
        return result;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.GRIMOIRE_SERIALIZER.get();
    }

    public static final class Serializer implements RecipeSerializer<GrimoireRecipe> {
        private static final MapCodec<GrimoireRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
                ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
        ).apply(inst, GrimoireRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, GrimoireRecipe> STREAM_CODEC = StreamCodec.composite(
                ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.pattern,
                ItemStack.STREAM_CODEC, recipe -> recipe.result,
                GrimoireRecipe::new);

        @Override
        public @NotNull MapCodec<GrimoireRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, GrimoireRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
