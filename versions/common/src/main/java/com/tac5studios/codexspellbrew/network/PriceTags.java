package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.magus.Purse;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/** What the server's economy calls the prices in the open trade screen. */
public record PriceTags(Map<Integer, Component> tags) implements CustomPacketPayload {
    public static final Type<PriceTags> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "price_tags"));
    private static final StreamCodec<RegistryFriendlyByteBuf, Map<Integer, Component>> TAGS = ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_INT, ComponentSerialization.STREAM_CODEC, 256);
    private static final StreamCodec<RegistryFriendlyByteBuf, PriceTags> CODEC = TAGS.map(PriceTags::new, PriceTags::tags);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (news, context) -> Purse.learn(news.tags));
    }

    @Override
    public @NotNull Type<PriceTags> type() {
        return TYPE;
    }
}
