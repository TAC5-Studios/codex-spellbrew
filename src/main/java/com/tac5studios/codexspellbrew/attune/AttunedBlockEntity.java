package com.tac5studios.codexspellbrew.attune;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Remembers who an Arcane Table, Anvil or Cauldron is attuned to. */
public abstract class AttunedBlockEntity extends BlockEntity {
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
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID(KEY, owner);
        }
        if (wakesAt != 0) {
            tag.putLong(WAKES, wakesAt);
        }
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID(KEY) ? tag.getUUID(KEY) : null;
        wakesAt = tag.getLong(WAKES);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
