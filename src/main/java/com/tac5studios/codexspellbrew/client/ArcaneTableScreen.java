package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.table.ArcaneTableMenu;
import com.tac5studios.codexspellbrew.table.BookUpgrade;
import com.tac5studios.codexspellbrew.item.BookItem;
import com.tac5studios.codexspellbrew.item.ShardItem;
import com.tac5studios.codexspellbrew.registry.ModComponents;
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
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

/** An open spellbook: the rune circle with the book and shard on the left page, what the shard will do on the right. */
public class ArcaneTableScreen extends AbstractContainerScreen<ArcaneTableMenu> {
    private static final ResourceLocation PANEL = texture("arcane_table");
    private static final ResourceLocation PARTS = texture("arcane_table_parts");
    private static final ResourceLocation NEBULA = texture("arcane_table_nebula");
    private static final ResourceLocation CIRCLE = texture("arcane_table_circle");
    private static final String TEXT = "arcane_table.codex_spellbrew.";
    private static final int CIRCLE_X = 66;
    private static final int CIRCLE_Y = 52;
    private static final int CIRCLE_RADIUS = 33;
    private static final int PAGE_X = 182;
    private static final int GEMS = 20;
    private static final long MESSAGE_MS = 1600;

    private static final int INK = 0x3B2350;
    private static final int PALE = 0xCBBFE0;
    private static final int AQUA = 0x55FFFF;
    private static final int IDLE = 0x7359FF;
    private static final int GREEN = 0x6CFF9A;
    private static final int YELLOW = 0xFFD75A;
    private static final int RED = 0xFF5A6A;

    private final TableRitual ritual = new TableRitual();
    private BookUpgrade upgrade;
    private int seenTries = -1;
    private boolean wasCasting;
    private long messageUntil;
    private float shownGems;
    private float shownBonus;
    private float angle;
    private final float[] circle = {0.45F, 0.35F, 1F};
    private long lastFrame;

    public ArcaneTableScreen(ArcaneTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 248;
        imageHeight = 212;
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        ClientSettings.load();
        ritual.effects = ClientSettings.tableEffects;
        addRenderableWidget(new UseButton(leftPos + 133, topPos + 90));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        upgrade = menu.upgrade();
        if (seenTries < 0) {
            seenTries = menu.tries();
        } else if (seenTries != menu.tries()) {
            seenTries = menu.tries();
            ritual.finish(menu.outcome(), bookTier(), Util.getMillis());
            messageUntil = Util.getMillis() + Math.max(MESSAGE_MS, (long) (ritual.length() * 1000));
        } else if (wasCasting && !menu.casting()) {
            ritual.stop();
        }
        if (menu.casting() && !wasCasting && menu.input(ArcaneTableMenu.SHARD).getItem() instanceof ShardItem shard) {
            messageUntil = 0;
            ritual.channel(shard.tier().color().getValue(), menu.castTicks(), menu.input(ArcaneTableMenu.SHARD).getCount() == 1, Util.getMillis());
        }
        wasCasting = menu.casting();
    }

    private boolean showingOutcome() {
        return Util.getMillis() < messageUntil;
    }

    private boolean ready() {
        return upgrade != null && upgrade.ok() && !menu.casting();
    }

    private BookData book() {
        return menu.input(ArcaneTableMenu.BOOK).get(ModComponents.BOOK.get());
    }

    private Tier bookTier() {
        return menu.input(ArcaneTableMenu.BOOK).getItem() instanceof BookItem item ? item.tier() : Tier.COMMON;
    }

    private boolean ascending() {
        return upgrade != null && (upgrade.kind() == BookUpgrade.Kind.TIER || upgrade.kind() == BookUpgrade.Kind.LEVEL);
    }

    /** What the gems show: the ascension chance while an Ascension Shard is in, the book's success chance otherwise. */
    private int chance() {
        BookData book = book();
        return ascending() ? upgrade.chance() : book == null ? 0 : book.application();
    }

    private int chanceAfter() {
        BookData after = upgrade != null && upgrade.kind() == BookUpgrade.Kind.INFUSE ? upgrade.result().get(ModComponents.BOOK.get()) : null;
        return after == null ? chance() : after.application();
    }

    private static int chanceColor(int chance) {
        return chance >= 70 ? GREEN : chance >= 35 ? YELLOW : RED;
    }

    private int outcomeColor() {
        return menu.outcome() == ArcaneTableMenu.FAILED ? RED : GREEN;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        graphics.pose().pushPose();
        graphics.pose().translate(0, ritual.shake(now), 0);
        super.render(graphics, mouseX, mouseY, partialTick);
        drawRitual(graphics, canvas -> ritual.drawFront(canvas, now));
        graphics.pose().popPose();
        renderTooltip(graphics, mouseX, mouseY);
    }

