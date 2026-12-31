package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.config.Features;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Shows the real cost where the game would say "Too Expensive!". */
@SuppressWarnings("unused") // mixin
@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin {
    @ModifyConstant(method = "renderLabels", constant = @Constant(intValue = 40), require = 0)
    private int codex_spellbrew$noCap(int cap) {
        return Features.noAnvilCap ? Integer.MAX_VALUE : cap;
    }
}
