package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.cauldron.BrewingRecipe;
import com.tac5studios.codexspellbrew.grimoire.GrimoireRecipe;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternRecipe;
import com.tac5studios.codexspellbrew.warp.WarpPadRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, CodexSpellbrew.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CodexSpellbrew.MOD_ID);

    /** Arcane Cauldron recipes: data/(namespace)/recipe/*.json with type codex_spellbrew:arcane_brewing. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<BrewingRecipe>> BREWING = TYPES.register("arcane_brewing", RecipeType::simple);
    public static final DeferredHolder<RecipeSerializer<?>, BrewingRecipe.Serializer> BREWING_SERIALIZER =
            SERIALIZERS.register("arcane_brewing", BrewingRecipe.Serializer::new);

    /** Crafting recipes only a Grimoire reader can use. */
    public static final DeferredHolder<RecipeSerializer<?>, GrimoireRecipe.Serializer> GRIMOIRE_SERIALIZER =
            SERIALIZERS.register("grimoire_crafting", GrimoireRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<WarpPadRecipe>> WARP_PAD_SERIALIZER =
            SERIALIZERS.register("warp_pad", () -> new SimpleCraftingRecipeSerializer<>(WarpPadRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<MaterialLecternRecipe>> LECTERN_SERIALIZER =
            SERIALIZERS.register("lectern", () -> new SimpleCraftingRecipeSerializer<>(MaterialLecternRecipe::new));

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        SERIALIZERS.register(modBus);
    }

    private ModRecipes() {
    }
}
