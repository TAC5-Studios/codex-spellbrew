package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Dragon;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Puts dragon wings into the game's buffers: the wings themselves, then what glows on them. */
final class WingRenderer {
    private static ResourceLocation texture(Dragon dragon, String part) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/wings/" + dragon.id() + part + ".png");
    }

    static void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay, Dragon dragon, WingArt.Hold hold) {
        ResourceLocation skin = texture(dragon, "");
        boolean fins = dragon == Dragon.LEVIATHAN || dragon == Dragon.JORMUNGANDR;
        pass(pose, buffers.getBuffer(fins ? RenderType.entityTranslucent(skin) : RenderType.entityCutoutNoCull(skin)), light, overlay, dragon, hold, false);
        pass(pose, buffers.getBuffer(RenderType.eyes(texture(dragon, "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, dragon, hold, true);
    }

    private static void pass(PoseStack pose, VertexConsumer out, int light, int overlay, Dragon dragon, WingArt.Hold hold, boolean twice) {
        PoseStack.Pose last = pose.last();
        WingArt.draw(dragon, hold, (a, b, c, d, u, v) -> {
            Vec3 normal = c.subtract(a).cross(d.subtract(b)).normalize();
            // Both faces are seen, so the light always comes from the brighter one.
            float sign = normal.z < 0 ? -1 : 1;
            corner(out, last, a, u[0], v[0], light, overlay, normal, sign);
            corner(out, last, b, u[1], v[1], light, overlay, normal, sign);
            corner(out, last, c, u[2], v[2], light, overlay, normal, sign);
            corner(out, last, d, u[3], v[3], light, overlay, normal, sign);
            if (twice) {
                // Glowing faces are only seen from the front, so they need a back of their own.
                corner(out, last, d, u[3], v[3], light, overlay, normal, sign);
                corner(out, last, c, u[2], v[2], light, overlay, normal, sign);
                corner(out, last, b, u[1], v[1], light, overlay, normal, sign);
                corner(out, last, a, u[0], v[0], light, overlay, normal, sign);
            }
        });
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, Vec3 at, float u, float v, int light, int overlay, Vec3 normal, float sign) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light)
                .setNormal(pose, (float) normal.x * sign, (float) normal.y * sign, (float) normal.z * sign);
    }

    private WingRenderer() {
    }
}
