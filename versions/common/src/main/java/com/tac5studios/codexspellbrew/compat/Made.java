package com.tac5studios.codexspellbrew.compat;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** What a recipe makes. */
public record Made(ItemStack stack) {
    public static final Codec<Made> CODEC = ItemStack.STRICT_CODEC.xmap(Made::new, Made::stack);
    public static final StreamCodec<RegistryFriendlyByteBuf, Made> STREAM_CODEC = ItemStack.STREAM_CODEC.map(Made::new, Made::stack);

    public ItemStack get() {
        return stack.copy();
    }
}
