package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.compat.Pipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;

import java.util.ArrayList;
import java.util.List;

/** Draws ritual sprites in as few batches as their order allows. */
final class RitualCanvas implements AnvilRitual.Canvas {
    private static final ResourceLocation ANVIL = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/arcane_anvil_ritual.png");
    private static final float SHEET_SIZE = 512;

    private record Corner(float x, float y, float u, float v, int color) {
    }

    private final ResourceLocation sheet;
    private final Matrix3x2f pose;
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
        pose = new Matrix3x2f(graphics.pose());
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
        graphics.submitGuiElementRenderState(new Sprites(glowing ? Pipes.RITUAL_GLOW : Pipes.RITUAL,
                TextureSetup.singleTexture(Minecraft.getInstance().getTextureManager().getTexture(sheet).getTextureView()), pose, List.copyOf(corners), graphics.peekScissorStack(), bounds()));
        corners.clear();
    }

    void end() {
        draw();
    }

    /** What this covers, so that the game knows what lies on top of it. */
    private ScreenRectangle bounds() {
        float left = Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;
        for (Corner c : corners) {
            left = Math.min(left, c.x);
            top = Math.min(top, c.y);
            right = Math.max(right, c.x);
            bottom = Math.max(bottom, c.y);
        }
        ScreenRectangle all = new ScreenRectangle((int) Math.floor(left), (int) Math.floor(top), (int) Math.ceil(right - left) + 1, (int) Math.ceil(bottom - top) + 1).transformMaxBounds(pose);
        ScreenRectangle seen = graphics.peekScissorStack();
        return seen == null ? all : seen.intersection(all);
    }

    private record Sprites(RenderPipeline pipeline, TextureSetup textureSetup, Matrix3x2f pose, List<Corner> corners, @Nullable ScreenRectangle scissorArea,
                           @Nullable ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public void buildVertices(@NotNull VertexConsumer out, float z) {
            for (Corner c : corners) {
                out.addVertexWith2DPose(pose, c.x, c.y, z).setUv(c.u, c.v).setColor(c.color);
            }
        }
    }
}
