package com.tac5studios.codexspellbrew.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import com.tac5studios.codexspellbrew.compat.SpellLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Blessings;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Dragon's gaze: eyes that glow in a colour of their own. */
final class GazeLayer extends SpellLayer<PlayerRenderState, PlayerModel> {
    private static final RenderType EYES = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/gaze.png"));
    /** Just in front of the hat. */
    private static final float FRONT = -4.6F / 16;

    GazeLayer(RenderLayerParent<PlayerRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    protected void draw(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, @NotNull LivingEntity entity, @NotNull PlayerRenderState state, float partialTick, float headYaw, float headPitch) {
        if (!(entity instanceof AbstractClientPlayer player)) {
            return;
        }
        int color = Blessings.gaze(player);
        if (color < 0 || player.isInvisible()) {
            return;
        }
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        PoseStack.Pose last = pose.last();
        VertexConsumer out = buffers.getBuffer(EYES);
        int shown = 0xFF000000 | color;
        corner(out, last, -0.25F, 0, 0, 1, shown);
        corner(out, last, 0.25F, 0, 1, 1, shown);
        corner(out, last, 0.25F, -0.5F, 1, 0, shown);
        corner(out, last, -0.25F, -0.5F, 0, 0, shown);
        pose.popPose();
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v, int color) {
        out.addVertex(pose, x, y, FRONT).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, -1);
    }
}
