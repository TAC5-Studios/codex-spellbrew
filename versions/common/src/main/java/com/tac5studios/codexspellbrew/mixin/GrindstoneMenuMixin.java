package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** The grindstone strips Common and Rare Spellbrew enchants; Epic and up stay on. */
@SuppressWarnings("unused") // mixin
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {
    @Inject(method = "computeResult", at = @At("RETURN"), cancellable = true)
    private void codex_spellbrew$keepHighTiers(ItemStack top, ItemStack bottom, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = cir.getReturnValue();
        if (result.isEmpty()) {
            return;
        }
        ItemStack kept = top.isEmpty() ? bottom : top;
        if (!top.isEmpty() && !bottom.isEmpty() && !codex_spellbrew$locked(bottom).isEmpty()) {
            cir.setReturnValue(ItemStack.EMPTY); // merging would destroy the second item's locked enchants
            return;
        }
        List<GearEnchants.Applied> locked = codex_spellbrew$locked(kept);
        if (!locked.isEmpty()) {
            EnchantmentHelper.updateEnchantments(result, enchants -> locked.forEach(a -> enchants.set(a.holder(), a.level())));
            boolean single = top.isEmpty() || bottom.isEmpty();
            if (single && EnchantmentHelper.getEnchantmentsForCrafting(result).equals(EnchantmentHelper.getEnchantmentsForCrafting(kept))) {
                cir.setReturnValue(ItemStack.EMPTY); // nothing to strip
                return;
            }
        }
        GearEnchants.pruneTiers(result);
    }

    @Unique
    private static List<GearEnchants.Applied> codex_spellbrew$locked(ItemStack stack) {
        return GearEnchants.on(stack).stream().filter(a -> a.tier().ordinal() >= Tier.EPIC.ordinal()).toList();
    }
}
