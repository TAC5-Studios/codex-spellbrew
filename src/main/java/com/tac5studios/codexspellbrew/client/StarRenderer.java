package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.StarEntity;
import com.tac5studios.codexspellbrew.wish.StarItem;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** A glass ball seen from any side: a halo, the glass, its runes circling inside and a glint on top. */
final class StarRenderer extends EntityRenderer<StarEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/celestial_star.png");
    private static final int AQUA = 0x8FF4FF;
    /** The sheet is four pictures wide: halo, glass, glint and one with four runes. */
    private static final float PART = 0.25F;
    private static final float SIZE = 0.27F;

    StarRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(@NotNull StarEntity star, float yaw, float partialTick, PoseStack pose, @NotNull MultiBufferSource buffers, int light) {
        float time = star.tickCount + partialTick;
        int feels = star.feels();
        int color = StarItem.color(star.number());
        double breath = 0.5 + 0.5 * Math.sin(time * (0.05 + feels * 0.025));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        pose.pushPose();
        pose.translate(0, 0.25 + Math.sin(time * 0.06) * 0.03, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        quad(pose, out, 0, 0, -0.02F, SIZE * (1.9F + feels * 0.12F), 0, 0, PART, color, (float) (0.28 + feels * 0.07 + breath * 0.12));
        quad(pose, out, 0, 0, 0, SIZE, PART, 0, PART, color, 0.9F);
        for (int i = 0; i < star.number(); i++) {
            double turn = time * (0.035 + feels * 0.012) + Math.PI * 2 * i / star.number();
            double depth = Math.sin(turn);
            float reach = star.number() == 1 ? 0 : SIZE * 0.5F;
            float x = (float) (Math.cos(turn) * reach);
            float y = (float) (Math.sin(turn * 2 + i) * SIZE * 0.22);
            float size = (float) (SIZE * (star.number() == 1 ? 0.34 : 0.22) * (1 + 0.3 * depth));
            int rune = i % 4;
            int row = rune / 2;
            quad(pose, out, x, y, 0.01F + (float) depth * 0.004F, size, PART * 3 + rune % 2 * PART / 2, row * 0.5F, PART / 2, AQUA, (float) (0.65 + 0.35 * depth));
        }
        quad(pose, out, 0, 0, 0.03F, SIZE, PART * 2, 0, PART, 0xFFFFFF, 0.85F);
        pose.popPose();
        super.render(star, yaw, partialTick, pose, buffers, light);
    }

    private static void quad(PoseStack pose, VertexConsumer out, float x, float y, float z, float half, float u, float v, float wide, int rgb, float alpha) {
        int color = Math.min(255, Math.round(alpha * 255)) << 24 | rgb;
        // The sheet is four times as wide as high.
        float high = wide * 4;
        corner(pose, out, x - half, y - half, z, u, v + high, color);
        corner(pose, out, x + half, y - half, z, u + wide, v + high, color);
        corner(pose, out, x + half, y + half, z, u + wide, v, color);
        corner(pose, out, x - half, y + half, z, u, v, color);
    }

    private static void corner(PoseStack pose, VertexConsumer out, float x, float y, float z, float u, float v, int color) {
        PoseStack.Pose last = pose.last();
        out.addVertex(last, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull StarEntity star) {
        return TEXTURE;
    }
}
