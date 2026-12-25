package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.anvil.ArcaneAnvilMenu;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.item.BookItem;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/** Obsidian panel with a turning spell circle. The 20 gems around the gear are the success chance, 5% each. */
public class ArcaneAnvilScreen extends AbstractContainerScreen<ArcaneAnvilMenu> {
    private static final ResourceLocation PANEL = texture("arcane_anvil");
    private static final ResourceLocation CIRCLE = texture("arcane_anvil_circle");
    private static final ResourceLocation BUTTON = texture("arcane_anvil_button");
    private static final String TEXT = "arcane_anvil.codex_spellbrew.";
    private static final int CENTER_X = 98;
    private static final int CENTER_Y = 62;
    private static final int GEMS = 20;
    private static final int GEM_RADIUS = 36;
    private static final int BUTTON_WIDTH = 130;
    private static final int BUTTON_HEIGHT = 18;
    private static final long MESSAGE_MS = 1800;

    private static final int AQUA = 0x55FFFF;
    private static final int GREEN = 0x6CFF9A;
    private static final int YELLOW = 0xFFD75A;
    private static final int RED = 0xFF5A6A;
    private static final int MUTED = 0x8F7FB0;

    private final AnvilRitual ritual = new AnvilRitual();
    private Component appliedName;
    private boolean wasCasting;
    private GearEnchants.Check check;
    private int seenTries = -1;
    private long messageUntil;
    private float shownGems;
    private float angle;
    private long lastFrame;

    public ArcaneAnvilScreen(ArcaneAnvilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 196;
        imageHeight = 220;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        ClientSettings.apply(ritual, minecraft != null && minecraft.options.hideLightningFlash().get());
        ritual.bounds(-leftPos, -topPos, width - leftPos, height - topPos);
        addRenderableWidget(new ApplyButton(leftPos + (imageWidth - BUTTON_WIDTH) / 2, topPos + 107));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        check = menu.check();
        if (seenTries < 0) {
            seenTries = menu.tries();
        } else if (seenTries != menu.tries()) {
            seenTries = menu.tries();
            ritual.finish(menu.outcome(), menu.appliedTier(), Util.getMillis());
            messageUntil = Util.getMillis() + Math.max(MESSAGE_MS, (long) (ritual.length() * 1000));
        } else if (wasCasting && !menu.casting()) {
            ritual.stop();
        }
        if (menu.casting() && !wasCasting && menu.input(ArcaneAnvilMenu.BOOK).getItem() instanceof BookItem item) {
            messageUntil = 0;
            ritual.charge(item.tier(), menu.castTicks(), !menu.freeEssence() && menu.input(ArcaneAnvilMenu.ESSENCE).getCount() == 1, Util.getMillis());
        }
        wasCasting = menu.casting();
        rememberName();
    }

    /** The book is gone by the time its enchant lands, so its name is kept from before. */
    private void rememberName() {
        BookData book = menu.book();
        SpellEnchant enchant = book == null ? null : SpellEnchant.byId(book.enchant());
        if (enchant != null && !showingOutcome()) {
            MutableComponent name = enchant.name();
            appliedName = enchant.maxLevel() > 1 ? name.append(" " + book.level()) : name;
        }
    }

    private boolean showingOutcome() {
        return Util.getMillis() < messageUntil;
    }

    private boolean ready() {
        return check != null && check.ok() && menu.hasEssence() && !menu.casting();
    }

    private int chance() {
        BookData book = menu.book();
        if (book == null) {
            return 0;
        }
        return isGod() ? 100 : book.application();
    }

    private boolean isGod() {
        return menu.input(ArcaneAnvilMenu.BOOK).getItem() instanceof BookItem item && item.tier() == Tier.GOD;
    }

    private int chanceColor() {
        int chance = chance();
        return isGod() ? AQUA : chance >= 70 ? GREEN : chance >= 35 ? YELLOW : RED;
    }

    private int outcomeColor() {
        return menu.outcome() == ArcaneAnvilMenu.SUCCESS ? menu.appliedTier().color().getValue() : RED;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        graphics.pose().pushPose();
        graphics.pose().translate(ritual.shakeX(now), ritual.shakeY(now), 0);
        super.render(graphics, mouseX, mouseY, partialTick);
        drawRitual(graphics, canvas -> ritual.drawFront(canvas, now));
        drawAppliedName(graphics, now);
        graphics.pose().popPose();
        renderTooltip(graphics, mouseX, mouseY);
    }

