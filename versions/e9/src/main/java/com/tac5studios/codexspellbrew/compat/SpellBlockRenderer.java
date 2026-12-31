package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Something of ours in a block. */
public abstract class SpellBlockRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, SpellBlockRenderer.Sight<T>> {
    /** The block itself, as it is this frame. */
    public static final class Sight<T extends BlockEntity> extends BlockEntityRenderState {
        private T block;
        private float partialTick;
    }

    @Override
    public @NotNull Sight<T> createRenderState() {
        return new Sight<>();
    }

    @Override
    public void extractRenderState(@NotNull T block, @NotNull Sight<T> sight, float partialTick, @NotNull Vec3 eye, @Nullable ModelFeatureRenderer.CrumblingOverlay cracks) {
        BlockEntityRenderer.super.extractRenderState(block, sight, partialTick, eye, cracks);
        sight.block = block;
        sight.partialTick = partialTick;
    }

    @Override
    public void submit(@NotNull Sight<T> sight, @NotNull PoseStack pose, @NotNull SubmitNodeCollector out, @NotNull CameraRenderState camera) {
        Spool spool = new Spool();
        draw(sight.block, sight.partialTick, pose, spool, sight.lightCoords, OverlayTexture.NO_OVERLAY);
        spool.wind(out);
    }

    protected abstract void draw(T block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay);
}
