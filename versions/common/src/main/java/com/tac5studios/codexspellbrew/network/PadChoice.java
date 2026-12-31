package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.warp.WarpPads;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/** Where the player wants to go, or, when that is the pad they stand on, what it is called from now on. */
public record PadChoice(BlockPos here, BlockPos there, String name) implements CustomPacketPayload {
    public static final Type<PadChoice> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "pad_choice"));
    private static final StreamCodec<ByteBuf, PadChoice> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PadChoice::here, BlockPos.STREAM_CODEC, PadChoice::there, ByteBufCodecs.stringUtf8(128), PadChoice::name, PadChoice::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (choice, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                if (choice.here.equals(choice.there)) {
                    WarpPads.rename(player, choice.here, choice.name);
                } else {
                    WarpPads.warp(player, choice.here, choice.there);
                }
            }
        });
    }

    @Override
    public @NotNull Type<PadChoice> type() {
        return TYPE;
    }
}
