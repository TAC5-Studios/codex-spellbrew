package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.effect.GodSpells;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/** The key was pressed for one of the God enchants someone wears. */
public record GodCall(String enchant) implements CustomPacketPayload {
    public static final Type<GodCall> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "god_call"));
    private static final StreamCodec<ByteBuf, GodCall> CODEC = ByteBufCodecs.stringUtf8(64).map(GodCall::new, GodCall::enchant);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (call, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                GodSpells.call(player, call.enchant);
            }
        });
    }

    @Override
    public @NotNull Type<GodCall> type() {
        return TYPE;
    }
}
