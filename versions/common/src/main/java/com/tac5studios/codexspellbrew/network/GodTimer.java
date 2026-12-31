package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.GodKey;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/** Tells a player how many seconds one of their God enchants still needs, for the wheel. */
public record GodTimer(String enchant, int seconds) implements CustomPacketPayload {
    public static final Type<GodTimer> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "god_timer"));
    private static final StreamCodec<ByteBuf, GodTimer> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), GodTimer::enchant, ByteBufCodecs.VAR_INT, GodTimer::seconds, GodTimer::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (timer, context) -> GodKey.remember(timer.enchant, timer.seconds));
    }

    @Override
    public @NotNull Type<GodTimer> type() {
        return TYPE;
    }
}
