package com.tac5studios.codexspellbrew.tower;

import com.tac5studios.codexspellbrew.compat.SpellBlockEntity;
import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** Knows the size of the tower under it. One placed by a player has none and stays quiet. */
public class RuneHeartBlockEntity extends SpellBlockEntity {
    private int radius;
    private int height;

    public RuneHeartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RUNE_HEART.get(), pos, state);
    }

    void measure(int wallsAt, int groundBelow) {
        radius = wallsAt;
        height = groundBelow;
        setChanged();
    }

    public int radius() {
        return radius;
    }

    public int height() {
        return height;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("radius", radius);
        tag.putInt("height", height);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries) {
        radius = tag.getInt("radius");
        height = tag.getInt("height");
    }
}
