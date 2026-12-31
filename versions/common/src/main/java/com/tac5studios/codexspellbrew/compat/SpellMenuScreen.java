package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

/** A menu screen, drawn in steps that stay the same in every version. */
public abstract class SpellMenuScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected SpellMenuScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        imageWidth = width;
        imageHeight = height;
    }

    /** Darkens the world behind the menu. */
    protected void dim(GuiGraphics graphics) {
        renderTransparentBackground(graphics);
    }

    protected abstract void drawPanel(GuiGraphics graphics);

    protected void drawSlot(GuiGraphics graphics, Slot slot) {
        super.renderSlot(graphics, slot);
    }

    /** From the corner of the panel, like the slots. */
    protected abstract void drawLabels(GuiGraphics graphics);

    /** Everything but the tooltip. */
    protected void drawAll(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public final void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        drawAll(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public final void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        dim(graphics);
        drawPanel(graphics);
    }

    @Override
    protected final void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawPanel(graphics);
    }

    @Override
    protected final void renderSlot(@NotNull GuiGraphics graphics, @NotNull Slot slot) {
        drawSlot(graphics, slot);
    }

    @Override
    protected final void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        drawLabels(graphics);
    }
}
