package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.NotNull;

/** A block entity that saves into a tag. */
public abstract class SpellBlockEntity extends BlockEntity {
    protected SpellBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected abstract void write(CompoundTag tag, HolderLookup.Provider registries);

    protected abstract void read(CompoundTag tag, HolderLookup.Provider registries);

    @Override
    protected void saveAdditional(@NotNull ValueOutput out) {
        super.saveAdditional(out);
        CompoundTag tag = new CompoundTag();
        write(tag, registries());
        out.store(tag);
    }

    /** While its chunk is still being made, a block entity has no level yet. */
    private HolderLookup.Provider registries() {
        if (level != null) {
            return level.registryAccess();
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? RegistryAccess.EMPTY : server.registryAccess();
    }

    @Override
    @SuppressWarnings("deprecation") // the only registries there are before it has a level
    protected void loadAdditional(@NotNull ValueInput in) {
        super.loadAdditional(in);
        read(Nbt.read(in), in.lookup());
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(@NotNull HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** An empty tag counts too: the game skips those. */
    @Override
    public void onDataPacket(@NotNull Connection connection, @NotNull ValueInput in) {
        loadWithComponents(in);
    }
}
