package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.warp.WarpPadBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** The runes on a warp pad turning slowly one way, the circle in the middle the other way. */
final class WarpPadRenderer implements BlockEntityRenderer<WarpPadBlockEntity> {
    private static final ResourceLocation RUNES = texture("warp_pad_runes");
    private static final ResourceLocation MIDDLE = texture("warp_pad_middle");
    /** Ticks for one full turn. */
    private static final int RUNES_TURN = 800;
    private static final int MIDDLE_TURN = 500;
    private static final float HEIGHT = 2.03F / 16;
    private static final int SEEN_FROM = 96;

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/" + name + ".png");
    }

    @Override
    public void render(@NotNull WarpPadBlockEntity pad, float partialTick, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, int overlay) {
        double time = pad.getLevel() == null ? 0 : (pad.getLevel().getGameTime() + (double) partialTick) * ClientSettings.padSpin;
        layer(pose, buffers, RUNES, (float) (time / RUNES_TURN % 1 * 360));
        layer(pose, buffers, MIDDLE, (float) (time / MIDDLE_TURN % 1 * -360));
    }

    private static void layer(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float turned) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutout(texture));
        pose.pushPose();
        pose.translate(0.5F, HEIGHT, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(turned));
        corner(pose, out, -0.5F, -0.5F);
        corner(pose, out, -0.5F, 0.5F);
        corner(pose, out, 0.5F, 0.5F);
        corner(pose, out, 0.5F, -0.5F);
        pose.popPose();
    }

    private static void corner(PoseStack pose, VertexConsumer out, float x, float z) {
        PoseStack.Pose last = pose.last();
        out.addVertex(last, x, 0, z).setColor(-1).setUv(x + 0.5F, z + 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }

    @Override
    public int getViewDistance() {
        return SEEN_FROM;
    }
}
