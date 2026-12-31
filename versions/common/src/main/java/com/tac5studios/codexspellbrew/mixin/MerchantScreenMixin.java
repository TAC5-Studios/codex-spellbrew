package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.client.PriceText;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A price in the server's currency is written out, the way the server's economy writes it. */
@SuppressWarnings("unused") // called by the game
@Mixin(MerchantScreen.class)
public class MerchantScreenMixin {
    @Inject(method = "renderAndDecorateCostA", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$written(GuiGraphics g, ItemStack real, ItemStack base, int x, int y, CallbackInfo ci) {
        if (PriceText.draw(g, real, base, x, y)) {
            ci.cancel();
        }
    }
}
