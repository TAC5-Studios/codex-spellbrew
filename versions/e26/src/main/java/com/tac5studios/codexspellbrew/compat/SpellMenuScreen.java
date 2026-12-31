package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

/** A menu screen, drawn in steps that stay the same in every version. */
public abstract class SpellMenuScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected SpellMenuScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    /** Darkens the world behind the menu. */
    protected void dim(GuiGraphicsExtractor graphics) {
        extractTransparentBackground(graphics);
    }

    protected abstract void drawPanel(GuiGraphicsExtractor graphics);

    protected void drawSlot(GuiGraphicsExtractor graphics, Slot slot) {
        super.extractSlot(graphics, slot, 0, 0);
    }

    /** From the corner of the panel, like the slots. */
    protected abstract void drawLabels(GuiGraphicsExtractor graphics);

    protected void drawAll(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public final void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        drawAll(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public final void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        dim(graphics);
        drawPanel(graphics);
    }

    @Override
    protected final void extractSlot(@NotNull GuiGraphicsExtractor graphics, @NotNull Slot slot, int mouseX, int mouseY) {
        drawSlot(graphics, slot);
    }

    @Override
    protected final void extractLabels(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawLabels(graphics);
    }
}
