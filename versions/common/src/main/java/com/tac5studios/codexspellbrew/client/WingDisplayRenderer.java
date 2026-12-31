package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.SpellBlockRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.wish.WingDisplayBlock;
import com.tac5studios.codexspellbrew.wish.WingDisplayBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

/** Wings on a wall, spread wide. */
final class WingDisplayRenderer extends SpellBlockRenderer<WingDisplayBlockEntity> {
    private static final WingArt.Hold SPREAD = new WingArt.Hold(1, 0, 0.15, 0);

    @Override
    protected void draw(@NotNull WingDisplayBlockEntity wings, float partialTick, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.42, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-wings.getBlockState().getValue(WingDisplayBlock.FACING).toYRot()));
        pose.translate(0, 0, -0.5);
        // Pressed flatter than on a back, so that the tips stay by the wall.
        pose.scale(1, 1, 0.45F);
        WingRenderer.draw(pose, buffers, light, overlay, wings.getBlockState().getValue(WingDisplayBlock.DRAGON), SPREAD);
        pose.popPose();
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(@NotNull WingDisplayBlockEntity wings) {
        return new AABB(wings.getBlockPos()).inflate(2.5);
    }
}
