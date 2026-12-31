package com.tac5studios.codexspellbrew.compat;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.NotNull;

/** How recipes are read and sent. */
public final class Recipes {
    public static <T extends Recipe<?>> RecipeSerializer<T> serializer(MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> stream) {
        return new RecipeSerializer<>() {
            @Override
            public @NotNull MapCodec<T> codec() {
                return codec;
            }

            @Override
            @SuppressWarnings({"deprecation", "RedundantSuppression"}) // the game still needs it
            public @NotNull StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
                return stream;
            }
        };
    }

    /** A recipe with nothing in its file. */
    public static <T extends Recipe<?>> RecipeSerializer<T> serializer(T recipe) {
        return serializer(MapCodec.unit(recipe), StreamCodec.unit(recipe));
    }

    private Recipes() {
    }
}
