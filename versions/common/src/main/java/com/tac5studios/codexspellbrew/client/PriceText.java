package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.Draw;
import com.tac5studios.codexspellbrew.magus.Purse;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Writes a price into the row of a trade, as large as it fits. */
public final class PriceText {
    private static final int WIDE = 48;
    /** When something else is asked for as well, it needs the other half. */
    private static final int NARROW = 28;
    private static final int HIGH = 17;
    private static final float[] SIZES = {1, 0.75F, 0.5F};

    /** False for anything that isn't a price in the server's currency. */
    public static boolean draw(GuiGraphics g, ItemStack real, ItemStack base, int x, int y) {
        Purse purse = real.get(ModComponents.PURSE.get());
        Component now = Purse.shown(real);
        Component before = Purse.shown(base);
        if (purse == null || now == null || before == null) {
            return false;
        }
        int wide = purse.beside() ? NARROW : WIDE;
        if (real.getCount() == base.getCount()) {
            write(g, now, x, y, wide, HIGH, 0xFFFFFF, false);
        } else {
            write(g, before, x, y, wide, HIGH / 2, 0xC8A8A8, true);
            write(g, now, x, y + HIGH / 2 + 1, wide, HIGH / 2, 0x90FF90, false);
        }
        return true;
    }

    private static void write(GuiGraphics g, Component text, int x, int y, int wide, int high, int color, boolean struck) {
        Font font = Minecraft.getInstance().font;
        float size = SIZES[SIZES.length - 1];
        List<FormattedCharSequence> lines = List.of();
        for (float tried : SIZES) {
            size = tried;
            lines = font.split(text, (int) (wide / tried));
            if (lines.size() * font.lineHeight * tried <= high + 1) {
                break;
            }
        }
        int fits = Math.max(1, (int) ((high + 1) / (font.lineHeight * size)));
        lines = lines.subList(0, Math.min(fits, lines.size()));
        Draw.push(g);
        Draw.raise(g, 200);
        Draw.move(g, x, y + (high - lines.size() * font.lineHeight * size) / 2);
        Draw.scale(g, size, size);
        for (int i = 0; i < lines.size(); i++) {
            Draw.text(g, font, lines.get(i), 0, i * font.lineHeight, color, true);
            if (struck) {
                g.fill(-1, i * font.lineHeight + 3, font.width(lines.get(i)) + 1, i * font.lineHeight + 4, 0xFFE04040);
            }
        }
        Draw.pop(g);
    }

    private PriceText() {
    }
}
