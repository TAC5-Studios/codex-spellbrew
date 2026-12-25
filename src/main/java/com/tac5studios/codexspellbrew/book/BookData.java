package com.tac5studios.codexspellbrew.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.BookSettings;
import com.tac5studios.codexspellbrew.drop.ShardRoller;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

import java.util.List;

/** What an enchant book holds. The tier is the item itself. Chances are percent. */
public record BookData(ResourceLocation enchant, int level, int application, int ascension, int attempts) {
    public static final Codec<BookData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ResourceLocation.CODEC.fieldOf("enchant").forGetter(BookData::enchant),
            Codec.intRange(1, 255).fieldOf("level").forGetter(BookData::level),
            Codec.intRange(0, 100).fieldOf("application").forGetter(BookData::application),
            Codec.intRange(0, 100).fieldOf("ascension").forGetter(BookData::ascension),
            Codec.intRange(1, 100).fieldOf("attempts").forGetter(BookData::attempts)
    ).apply(inst, BookData::new));

    public static final StreamCodec<ByteBuf, BookData> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, BookData::enchant,
            ByteBufCodecs.VAR_INT, BookData::level,
            ByteBufCodecs.VAR_INT, BookData::application,
            ByteBufCodecs.VAR_INT, BookData::ascension,
            ByteBufCodecs.VAR_INT, BookData::attempts,
            BookData::new);

    public BookData withAttempts(int left) {
        return new BookData(enchant, level, application, ascension, left);
    }

    /** A fresh book of the given enchant and level with rolled chances. God books always succeed. */
    public static BookData roll(SpellEnchant enchant, int level, RandomSource random) {
        if (enchant.start() == Tier.GOD) {
            return new BookData(enchant.id(), level, 100, 0, BookSettings.attempts);
        }
        return new BookData(enchant.id(), level,
                ShardRoller.rollPercent(BookSettings.application, random),
                ShardRoller.rollPercent(BookSettings.ascension, random),
                BookSettings.attempts);
    }

    /** A random enchant and level for this tier, or null when the tier has no enchants. */
    public static BookData rollAny(Tier tier, RandomSource random) {
        List<SpellEnchant> pool = SpellEnchant.ofTier(tier);
        if (pool.isEmpty()) {
            return null;
        }
        SpellEnchant enchant = pool.get(random.nextInt(pool.size()));
        int low = enchant.lowestLevel(tier);
        return roll(enchant, low + random.nextInt(enchant.highestLevel(tier) - low + 1), random);
    }
}
