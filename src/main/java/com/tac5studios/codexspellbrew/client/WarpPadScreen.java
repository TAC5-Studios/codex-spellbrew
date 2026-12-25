package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.network.PadChoice;
import com.tac5studios.codexspellbrew.network.PadList;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.lwjgl.glfw.GLFW;

/** The other pads in reach: pick one to go there. The name on top is this pad's own and can be typed over. */
public final class WarpPadScreen extends Screen {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/warp_pads.png");
    private static final int WIDTH = 190;
    private static final int HEIGHT = 190;
    private static final int ROWS = 6;
    private static final int ROW = 21;
    private static final int LIST_X = 15;
    private static final int LIST_Y = 51;
    private static final int LIST_WIDTH = 160;
    private static final int BAR = 196;
    private static final int NAME_LENGTH = 32;
    private static final int TEXT = 0xE6DAFF;
    private static final int SOFT = 0x9C88C4;
    private static final int AQUA = 0x7FF0FA;

    private final PadList pads;
    private EditBox name;
    private String saved;
    private int left;
    private int top;
    private int first;

    private WarpPadScreen(PadList pads) {
        super(Component.translatable("screen.codex_spellbrew.warp_pads"));
        this.pads = pads;
        saved = pads.name().getString();
    }

    public static void open(PadList pads) {
        Minecraft.getInstance().setScreen(new WarpPadScreen(pads));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        String typed = name == null ? saved : name.getValue();
        name = new EditBox(font, left + 24, top + 25, WIDTH - 48, 12, Component.translatable("screen.codex_spellbrew.pad_name"));
        name.setBordered(false);
        name.setMaxLength(NAME_LENGTH);
        name.setTextColor(AQUA);
        name.setTextColorUneditable(AQUA);
        name.setValue(typed);
        name.setEditable(pads.mayRename());
        name.setCanLoseFocus(true);
        name.moveCursorToStart(false);
        if (pads.mayRename()) {
            addRenderableWidget(name);
        } else {
            addRenderableOnly(name);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        RenderSystem.enableBlend();
        g.blit(TEXTURE, left, top, 0, 0, WIDTH, HEIGHT);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, left + WIDTH / 2, top + 9, TEXT);
        if (pads.others().isEmpty()) {
            g.drawCenteredString(font, Component.translatable("screen.codex_spellbrew.no_pads"), left + WIDTH / 2, top + LIST_Y + 50, SOFT);
            return;
        }
        for (int i = 0; i < Math.min(ROWS, pads.others().size() - first); i++) {
            PadList.Pad pad = pads.others().get(first + i);
            int x = left + LIST_X;
            int y = top + LIST_Y + i * ROW;
            boolean hovered = rowAt(mouseX, mouseY) == first + i;
            RenderSystem.enableBlend();
            g.blit(TEXTURE, x, y, 0, hovered ? BAR + 20 : BAR, LIST_WIDTH, 20);
            int climb = pad.pos().getY() - pads.here().getY();
            g.blit(TEXTURE, x + 5, y + 5, 164 + (climb > 1 ? 0 : climb < -1 ? 11 : 22), hovered ? BAR + 11 : BAR, 10, 10);
            g.drawString(font, font.plainSubstrByWidth(pad.name().getString(), LIST_WIDTH - 26), x + 20, y + 6, hovered ? 0xFFFFFF : TEXT, false);
        }
        int hidden = pads.others().size() - ROWS;
        if (hidden > 0) {
            int track = ROWS * ROW - 1;
            int size = Math.max(12, track * ROWS / pads.others().size());
            int at = (track - size) * first / hidden;
            g.fill(left + WIDTH - 12, top + LIST_Y + at, left + WIDTH - 10, top + LIST_Y + at + size, 0xFF6FE8F2);
        }
    }

    private int rowAt(double mouseX, double mouseY) {
        int x = (int) mouseX - left - LIST_X;
        int y = (int) mouseY - top - LIST_Y;
        int row = first + Math.floorDiv(y, ROW);
        return x >= 0 && x < LIST_WIDTH && y >= 0 && y < ROWS * ROW && row < pads.others().size() ? row : -1;
    }

    private void rename() {
        String typed = name.getValue().strip();
        if (pads.mayRename() && !typed.equals(saved)) {
            saved = typed;
            PacketDistributor.sendToServer(new PadChoice(pads.here(), pads.here(), typed));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = rowAt(mouseX, mouseY);
        if (row >= 0) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WARP_PICK.get(), 1, 0.7F));
            PacketDistributor.sendToServer(new PadChoice(pads.here(), pads.others().get(row).pos(), ""));
            onClose();
            return true;
        }
        if (!name.isMouseOver(mouseX, mouseY)) {
            setFocused(null);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        first = Mth.clamp(first - (int) Math.signum(scrollY), 0, Math.max(0, pads.others().size() - ROWS));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (name.isFocused()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                rename();
                setFocused(null);
                return true;
            }
        } else if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        rename();
        super.removed();
    }
}