    private void drawRitual(GuiGraphics graphics, Consumer<AnvilRitual.Canvas> layer) {
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos, topPos, 0);
        RitualCanvas canvas = new RitualCanvas(graphics);
        layer.accept(canvas);
        canvas.end();
        graphics.pose().popPose();
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        long now = Util.getMillis();
        float seconds = lastFrame == 0 ? 0 : Math.min(0.1F, (now - lastFrame) / 1000F);
        lastFrame = now;
        angle = (angle + seconds * ritual.spin(now)) % 720F;
        float ease = Math.min(1F, seconds * 8F);
        tintTowards(book() == null ? IDLE : bookTier().color().getValue(), Math.min(1F, seconds * 5F));
        shownGems = Mth.lerp(ease, shownGems, chance() / 5F);
        shownBonus = Mth.lerp(ease, shownBonus, chanceAfter() / 5F);

        RenderSystem.enableBlend();
        graphics.blit(PANEL, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        drawCircle(graphics, now);
        BookData book = book();
        drawRitual(graphics, canvas -> {
            ritual.drawBehind(canvas, now);
            if (book != null) {
                ritual.orbits(canvas, book.level(), bookTier().color().getValue(), now);
            }
        });
        RenderSystem.enableBlend();
        ghost(graphics, ArcaneTableMenu.BOOK, CIRCLE_Y - 8, 0);
        ghost(graphics, ArcaneTableMenu.SHARD, 92, 16);
        drawGems(graphics, now);
        RenderSystem.disableBlend();
    }

    private void tintTowards(int rgb, float ease) {
        for (int i = 0; i < 3; i++) {
            circle[i] = Mth.lerp(ease, circle[i], (rgb >> 16 - 8 * i & 255) / 255F);
        }
    }

    /** A nebula turning one way and a ring of runes the other, both in the color of the book's tier. */
    private void drawCircle(GuiGraphics graphics, long now) {
        float life = ritual.life(now);
        float light = (0.88F + 0.12F * Mth.sin(now / 700F)) * (0.4F + 0.6F * life);
        graphics.setColor(light * circle[0], light * circle[1], light * circle[2], 1F);
        turned(graphics, NEBULA, angle);
        graphics.setColor(light * (0.35F + 0.65F * circle[0]), light * (0.35F + 0.65F * circle[1]), light * (0.35F + 0.65F * circle[2]), 1F);
        turned(graphics, CIRCLE, -angle * 0.5F);
        graphics.setColor(1F, 1F, 1F, 1F);
    }

    private void turned(GuiGraphics graphics, ResourceLocation texture, float degrees) {
        int size = CIRCLE_RADIUS * 2;
        graphics.pose().pushPose();
        graphics.pose().translate(leftPos + CIRCLE_X, topPos + CIRCLE_Y, 0);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        graphics.blit(texture, -CIRCLE_RADIUS, -CIRCLE_RADIUS, size, size, 0, 0, 256, 256, 256, 256);
        graphics.pose().popPose();
    }

    private void ghost(GuiGraphics graphics, int slot, int y, int v) {
        if (menu.input(slot).isEmpty()) {
            graphics.blit(PARTS, leftPos + CIRCLE_X - 8, topPos + y, 112, v, 16, 16, 256, 256);
        }
    }

    /** 20 gems, 5% each. What an Essence Shard would add pulses behind what is there. */
    private void drawGems(GuiGraphics graphics, long now) {
        if (book() == null) {
            return;
        }
        int color = chanceColor(chance());
        float pulse = 0.45F + 0.35F * Mth.sin(now / 160F);
        for (int i = 0; i < GEMS; i++) {
            float lit = Mth.clamp(shownGems - i, 0F, 1F);
            float bonus = Mth.clamp(shownBonus - i, 0F, 1F) * pulse;
            if (lit <= 0.02F && bonus <= 0.02F) {
                continue;
            }
            tint(graphics, lit > 0.02F ? color : AQUA, Math.max(lit, bonus));
            graphics.blit(PARTS, leftPos + 133 + i * 5, topPos + 68, 112, 36, 5, 5, 256, 256);
        }
        graphics.setColor(1F, 1F, 1F, 1F);
    }

