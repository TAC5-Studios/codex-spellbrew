package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Shoulders;
import com.tac5studios.codexspellbrew.wish.Wings;
import com.tac5studios.codexspellbrew.wish.WishTalk;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/**
 * What the player says to Aurelios.
 *
 * @param wish  the wish, "farewell" to send him away, "here" for any touch of his menu, "pockets" to look into the Deep Pockets, "wings_off" to take off dragon wings,
 *              or "pet_down" to set down a dragonling
 * @param slot  the inventory slot of the item it is about, or -1
 * @param text  the name to write
 * @param color the first colour
 * @param other the second colour
 */
public record WishSpoken(String wish, int slot, String text, int color, int other) implements CustomPacketPayload {
    public static final String FAREWELL = "farewell";
    public static final String HERE = "here";
    public static final String WINGS_OFF = "wings_off";
    public static final String PET_DOWN = "pet_down";
    public static final String POCKETS = "pockets";
    public static final Type<WishSpoken> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "wish_spoken"));
    private static final StreamCodec<ByteBuf, WishSpoken> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(64), WishSpoken::wish, ByteBufCodecs.VAR_INT, WishSpoken::slot,
            ByteBufCodecs.stringUtf8(256), WishSpoken::text, ByteBufCodecs.INT, WishSpoken::color, ByteBufCodecs.INT, WishSpoken::other, WishSpoken::new);

    public static WishSpoken only(String word) {
        return new WishSpoken(word, 0, "", 0, 0);
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (spoken, context) -> {
            if (context.player() instanceof ServerPlayer player) {
                switch (spoken.wish) {
                    case POCKETS -> Blessings.openPockets(player);
                    case WINGS_OFF -> Wings.takeOff(player);
                    case PET_DOWN -> Shoulders.setDown(player, null);
                    default -> WishTalk.hear(player, spoken);
                }
            }
        });
    }

    @Override
    public @NotNull Type<WishSpoken> type() {
        return TYPE;
    }
}
