package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.WishScreen;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/** Whether the wish came true, and what he says to it. */
public record WishAnswer(boolean granted, Component says) implements CustomPacketPayload {
    public static final Type<WishAnswer> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "wish_answer"));
    private static final StreamCodec<RegistryFriendlyByteBuf, WishAnswer> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, WishAnswer::granted,
            ComponentSerialization.STREAM_CODEC, WishAnswer::says, WishAnswer::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (answer, context) -> WishScreen.answered(answer));
    }

    @Override
    public @NotNull Type<WishAnswer> type() {
        return TYPE;
    }
}
