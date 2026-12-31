package com.tac5studios.codexspellbrew.wish;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.fml.loading.FMLEnvironment;

/** A name Aurelios wrote on an item: two colours flowing through it. */
public record StarName(String text, int from, int to) {
    public static final int LONGEST = 40;
    public static final Codec<StarName> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("text").forGetter(StarName::text),
            Codec.INT.fieldOf("from").forGetter(StarName::from),
            Codec.INT.fieldOf("to").forGetter(StarName::to)).apply(inst, StarName::new));
    public static final StreamCodec<ByteBuf, StarName> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, StarName::text, ByteBufCodecs.INT, StarName::from, ByteBufCodecs.INT, StarName::to, StarName::new);
    public static final double PER_LETTER = 0.11;
    private static final double PER_MS = 0.0011;

    /** Moves on the client; anywhere else, as in chat, the colours stand still. */
    public Component shown() {
        return flowing(text, from, to, FMLEnvironment.dist.isClient() ? Util.getMillis() * PER_MS : 0);
    }

    public static MutableComponent flowing(String text, int from, int to, double time) {
        MutableComponent out = Component.empty();
        int[] letters = text.codePoints().toArray();
        for (int i = 0; i < letters.length; i++) {
            int color = mix(from, to, 0.5 + 0.5 * Math.sin(i * PER_LETTER * Math.PI - time * Math.PI));
            out.append(Component.literal(Character.toString(letters[i])).withStyle(s -> s.withColor(color).withItalic(false)));
        }
        return out;
    }

    private static int mix(int a, int b, double k) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int from = a >> shift & 255;
            int to = b >> shift & 255;
            out |= (int) Math.round(from + (to - from) * k) << shift;
        }
        return out;
    }
}
