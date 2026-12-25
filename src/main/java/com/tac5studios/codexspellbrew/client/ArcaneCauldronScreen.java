package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.cauldron.ArcaneCauldronMenu;
import com.tac5studios.codexspellbrew.cauldron.BrewingRecipe;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/** The cauldron from above: nine stone sockets around the pot, the potion rises out of the middle. */
public class ArcaneCauldronScreen extends AbstractContainerScreen<ArcaneCauldronMenu> {
    private static final ResourceLocation PANEL = texture("arcane_cauldron");
    private static final ResourceLocation PARTS = texture("arcane_cauldron_parts");
    private static final ResourceLocation RAINBOW = texture("arcane_cauldron_brew");
    private static final ResourceLocation PLAIN = texture("arcane_cauldron_brew_plain");
    private static final ResourceLocation SPRITES = texture("arcane_cauldron_ritual");
    private static final String TEXT = "arcane_cauldron.codex_spellbrew.";
    private static final int BUTTON_WIDTH = 104;

    private final CauldronRitual ritual = new CauldronRitual();
    private final boolean[] filled = new boolean[ArcaneCauldronMenu.INPUTS];
    private BrewingRecipe recipe;
    private int seenBrews = -1;
    private boolean wasCasting;
    private long doneUntil;
    private float angle;
    private float tint;
    private long lastFrame;

    public ArcaneCauldronScreen(ArcaneCauldronMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 216;
        imageHeight = 230;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        ClientSettings.load();
        ritual.effects = ClientSettings.cauldronEffects;
        ritual.shake = ClientSettings.cauldronShake;
        addRenderableWidget(new BrewButton(leftPos + (imageWidth - BUTTON_WIDTH) / 2, topPos + 118));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        recipe = menu.recipe();
        for (int i = 0; i < filled.length; i++) {
            filled[i] = !menu.input(i).isEmpty();
        }
        if (seenBrews < 0) {
            seenBrews = menu.brews();
        } else if (seenBrews != menu.brews()) {
            seenBrews = menu.brews();
            ritual.finish(ArcaneCauldronMenu.tierOf(menu.result()), Util.getMillis());
            doneUntil = Util.getMillis() + (long) (ritual.length() * 1000);
        } else if (wasCasting && !menu.casting()) {
            ritual.stop();
        }
        if (menu.casting() && !wasCasting && recipe != null) {
            doneUntil = 0;
            ritual.brew(ArcaneCauldronMenu.tierOf(recipe.result()), menu.castTicks(), Util.getMillis());
        }
        wasCasting = menu.casting();
    }

    private boolean ready() {
        return recipe != null && !menu.casting() && menu.result().isEmpty();
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        graphics.pose().pushPose();
        graphics.pose().translate(0, ritual.shake(now), 0);
        super.render(graphics, mouseX, mouseY, partialTick);
        layer(graphics, canvas -> ritual.drawFront(canvas, now));
        graphics.pose().popPose();
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void layer(GuiGraphics graphics, Consumer<AnvilRitual.Canvas> drawing) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        draw(graphics, drawing);
        graphics.pose().popPose();
    }

    private static void draw(GuiGraphics graphics, Consumer<AnvilRitual.Canvas> drawing) {
        RitualCanvas canvas = new RitualCanvas(graphics, SPRITES);
        drawing.accept(canvas);
        canvas.end();
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long now = Util.getMillis();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.1F, (now - lastFrame) / 1000F);
        lastFrame = now;
        angle = (angle + seconds * ritual.spin(now)) % 360F;
        tint = Mth.lerp(Math.min(1F, seconds * 6F), tint, ritual.tinted(now, ready()));

