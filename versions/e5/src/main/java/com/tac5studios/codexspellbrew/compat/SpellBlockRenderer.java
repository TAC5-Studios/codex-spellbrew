package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** Something of ours in a block. */
public abstract class SpellBlockRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    @Override
    public void render(@NotNull T block, float partialTick, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, int overlay, @NotNull Vec3 eye) {
        draw(block, partialTick, pose, buffers, light, overlay);
    }

    protected abstract void draw(T block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay);
}
