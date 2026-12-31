package com.tac5studios.codexspellbrew.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.function.Function;
import java.util.function.Supplier;

/** Something kept with a level. */
public abstract class Kept extends SavedData {
    protected abstract CompoundTag write(CompoundTag tag);

    public static <T extends Kept> T of(ServerLevel level, String file, Supplier<T> make, Function<CompoundTag, T> read) {
        return level.getDataStorage().computeIfAbsent(new SavedDataType<>(file, make, CompoundTag.CODEC.xmap(read, kept -> kept.write(new CompoundTag()))));
    }
}
