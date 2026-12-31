package com.tac5studios.codexspellbrew.wish;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.IntFunction;

/** The ten Divine dragons, as wings and as small companions. */
public enum Dragon implements StringRepresentable {
    OUROBOROS(0xF0BC40, 0x9A6A18),
    BAHAMUT(0x5A2A7C, 0xFF9A3C),
    LEVIATHAN(0x2AA0C4, 0x5CE8FF),
    TIAMAT(0x54546A, 0xFF8A20),
    FAFNIR(0xC8942C, 0x5A3A10),
    QUETZALCOATL(0x2CC8B8, 0xE23A2E),
    NIDHOGGR(0x2A3A20, 0x74FF4C),
    JORMUNGANDR(0x38B088, 0xB8F0C4),
    APOPHIS(0x7A0E18, 0xFF3A2A),
    VRITRA(0xB8965C, 0x5C4426);

    public static final Codec<Dragon> CODEC = StringRepresentable.fromEnum(Dragon::values);
    private static final IntFunction<Dragon> BY_ID = ByIdMap.continuous(Dragon::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
    public static final StreamCodec<ByteBuf, Dragon> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, Dragon::ordinal);

    private final int color;
    private final int accent;

    Dragon(int color, int accent) {
        this.color = color;
        this.accent = accent;
    }

    public int color() {
        return color;
    }

    public int accent() {
        return accent;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("dragon.codex_spellbrew." + id());
    }

    public static Dragon byNumber(int number) {
        return BY_ID.apply(number);
    }

    @Nullable
    public static Dragon byId(String id) {
        for (Dragon dragon : values()) {
            if (dragon.id().equals(id)) {
                return dragon;
            }
        }
        return null;
    }

    @Override
    public @NotNull String getSerializedName() {
        return id();
    }
}
