package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.compat.Pipes;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Draws ritual sprites in as few batches as their order allows. */
final class RitualCanvas implements AnvilRitual.Canvas {
    private static final ResourceLocation ANVIL = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/arcane_anvil_ritual.png");
    private static final float SHEET_SIZE = 512;

    private record Corner(float x, float y, float u, float v, int color) {
    }

    private final ResourceLocation sheet;
    private final Matrix4f pose;
    private final GuiGraphics graphics;
    private final List<Corner> corners = new ArrayList<>();
    private boolean glowing;

    /** Starts drawing at the graphics' current pose. Call {@link #end()} when done. */
    RitualCanvas(GuiGraphics graphics) {
        this(graphics, ANVIL);
    }

    /** The same with another 512x512 sheet. */
    RitualCanvas(GuiGraphics graphics, ResourceLocation sheet) {
        this.sheet = sheet;
        this.graphics = graphics;
        graphics.flush();
        pose = new Matrix4f(graphics.pose().last().pose());
    }

    @Override
    public void sprite(AnvilRitual.Sprite sprite, float x, float y, float width, float height, float degrees, int rgb, float alpha, boolean glow) {
        int a = Math.min(255, (int) (alpha * 255));
        if (a <= 0 || width <= 0 || height <= 0) {
            return;
        }
        if (glowing != glow) {
            draw();
            glowing = glow;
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
        corners.add(new Corner(x - wx - hx, y - wy - hy, u0, v0, color));
        corners.add(new Corner(x - wx + hx, y - wy + hy, u0, v1, color));
        corners.add(new Corner(x + wx + hx, y + wy + hy, u1, v1, color));
        corners.add(new Corner(x + wx - hx, y + wy - hy, u1, v0, color));
    }

    private void draw() {
        if (corners.isEmpty()) {
            return;
        }
        graphics.drawSpecial(buffers -> {
            VertexConsumer out = buffers.getBuffer(Pipes.sheet(sheet, glowing));
            for (Corner c : corners) {
                out.addVertex(pose, c.x, c.y, 0).setUv(c.u, c.v).setColor(c.color);
            }
        });
        corners.clear();
    }

    void end() {
        draw();
    }
}
