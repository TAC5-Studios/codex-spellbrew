package com.tac5studios.codexspellbrew;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum Tier implements StringRepresentable {
    COMMON("common", 0xFFFFFF),
    RARE("rare", 0x5599FF),
    EPIC("epic", 0xAA55FF),
    LEGENDARY("legendary", 0xFFAA00),
    S_CLASS("s_class", 0xDC143C),
    GOD("god", 0x55FFFF);

    public static final Codec<Tier> CODEC = StringRepresentable.fromEnum(Tier::values);
    public static final StreamCodec<ByteBuf, Tier> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Tier::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Tier::ordinal);

    private final String id;
    private final TextColor color;

    Tier(String id, int rgb) {
        this.id = id;
        this.color = TextColor.fromRgb(rgb);
    }

    public String id() {
        return id;
    }

    /** What configs and commands call it. */
    public String word() {
        return this == GOD ? "divine" : id;
    }

    @Override
    public @NotNull String getSerializedName() {
        return id;
    }

    public TextColor color() {
        return color;
    }

    /** The tier name in its own colour. */
    public Component displayName() {
        return Component.translatable("tier.codex_spellbrew." + id).withStyle(s -> s.withColor(color));
    }
}
