package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/** The reader has watched this page fill itself in, so it won't do it again. */
public record PageSeen(String page) implements CustomPacketPayload {
    public static final Type<PageSeen> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "page_seen"));
    private static final StreamCodec<ByteBuf, PageSeen> CODEC = ByteBufCodecs.stringUtf8(128).map(PageSeen::new, PageSeen::page);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (seen, context) -> Discoveries.seen(context.player(), seen.page));
    }

    @Override
    public @NotNull Type<PageSeen> type() {
        return TYPE;
    }
}
