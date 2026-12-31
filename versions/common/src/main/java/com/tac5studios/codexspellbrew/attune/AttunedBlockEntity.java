package com.tac5studios.codexspellbrew.attune;

import com.tac5studios.codexspellbrew.compat.SpellBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Remembers who an Arcane Table, Anvil or Cauldron is attuned to. */
public abstract class AttunedBlockEntity extends SpellBlockEntity {
    /** What the blocks in a tower are attuned to. */
    public static final UUID MAGUS = new UUID(0, 0);
    private static final String KEY = "attuned_to";
    private static final String WAKES = "wakes_at";

    private @Nullable UUID owner;
    /** Game time at which its runes light up. */
    private long wakesAt;

    protected AttunedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Null for a block that was never attuned: anyone can take it. */
    public @Nullable UUID owner() {
        return owner;
    }

    public void attune(@Nullable UUID to) {
        owner = to;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    long wakesAt() {
        return wakesAt;
    }

    void wakeAt(long time) {
        wakesAt = time;
        setChanged();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        if (owner != null) {
            tag.putUUID(KEY, owner);
        }
        if (wakesAt != 0) {
            tag.putLong(WAKES, wakesAt);
        }
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        owner = tag.hasUUID(KEY) ? tag.getUUID(KEY) : null;
        wakesAt = tag.getLong(WAKES);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