        RenderSystem.enableBlend();
        graphics.blit(PANEL, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + CauldronRitual.X, topPos + CauldronRitual.Y, 0);
        graphics.pose().scale(1F, CauldronRitual.TILT, 1F);
        brew(graphics, RAINBOW, 0xFFFFFF, 1F, now);
        if (tint > 0.01F) {
            int rgb = ready() ? ArcaneCauldronMenu.tierOf(recipe.result()).color().getValue() : ritual.color();
            brew(graphics, PLAIN, rgb, Math.min(1F, tint), now);
        }
        draw(graphics, canvas -> ritual.drawSurface(canvas, now));
        graphics.pose().popPose();
        layer(graphics, canvas -> ritual.drawBehind(canvas, filled, now));
    }

    private void brew(GuiGraphics graphics, ResourceLocation texture, int rgb, float alpha, long now) {
        float light = 0.88F + 0.12F * Mth.sin(now / 700F);
        int radius = (int) CauldronRitual.RADIUS;
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        graphics.setColor(light * (rgb >> 16 & 255) / 255F, light * (rgb >> 8 & 255) / 255F, light * (rgb & 255) / 255F, alpha);
        graphics.blit(texture, -radius, -radius, radius * 2, radius * 2, 0, 0, 256, 256, 256, 256);
        graphics.setColor(1F, 1F, 1F, 1F);
        graphics.pose().popPose();
    }

    @Override
    protected void renderSlot(@NotNull GuiGraphics graphics, @NotNull Slot slot) {
        if (slot.index > ArcaneCauldronMenu.RESULT) {
            super.renderSlot(graphics, slot);
            return;
        }
        long now = Util.getMillis();
        boolean bottle = slot.index == ArcaneCauldronMenu.RESULT;
        if (!slot.hasItem() && bottle) {
            return;
        }
        float scale = bottle ? ritual.bottleScale(now) * 1.4F : ritual.inputScale(slot.index, now);
        if (scale < 0.02F) {
            return;
        }
        float dx = bottle ? 0 : ritual.inputX(slot.index, now);
        float dy = bottle ? ritual.bottleLift(now) : ritual.inputY(slot.index, now);
        graphics.pose().pushPose();
        graphics.pose().translate(slot.x + 8 + dx, slot.y + 8 + dy, 0);
        graphics.pose().scale(scale, scale, 1F);
        graphics.pose().translate(-slot.x - 8, -slot.y - 8, 0);
        super.renderSlot(graphics, slot);
        graphics.pose().popPose();
    }

    /** The shape of the pot leaves no room for a title. */
    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
    }

    /** Clicks beside the round slab fall outside the menu, like they look. */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        double x = mouseX - left - ArcaneCauldronMenu.CENTER_X;
        double y = mouseY - top;
        if (super.hasClickedOutside(mouseX, mouseY, left, top, button)) {
            return true;
        }
        double fromMiddle = (y - ArcaneCauldronMenu.CENTER_Y) / 72;
        return y < 136 ? x * x / (108 * 108) + fromMiddle * fromMiddle > 1 && Math.abs(x) > BUTTON_WIDTH / 2.0 : Math.abs(x) > 92;
    }

    private Component buttonText() {
        if (menu.casting()) {
            return Component.translatable(TEXT + "brewing");
        }
        if (!menu.result().isEmpty()) {
            return Util.getMillis() < doneUntil ? Component.translatable(TEXT + "done", menu.result().getHoverName()) : Component.translatable(TEXT + "take");
        }
        if (menu.filled() < ArcaneCauldronMenu.INPUTS) {
            return Component.translatable(TEXT + "fill", menu.filled());
        }
        return Component.translatable(TEXT + (recipe == null ? "nothing" : "brew"));
    }

    private int buttonTextColor() {
        if (ready()) {
            return 0xFFFFFF;
        }
        return menu.filled() == ArcaneCauldronMenu.INPUTS && !menu.casting() && recipe == null ? 0xFFB3BB : 0xC9BBE4;
    }

    private class BrewButton extends AbstractButton {
        BrewButton(int x, int y) {
            super(x, y, BUTTON_WIDTH, 18, Component.translatable(TEXT + "brew"));
        }

        @Override
        public void onPress() {
            if (ready() && minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            }
        }

        @Override
        protected void renderWidget(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            active = ready();
            setMessage(buttonText());
            int row = !ready() ? 2 : isHoveredOrFocused() ? 1 : 0;
            RenderSystem.enableBlend();
            graphics.blit(PARTS, getX(), getY(), 0, row * 20, width, height, 256, 256);
            float scale = Math.min(1F, (width - 22) / (float) Math.max(1, font.width(getMessage())));
            graphics.pose().pushPose();
            graphics.pose().translate(getX() + width / 2F, getY() + 9 - 4 * scale, 0);
            graphics.pose().scale(scale, scale, 1F);
            graphics.drawString(font, getMessage(), -font.width(getMessage()) / 2, 0, buttonTextColor(), true);
            graphics.pose().popPose();
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
