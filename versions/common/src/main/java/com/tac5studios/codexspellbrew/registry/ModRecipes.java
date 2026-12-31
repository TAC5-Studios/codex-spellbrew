package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.compat.Recipes;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.cauldron.BrewingRecipe;
import com.tac5studios.codexspellbrew.grimoire.GrimoireRecipe;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternRecipe;
import com.tac5studios.codexspellbrew.warp.WarpPadRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, CodexSpellbrew.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CodexSpellbrew.MOD_ID);

    /** Arcane Cauldron recipes: data/(namespace)/recipe/*.json with type codex_spellbrew:arcane_brewing. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<BrewingRecipe>> BREWING = TYPES.register("arcane_brewing", RecipeType::simple);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BrewingRecipe>> BREWING_SERIALIZER =
            SERIALIZERS.register("arcane_brewing", () -> Recipes.serializer(BrewingRecipe.CODEC, BrewingRecipe.STREAM_CODEC));

    /** Crafting recipes only a Grimoire reader can use. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<GrimoireRecipe>> GRIMOIRE_SERIALIZER =
            SERIALIZERS.register("grimoire_crafting", () -> Recipes.serializer(GrimoireRecipe.CODEC, GrimoireRecipe.STREAM_CODEC));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<WarpPadRecipe>> WARP_PAD_SERIALIZER =
            SERIALIZERS.register("warp_pad", () -> Recipes.serializer(new WarpPadRecipe()));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MaterialLecternRecipe>> LECTERN_SERIALIZER =
            SERIALIZERS.register("lectern", () -> Recipes.serializer(new MaterialLecternRecipe()));

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        SERIALIZERS.register(modBus);
    }

    private ModRecipes() {
    }
}
