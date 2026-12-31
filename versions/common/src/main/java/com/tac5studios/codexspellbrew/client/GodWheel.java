package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.Keys;
import com.tac5studios.codexspellbrew.compat.SpellScreen;
import com.tac5studios.codexspellbrew.compat.Draw;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/** Shown while the key is held: point at a dragon and let go to call it. */
@SuppressWarnings("deprecation")
final class GodWheel extends SpellScreen {
    private static final int RADIUS = 62;
    private static final int CENTER = 18;
    private static final int HEAD = 40;
    private static final int GRAY = 0x6A7080;

    private final List<String> gods;
    private int age;

    GodWheel(List<String> gods) {
        super(Component.translatable("key.codex_spellbrew.god"));
        this.gods = gods;
    }

    private static int color(String god) {
        return switch (god) {
            case "apophis" -> 0xE8283C;
            case "tiamat" -> 0xB56AFF;
            case "fafnir" -> 0xFFC83A;
            case "quetzalcoatl" -> 0x35E0B8;
            default -> 0x4FA8FF;
        };
    }

    /** The dragon the mouse points at, -1 near the middle. */
    private int pointed(double mouseX, double mouseY) {
        double x = mouseX - width / 2.0;
        double y = mouseY - height / 2.0;
        if (x * x + y * y < CENTER * CENTER) {
            return -1;
        }
        double turn = Math.atan2(y, x) + Math.PI / 2;
        return Math.floorMod((int) Math.round(turn / (Math.PI * 2) * gods.size()), gods.size());
    }

    @Override
    public void tick() {
        age++;
        if (minecraft != null && (minecraft.player == null || !minecraft.player.isAlive())) {
            onClose();
        }
    }

    @Override
    protected boolean released(int key, int scan, int modifiers) {
        if (Keys.isActive(GodKey.KEY, key, scan) || Keys.is(GodKey.KEY, key, scan)) {
            pick();
            return true;
        }
        return super.released(key, scan, modifiers);
    }

    @Override
    protected boolean letGo(double x, double y, int button) {
        if (Keys.isMouse(GodKey.KEY, button)) {
            pick();
            return true;
        }
        return super.letGo(x, y, button);
    }

    @Override
    protected boolean clicked(double x, double y, int button) {
        if (!Keys.isMouse(GodKey.KEY, button)) {
            pick();
        }
        return true;
    }

    private void pick() {
        if (minecraft == null) {
            return;
        }
        double scaleX = (double) width / minecraft.getWindow().getScreenWidth();
        double scaleY = (double) height / minecraft.getWindow().getScreenHeight();
        int god = pointed(minecraft.mouseHandler.xpos() * scaleX, minecraft.mouseHandler.ypos() * scaleY);
        onClose();
        if (god >= 0) {
            GodKey.call(gods.get(god));
        }
    }

    private TextureAtlasSprite sprite(String name) {
        return ((TextureAtlas) Objects.requireNonNull(minecraft).getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES))
                .getSprite(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, name));
    }

    private void picture(GuiGraphics graphics, String name, int x, int y, int size, int rgb, float alpha) {
        Draw.sprite(graphics, sprite(name), x - size / 2, y - size / 2, size, size, (rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha);
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0x50060812);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        float open = Mth.clamp((age + partialTick) / 4F, 0F, 1F);
        int cx = width / 2;
        int cy = height / 2;
        int pointed = pointed(mouseX, mouseY);
        int lit = pointed < 0 ? 0x6FF2EE : color(gods.get(pointed));
        Draw.push(graphics);
        Draw.move(graphics, cx, cy);
        Draw.turn(graphics, (age + partialTick) * 0.8F);
        picture(graphics, "rune_circle", 0, 0, (int) (RADIUS * 3.1F * open), lit, 0.55F);
        Draw.pop(graphics);
        for (int i = 0; i < gods.size(); i++) {
            String god = gods.get(i);
            double angle = Math.PI * 2 * i / gods.size() - Math.PI / 2;
            int x = cx + (int) Math.round(Math.cos(angle) * RADIUS * open);
            int y = cy + (int) Math.round(Math.sin(angle) * RADIUS * open);
            int left = GodKey.secondsLeft(god);
            boolean on = i == pointed;
            int tint = left > 0 ? GRAY : color(god);
            picture(graphics, "dragon_glow", x, y, on ? 84 : 62, tint, on ? 0.9F : 0.4F);
            picture(graphics, "dragon_head", x, y, on ? HEAD + 8 : HEAD, tint, 1F);
            if (left == 0) {
                picture(graphics, "dragon_head_eye", x, y, on ? HEAD + 8 : HEAD, 0xFFFFFF, 1F);
            }
            Component name = Component.translatable("enchantment.codex_spellbrew." + god);
            Draw.centered(graphics, font, name, x, y + 22, on ? 0xFFFFFF : 0xC8D0DA);
            if (left > 0) {
                Draw.centered(graphics, font, String.format("%d:%02d", left / 60, left % 60), x, y + 32, 0xFF9A7A);
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
