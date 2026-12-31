package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;
import java.util.function.Supplier;

/** Something kept with a level. */
public abstract class Kept extends SavedData {
    protected abstract CompoundTag write(CompoundTag tag);

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        return write(tag);
    }

    public static <T extends Kept> T of(ServerLevel level, String file, Supplier<T> make, Function<CompoundTag, T> read) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(make, (tag, registries) -> read.apply(tag)), file);
    }
}
