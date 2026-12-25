package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Shoulders;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/** Which dragonlings sit on a player's shoulders, or -1 for none. */
public record ShoulderPets(UUID player, int left, int right) implements CustomPacketPayload {
    public static final Type<ShoulderPets> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "shoulder_pets"));
    private static final StreamCodec<ByteBuf, ShoulderPets> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, ShoulderPets::player, ByteBufCodecs.INT, ShoulderPets::left,
            ByteBufCodecs.INT, ShoulderPets::right, ShoulderPets::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (news, context) -> Shoulders.learn(news));
    }

    @Override
    public @NotNull Type<ShoulderPets> type() {
        return TYPE;
    }
}
