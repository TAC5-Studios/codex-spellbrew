package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Dragon;
import com.tac5studios.codexspellbrew.wish.Wings;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/** Whose wings someone wears, or -1 for none, and whether wings carry anyone on this server. */
public record WingsWorn(UUID wearer, int dragon, boolean fly) implements CustomPacketPayload {
    public static final Type<WingsWorn> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "wings_worn"));
    private static final StreamCodec<ByteBuf, WingsWorn> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, WingsWorn::wearer, ByteBufCodecs.INT, WingsWorn::dragon, ByteBufCodecs.BOOL, WingsWorn::fly, WingsWorn::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (news, context) -> Wings.learn(news.wearer, news.dragon < 0 ? null : Dragon.byNumber(news.dragon), news.fly));
    }

    @Override
    public @NotNull Type<WingsWorn> type() {
        return TYPE;
    }
}
