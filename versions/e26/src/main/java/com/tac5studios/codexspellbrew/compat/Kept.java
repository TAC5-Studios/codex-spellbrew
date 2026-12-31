package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Something kept with a level. */
public abstract class Kept extends SavedData {
    protected abstract CompoundTag write(CompoundTag tag);

    public static <T extends Kept> T of(ServerLevel level, String file, Supplier<T> make, Function<CompoundTag, T> read) {
        Identifier id = Identifier.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, file.replace(CodexSpellbrew.MOD_ID + "_", ""));
        return level.getDataStorage().computeIfAbsent(new SavedDataType<>(id, () -> {
            CompoundTag old = older(level, file);
            return old == null ? make.get() : read.apply(old);
        }, CompoundTag.CODEC.xmap(read, kept -> kept.write(new CompoundTag()))));
    }

    /** What a world from before 26.1 kept, which had its files in another place. */
    private static CompoundTag older(ServerLevel level, String file) {
        Path world = level.getServer().getWorldPath(LevelResource.ROOT);
        Path here = DimensionType.getStorageFolder(level.dimension(), world);
        for (Path place : level.dimension() == Level.OVERWORLD ? List.of(world, here) : List.of(here)) {
            Path old = place.resolve("data").resolve(file + ".dat");
            if (Files.isRegularFile(old)) {
                try {
                    return NbtIo.readCompressed(old, NbtAccounter.unlimitedHeap()).getCompoundOrEmpty("data");
                } catch (IOException e) {
                    CodexSpellbrew.LOGGER.error("Can't read {}", old, e);
                }
            }
        }
        return null;
    }
}
