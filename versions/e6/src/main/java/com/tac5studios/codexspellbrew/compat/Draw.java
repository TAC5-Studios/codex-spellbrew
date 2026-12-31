package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The screen drawing calls that change shape between Minecraft versions. */
public final class Draw {
    private static int tint = -1;

    public static void push(GuiGraphics g) {
        g.pose().pushMatrix();
    }

    public static void pop(GuiGraphics g) {
        g.pose().popMatrix();
    }

    public static void move(GuiGraphics g, double x, double y) {
        g.pose().translate((float) x, (float) y);
    }

    /** Lifts what follows above what is drawn already. */
    @SuppressWarnings("unused") // how far only matters before 1.21.6
    public static void raise(GuiGraphics g, float z) {
        g.nextStratum();
    }

    public static void scale(GuiGraphics g, float x, float y) {
        g.pose().scale(x, y);
    }

    public static void turn(GuiGraphics g, float degrees) {
        g.pose().rotate((float) Math.toRadians(degrees));
    }

    /** The colour of every picture that follows, until it is set back to white. */
    public static void tint(float r, float g, float b, float a) {
        tint = part(a) << 24 | part(r) << 16 | part(g) << 8 | part(b);
    }

    private static int part(float value) {
        return Math.round(Math.max(0, Math.min(1, value)) * 255);
    }

    /** A piece of a sheet at its own size. */
    public static void blit(GuiGraphics g, ResourceLocation sheet, int x, int y, int u, int v, int width, int height, int sheetWidth, int sheetHeight) {
        stretch(g, sheet, x, y, width, height, u, v, width, height, sheetWidth, sheetHeight);
    }

    public static void stretch(GuiGraphics g, ResourceLocation sheet, int x, int y, int width, int height, float u, float v, int uWidth, int vHeight, int sheetWidth, int sheetHeight) {
        if (tint >>> 24 > 0) {
            g.blit(RenderPipelines.GUI_TEXTURED, sheet, x, y, u, v, width, height, uWidth, vHeight, sheetWidth, sheetHeight, tint);
        }
    }

    public static void sprite(GuiGraphics g, TextureAtlasSprite sprite, int x, int y, int width, int height, float red, float green, float blue, float alpha) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, part(alpha) << 24 | part(red) << 16 | part(green) << 8 | part(blue));
    }

    /** Colours without an alpha are solid. */
    private static int solid(int color) {
        return color >>> 24 == 0 ? color | 0xFF000000 : color;
    }

    public static void text(GuiGraphics g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, solid(color), shadow);
    }

    public static void text(GuiGraphics g, Font font, Component text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, solid(color), shadow);
    }

    public static void text(GuiGraphics g, Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, solid(color), shadow);
    }

    public static void centered(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        g.drawCenteredString(font, text, x, y, solid(color));
    }

    public static void centered(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawCenteredString(font, text, x, y, solid(color));
    }

    public static void tooltip(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
        g.setTooltipForNextFrame(font, stack, x, y);
    }

    public static void tooltip(GuiGraphics g, Font font, Component text, int x, int y) {
        g.setTooltipForNextFrame(font, text, x, y);
    }

    public static void tooltip(GuiGraphics g, Font font, List<FormattedCharSequence> lines, int x, int y) {
        g.setTooltipForNextFrame(font, lines, x, y);
    }

    private Draw() {
    }
}
