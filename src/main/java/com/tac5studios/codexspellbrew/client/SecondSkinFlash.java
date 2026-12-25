package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** Second Skin seen from the inside: a pale woven shell lights up around the edge of the screen when your own block goes off. */
final class SecondSkinFlash {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "second_skin");
    private static final ResourceLocation SHELL = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/gui/second_skin.png");
    private static final float LENGTH_MS = 750;

    private static long start;

    static void show() {
        start = Util.getMillis();
    }

    static void render(@NotNull GuiGraphics graphics, @NotNull DeltaTracker delta) {
        float k = (Util.getMillis() - start) / LENGTH_MS;
        float strength = ClientSettings.secondSkinFlash;
        if (start == 0 || k >= 1 || strength <= 0) {
            return;
        }
        // Snaps in, then eases out while the shell widens past the screen.
        float alpha = Math.min(1, k * 12) * (1 - k) * (1 - k) * strength;
        float grow = 1 + 0.10F * k;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1F, 1F, 1F, Math.min(1, alpha));
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2F, height / 2F, 0);
        graphics.pose().scale(grow, grow, 1);
        graphics.pose().translate(-width / 2F, -height / 2F, 0);
        graphics.blit(SHELL, 0, 0, width, height, 0, 0, 512, 288, 512, 288);
        graphics.pose().popPose();
        graphics.setColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    private SecondSkinFlash() {
    }
}
