package com.tac5studios.codexspellbrew.compat;

import com.mojang.serialization.Dynamic;
import com.mojang.serialization.MapCodec;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/** Things as saved data. */
public final class Nbt {
    /** The data version an item was saved in. The 1.21.1 jar doesn't write it. */
    private static final String MADE_IN = "DataVersion";
    private static final int MC_1_21_1 = 3955;
    private static final MapCodec<CompoundTag> WHOLE = MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    public static Tag save(ItemStack stack, HolderLookup.Provider registries) {
        Tag tag = ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow();
        if (tag instanceof CompoundTag item) {
            item.putInt(MADE_IN, now());
        }
        return tag;
    }

    /** Nothing if it can't be read, for example because its mod is gone. */
    public static ItemStack item(Tag tag, HolderLookup.Provider registries) {
        return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), current(tag)).result().orElse(ItemStack.EMPTY);
    }

    /** The game only brings items up to date in places it knows, so the ones the mod keeps itself are done here. */
    private static Tag current(Tag tag) {
        if (!(tag instanceof CompoundTag item)) {
            return tag;
        }
        int madeIn = item.contains(MADE_IN) ? item.getInt(MADE_IN) : MC_1_21_1;
        if (madeIn >= now()) {
            return tag;
        }
        return DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, tag), madeIn, now()).getValue();
    }

    private static int now() {
        return SharedConstants.getCurrentVersion().dataVersion().version();
    }

    public static CompoundTag save(Entity entity) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
        entity.saveWithoutId(out);
        return out.buildResult();
    }

    public static void load(Entity entity, CompoundTag tag) {
        entity.load(TagValueInput.create(ProblemReporter.DISCARDING, entity.registryAccess(), tag));
    }

    public static void write(ValueOutput out, Consumer<CompoundTag> data) {
        CompoundTag tag = new CompoundTag();
        data.accept(tag);
        out.store(tag);
    }

    /** NeoForge reads a whole input the same way. */
    @SuppressWarnings("deprecation")
    public static CompoundTag read(ValueInput in) {
        return in.read(WHOLE).orElseGet(CompoundTag::new);
    }

    private Nbt() {
    }
}
