package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.platform.GlStateManager;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.CoreShaders;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** Draws ritual sprites in as few batches as their order allows. */
final class RitualCanvas implements AnvilRitual.Canvas {
    private static final ResourceLocation ANVIL = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/arcane_anvil_ritual.png");
    private static final float SHEET_SIZE = 512;

    private final ResourceLocation sheet;
    private final Matrix4f pose;
    private BufferBuilder buffer;
    private boolean glowing;

    /** Starts drawing at the graphics' current pose. Call {@link #end()} when done. */
    RitualCanvas(GuiGraphics graphics) {
        this(graphics, ANVIL);
    }

    /** The same with another 512x512 sheet. */
    RitualCanvas(GuiGraphics graphics, ResourceLocation sheet) {
        this.sheet = sheet;
        graphics.flush();
        pose = new Matrix4f(graphics.pose().last().pose());
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
    }

    @Override
    public void sprite(AnvilRitual.Sprite sprite, float x, float y, float width, float height, float degrees, int rgb, float alpha, boolean glow) {
        int a = Math.min(255, (int) (alpha * 255));
        if (a <= 0 || width <= 0 || height <= 0) {
            return;
        }
        if (buffer != null && glowing != glow) {
            draw();
        }
        if (buffer == null) {
            glowing = glow;
            buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        }
        double turn = Math.toRadians(degrees);
        float cos = (float) Math.cos(turn) / 2;
        float sin = (float) Math.sin(turn) / 2;
        float wx = width * cos;
        float wy = width * sin;
        float hx = -height * sin;
        float hy = height * cos;
        float u0 = sprite.u() / SHEET_SIZE;
        float v0 = sprite.v() / SHEET_SIZE;
        float u1 = (sprite.u() + sprite.width()) / SHEET_SIZE;
        float v1 = (sprite.v() + sprite.height()) / SHEET_SIZE;
        int color = a << 24 | rgb;
        buffer.addVertex(pose, x - wx - hx, y - wy - hy, 0).setUv(u0, v0).setColor(color);
        buffer.addVertex(pose, x - wx + hx, y - wy + hy, 0).setUv(u0, v1).setColor(color);
        buffer.addVertex(pose, x + wx + hx, y + wy + hy, 0).setUv(u1, v1).setColor(color);
        buffer.addVertex(pose, x + wx - hx, y + wy - hy, 0).setUv(u1, v0).setColor(color);
    }

    @SuppressWarnings("resource") // the shader is the game's to close
    private void draw() {
        MeshData mesh = buffer.build();
        buffer = null;
        if (mesh == null) {
            return;
        }
        RenderSystem.setShaderTexture(0, sheet);
        RenderSystem.setShader(CoreShaders.POSITION_TEX_COLOR);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        if (glowing) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
        BufferUploader.drawWithShader(mesh);
    }

    void end() {
        if (buffer != null) {
            draw();
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }
}
