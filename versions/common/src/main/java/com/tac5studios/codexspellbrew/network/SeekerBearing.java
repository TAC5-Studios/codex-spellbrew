package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.SeekerNeedle;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/** Which way the nearest star lies, as a compass heading, and how close it is from 0 to 1. Below 0 there is none. */
public record SeekerBearing(float heading, float close) implements CustomPacketPayload {
    public static final Type<SeekerBearing> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "seeker_bearing"));
    private static final StreamCodec<ByteBuf, SeekerBearing> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, SeekerBearing::heading, ByteBufCodecs.FLOAT, SeekerBearing::close, SeekerBearing::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (bearing, context) -> SeekerNeedle.point(bearing.heading, bearing.close));
    }

    @Override
    public @NotNull Type<SeekerBearing> type() {
        return TYPE;
    }
}
