package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.WishScreen;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Aurelios is ready to talk. No wishes means the talk is over, "farewell" alone that the wish is already granted.
 *
 * @param number tells one talk from the next
 */
public record WishOffer(int number, List<String> wishes) implements CustomPacketPayload {
    public static final Type<WishOffer> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "wish_offer"));
    private static final StreamCodec<ByteBuf, WishOffer> CODEC = StreamCodec.composite(ByteBufCodecs.INT, WishOffer::number,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64)), WishOffer::wishes, WishOffer::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (offer, context) -> WishScreen.offered(offer));
    }

    @Override
    public @NotNull Type<WishOffer> type() {
        return TYPE;
    }
}