    private static void tint(GuiGraphics graphics, int rgb, float alpha) {
        graphics.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha);
    }

    @Override
    protected void renderSlot(@NotNull GuiGraphics graphics, @NotNull Slot slot) {
        long now = Util.getMillis();
        float scale = slot.index == ArcaneTableMenu.BOOK ? ritual.bookScale(now) * 1.25F : slot.index == ArcaneTableMenu.SHARD ? ritual.shardScale(now) : 1;
        if (scale < 0.02F) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(slot.x + 8, slot.y + 8 + (slot.index == ArcaneTableMenu.BOOK ? ritual.bookLift(now) : 0), 0);
        graphics.pose().scale(scale, scale, 1F);
        graphics.pose().translate(-slot.x - 8, -slot.y - 8, 0);
        super.renderSlot(graphics, slot);
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        ItemStack stack = menu.input(ArcaneTableMenu.BOOK);
        BookData book = book();
        if (book == null || !(stack.getItem() instanceof BookItem item)) {
            centered(graphics, title, PAGE_X, 15, 0xD9C8FF, 90, true);
            return;
        }
        centered(graphics, stack.getHoverName(), PAGE_X, 15, 0xFFFFFF, 90, true);
        boolean tierUp = upgrade != null && upgrade.kind() == BookUpgrade.Kind.TIER && upgrade.result().getItem() instanceof BookItem;
        if (tierUp) {
            change(graphics, item.tier().displayName(), ((BookItem) upgrade.result().getItem()).tier().displayName(), 36);
        } else {
            centered(graphics, item.tier().displayName(), PAGE_X, 36, 0xFFFFFF, 90, true);
        }
        if (item.tier() == Tier.GOD) {
            return;
        }
        BookUpgrade.Kind kind = upgrade == null ? BookUpgrade.Kind.NONE : upgrade.kind();
        if (kind == BookUpgrade.Kind.LEVEL) {
            change(graphics, Component.translatable(TEXT + "level", book.level()), Component.literal(String.valueOf(book.level() + 1)), 47);
        } else if (kind == BookUpgrade.Kind.INFUSE) {
            change(graphics, Component.translatable(TEXT + "apply_change", book.application() + "%"), Component.literal(chanceAfter() + "%").withColor(GREEN), 47);
        } else {
            centered(graphics, Component.translatable(TEXT + "level", book.level()), PAGE_X, 47, PALE, 90, true);
        }
        centered(graphics, Component.translatable(TEXT + (ascending() ? "ascension" : "apply_chance"), chance() + "%"), PAGE_X, 77, INK, 98, false);
    }

    /** "before > after", centered on the right page. */
    private void change(GuiGraphics graphics, Component before, Component after, int y) {
        int gap = 15;
        int width = font.width(before) + gap + font.width(after);
        float scale = Math.min(1F, 90F / width);
        graphics.pose().pushPose();
        graphics.pose().translate(PAGE_X, y, 0);
        graphics.pose().scale(scale, scale, 1F);
        int x = -width / 2;
        graphics.drawString(font, before, x, 0, PALE, true);
        graphics.drawString(font, after, x + font.width(before) + gap, 0, 0xFFFFFF, true);
        RenderSystem.enableBlend();
        tint(graphics, AQUA, 0.7F + 0.3F * Mth.sin(Util.getMillis() / 200F));
        graphics.blit(PARTS, x + font.width(before) + 3, 0, 120, 34, 9, 7, 256, 256);
        graphics.setColor(1F, 1F, 1F, 1F);
        graphics.pose().popPose();
    }

    private void centered(GuiGraphics graphics, Component text, int x, int y, int color, int room, boolean shadow) {
        float scale = Math.min(1F, room / (float) Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y + 4 - 4 * scale, 0);
        graphics.pose().scale(scale, scale, 1F);
        graphics.drawString(font, text, -font.width(text) / 2, 0, color, shadow);
        graphics.pose().popPose();
    }

    private Component buttonText() {
        if (showingOutcome()) {
            return Component.translatable(TEXT + switch (menu.outcome()) {
                case ArcaneTableMenu.INFUSED -> "infused";
                case ArcaneTableMenu.TIER_UP -> "tier_up";
                case ArcaneTableMenu.LEVEL_UP -> "level_up";
                default -> "failed";
            });
        }
        if (menu.casting()) {
            return Component.translatable(TEXT + "channeling");
        }
        if (upgrade == null) {
            return Component.translatable(TEXT + (menu.input(ArcaneTableMenu.BOOK).isEmpty() ? "add_book" : "add_shard"));
        }
        return upgrade.ok() ? Component.translatable(TEXT + (ascending() ? "ascend" : "infuse")) : upgrade.problem();
    }

    private int buttonTextColor() {
        if (showingOutcome()) {
            return outcomeColor();
        }
        return upgrade != null && !upgrade.ok() ? 0xFFB3BB : ready() ? 0xFFFFFF : 0xB7A9CE;
    }

    private class UseButton extends AbstractButton {
        UseButton(int x, int y) {
            super(x, y, 98, 16, Component.translatable(TEXT + "infuse"));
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
            graphics.blit(PARTS, getX(), getY(), 0, row * 16, width, height, 256, 256);
            centered(graphics, getMessage(), getX() + width / 2, getY() + 4, buttonTextColor(), width - 14, true);
        }

        @Override
        protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
