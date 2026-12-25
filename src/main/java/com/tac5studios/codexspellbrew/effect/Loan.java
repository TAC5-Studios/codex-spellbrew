package com.tac5studios.codexspellbrew.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** An enchant Spellthief borrowed, and the clock time it goes back. */
public record Loan(ResourceLocation enchant, int level, long until) {
    public static final Codec<Loan> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.fieldOf("enchant").forGetter(Loan::enchant),
            Codec.intRange(1, 255).fieldOf("level").forGetter(Loan::level),
            Codec.LONG.fieldOf("until").forGetter(Loan::until)
    ).apply(inst, Loan::new));

    public static final StreamCodec<ByteBuf, Loan> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, Loan::enchant,
            ByteBufCodecs.VAR_INT, Loan::level,
            ByteBufCodecs.VAR_LONG, Loan::until,
            Loan::new);

    public boolean over() {
        return System.currentTimeMillis() >= until;
    }

    public int secondsLeft() {
        return (int) Math.max(0, (until - System.currentTimeMillis() + 999) / 1000);
    }
}
