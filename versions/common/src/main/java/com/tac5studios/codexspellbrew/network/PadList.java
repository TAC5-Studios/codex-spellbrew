package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.WarpPadScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** The pad a player stands on and all it reaches. */
public record PadList(BlockPos here, Component name, boolean mayRename, List<Pad> others) implements CustomPacketPayload {
    public record Pad(BlockPos pos, Component name) {
        private static final StreamCodec<RegistryFriendlyByteBuf, Pad> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Pad::pos, ComponentSerialization.STREAM_CODEC, Pad::name, Pad::new);
    }

    public static final Type<PadList> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "pad_list"));
    private static final StreamCodec<RegistryFriendlyByteBuf, PadList> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PadList::here,
            ComponentSerialization.STREAM_CODEC, PadList::name,
            ByteBufCodecs.BOOL, PadList::mayRename,
            Pad.CODEC.apply(ByteBufCodecs.list()), PadList::others,
            PadList::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (list, context) -> WarpPadScreen.open(list));
    }

    @Override
    public @NotNull Type<PadList> type() {
        return TYPE;
    }
}