    /** The dimmed world stays still while the panel shakes. */
    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        graphics.pose().pushPose();
        graphics.pose().translate(-ritual.shakeX(now), -ritual.shakeY(now), 0);
        renderTransparentBackground(graphics);
        graphics.pose().popPose();
        renderBg(graphics, partialTick, mouseX, mouseY);
    }

    private void drawRitual(GuiGraphics graphics, Consumer<AnvilRitual.Canvas> layer) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        RitualCanvas canvas = new RitualCanvas(graphics);
        layer.accept(canvas);
        canvas.end();
        graphics.pose().popPose();
    }

    /** The enchant's name rises out of the gear. */
    private void drawAppliedName(GuiGraphics graphics, long now) {
        if (!showingOutcome() || menu.outcome() != ArcaneAnvilMenu.SUCCESS || appliedName == null) {
            return;
        }
        float gone = 1F - (messageUntil - now) / (ritual.length() * 1000F);
        float alpha = Mth.clamp(Math.min(gone * 8F, (1F - gone) * 5F), 0F, 1F);
        if (alpha < 0.05F) {
            return;
        }
        float rise = 1F - (1F - Mth.clamp(gone * 2.5F, 0F, 1F)) * (1F - Mth.clamp(gone * 2.5F, 0F, 1F));
        int color = (int) (alpha * 255) << 24 | menu.appliedTier().color().getValue();
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + CENTER_X, topPos + CENTER_Y - 6 - 30 * rise, 400);
        graphics.pose().scale(1.25F, 1.25F, 1F);
        graphics.drawString(font, appliedName, -font.width(appliedName) / 2, -4, color, true);
        graphics.pose().popPose();
    }

    @Override
    protected void renderSlot(@NotNull GuiGraphics graphics, @NotNull Slot slot) {
        long now = Util.getMillis();
        float scale = switch (slot.index) {
            case ArcaneAnvilMenu.BOOK -> ritual.bookScale(now);
            case ArcaneAnvilMenu.GEAR -> ritual.gearScale(now);
            case ArcaneAnvilMenu.ESSENCE -> ritual.essenceScale(now);
            default -> 1F;
        };
        if (scale < 0.02F) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(slot.x + 8, slot.y + 8, 0);
        graphics.pose().scale(scale, scale, 1F);
        graphics.pose().translate(-slot.x - 8, -slot.y - 8, 0);
        super.renderSlot(graphics, slot);
        graphics.pose().popPose();
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long now = Util.getMillis();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.1F, (now - lastFrame) / 1000F);
        lastFrame = now;
        angle = (angle + seconds * Math.max(ready() ? 40F : 10F, ritual.spin(now))) % 360F;
        shownGems = Mth.lerp(Math.min(1F, seconds * 8F), shownGems, chance() / 5F);

        graphics.blit(PANEL, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        RenderSystem.enableBlend();
        drawCircle(graphics, now);
        drawRitual(graphics, canvas -> ritual.drawBehind(canvas, now));
        RenderSystem.enableBlend();
        drawConduits(graphics, now);
        drawGems(graphics, now);
        drawAttempts(graphics);
        for (int slot = 0; slot < 3; slot++) {
            if (menu.input(slot).isEmpty()) {
                graphics.blit(PANEL, leftPos + 26 + slot * 64, topPos + 54, 200, slot * 16, 16, 16, 256, 256);
            }
        }
        RenderSystem.disableBlend();
    }

    private void drawCircle(GuiGraphics graphics, long now) {
        float pulse = 0.5F + 0.5F * Mth.sin(now / 480F);
        int color = showingOutcome() ? outcomeColor() : AQUA;
        float strength = showingOutcome() ? 1F : ready() ? 0.75F + 0.25F * pulse : 0.4F + 0.1F * pulse;
        strength = Mth.lerp(ritual.charging(now), strength, 1F) * ritual.circle(now);
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + CENTER_X, topPos + CENTER_Y, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        tint(graphics, color, strength);
        graphics.blit(CIRCLE, -31, -31, 62, 62, 0, 0, 248, 248, 256, 256);
        graphics.setColor(1F, 1F, 1F, 1F);
        graphics.pose().popPose();
    }

    /** Light runs from the book and the Essence into the gear once everything is in place. */
    private void drawConduits(GuiGraphics graphics, long now) {
        if (!ready()) {
            return;
        }
        int y = topPos + CENTER_Y - 1;
        for (int i = 0; i < 3; i++) {
            float along = (now % 900) / 900F + i / 3F;
            along -= (int) along;
            int step = Math.round(along * 18);
            int alpha = (int) (255 * Mth.sin(along * Mth.PI)) << 24;
            graphics.fill(leftPos + 47 + step, y, leftPos + 50 + step, y + 2, alpha | 0xC8FFFF);
            graphics.fill(leftPos + 146 - step, y, leftPos + 149 - step, y + 2, alpha | 0xC8FFFF);
        }
    }

    private void drawGems(GuiGraphics graphics, long now) {
        int color = showingOutcome() ? outcomeColor() : chanceColor();
        for (int i = 0; i < GEMS; i++) {
            float lit = showingOutcome() ? 0.6F + 0.4F * Mth.sin(now / 90F) : Mth.clamp(shownGems - i, 0F, 1F);
            if (lit <= 0.02F) {
                continue;
            }
            // First gem at the top, filling clockwise.
            double a = Math.toRadians(-90 + i * 360.0 / GEMS);
            int x = leftPos + (int) Math.round(CENTER_X + GEM_RADIUS * Math.cos(a) - 3.5);
            int y = topPos + (int) Math.round(CENTER_Y + GEM_RADIUS * Math.sin(a) - 3.5);
            tint(graphics, color, lit);
            graphics.blit(PANEL, x, y, 200, 48, 7, 7, 256, 256);
        }
        graphics.setColor(1F, 1F, 1F, 1F);
    }

    /** One small gem per attempt the book has left. */
    private void drawAttempts(GuiGraphics graphics) {
        BookData book = menu.book();
        if (book == null || isGod() || book.attempts() > 5) {
            return;
        }
        int width = book.attempts() * 8 - 1;
        tint(graphics, book.attempts() > 1 ? AQUA : RED, 1F);
        for (int i = 0; i < book.attempts(); i++) {
            graphics.blit(PANEL, leftPos + 34 - width / 2 + i * 8, topPos + 77, 200, 48, 7, 7, 256, 256);
        }
        graphics.setColor(1F, 1F, 1F, 1F);
    }

    private static void tint(GuiGraphics graphics, int rgb, float alpha) {
        graphics.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 8, 0xD9C8FF, true);
        if (menu.book() != null) {
            String percent = chance() + "%";
            int half = font.width(percent) / 2;
            graphics.fill(CENTER_X - half - 3, 77, CENTER_X + half + 3, 88, 0xE10A0714);
            graphics.drawString(font, percent, CENTER_X - half, 79, chanceColor(), true);
        }
    }

    private Component buttonText() {
        if (showingOutcome()) {
            return Component.translatable(TEXT + switch (menu.outcome()) {
                case ArcaneAnvilMenu.SUCCESS -> "success";
                case ArcaneAnvilMenu.FAILED -> "failed";
                default -> "destroyed";
            });
        }
        if (menu.casting()) {
            return Component.translatable(TEXT + "casting");
        }
        if (check == null) {
            return Component.translatable(TEXT + (menu.input(ArcaneAnvilMenu.GEAR).isEmpty() ? "add_gear" : "add_book"));
        }
        if (!check.ok()) {
            return check.problem();
        }
        return Component.translatable(TEXT + (menu.hasEssence() ? "apply" : "add_essence"));
    }

    private int buttonTextColor() {
        if (showingOutcome()) {
            return outcomeColor();
        }
        if (check != null && !check.ok()) {
            return RED;
        }
        return ready() ? 0xFFFFFF : MUTED;
    }

    private class ApplyButton extends AbstractButton {
        ApplyButton(int x, int y) {
            super(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable(TEXT + "apply"));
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
            graphics.blit(BUTTON, getX(), getY(), 0, row * BUTTON_HEIGHT, width, height, 256, 64);
            float scale = Math.min(1F, (width - 12F) / font.width(getMessage()));
            graphics.pose().pushPose();
            graphics.pose().translate(getX() + width / 2F, getY() + height / 2F, 0);
            graphics.pose().scale(scale, scale, 1F);
            graphics.drawString(font, getMessage(), -font.width(getMessage()) / 2, -4, buttonTextColor(), true);
            graphics.pose().popPose();
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
