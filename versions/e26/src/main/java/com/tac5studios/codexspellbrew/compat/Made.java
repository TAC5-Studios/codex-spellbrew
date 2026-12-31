package com.tac5studios.codexspellbrew.compat;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/** What a recipe makes. Recipes are read before items know their components, so it only becomes a real stack when it is needed. */
public record Made(ItemStackTemplate stack) {
    public static final Codec<Made> CODEC = ItemStackTemplate.CODEC.xmap(Made::new, Made::stack);
    public static final StreamCodec<RegistryFriendlyByteBuf, Made> STREAM_CODEC = ItemStackTemplate.STREAM_CODEC.map(Made::new, Made::stack);

    public ItemStack get() {
        return stack.create();
    }
}
