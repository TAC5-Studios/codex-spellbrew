package com.tac5studios.codexspellbrew.mixin;

import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.drop.EssenceConversion;
import com.tac5studios.codexspellbrew.drop.PendingRolls;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Essence of Magic from shards at no XP cost, no cost limit, and no using up gear with Spellbrew enchants. */
@SuppressWarnings("unused") // mixin
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;

    private AnvilMenuMixin(MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition slots) {
        super(type, id, inventory, access, slots);
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$mayPickup(Player player, boolean hasItem, CallbackInfoReturnable<Boolean> cir) {
        if (EssenceConversion.anvilTier(inputSlots.getItem(0), inputSlots.getItem(1)) != null
                && resultSlots.getItem(0).is(ModItems.ESSENCE_OF_MAGIC.get())) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$onTake(Player player, ItemStack taken, CallbackInfo ci) {
        ItemStack left = inputSlots.getItem(0);
        // Shift-clicking hands this method an already-emptied stack, so only the inputs are checked.
        Tier tier = EssenceConversion.anvilTier(left, inputSlots.getItem(1));
        if (tier == null) {
            return;
        }
        PendingRolls.used(player, tier);
        EssenceConversion.dropLeftover(player, resultSlots.getItem(0));
        ItemStack rest = left.copy();
        rest.shrink(1);
        cost.set(0);
        inputSlots.setItem(0, rest);
        access.execute((level, pos) -> level.levelEvent(1030, pos, 0));
        ci.cancel();
    }

    /** Gear with Spellbrew enchants can't be used up as the second item; its enchants would be lost. */
    @Inject(method = "createResult", at = @At("RETURN"))
    private void codex_spellbrew$protectSecondItem(CallbackInfo ci) {
        if (!resultSlots.getItem(0).isEmpty() && !GearEnchants.on(inputSlots.getItem(1)).isEmpty()) {
            resultSlots.setItem(0, ItemStack.EMPTY);
            cost.set(0);
        }
    }

    /** Lifts the "Too Expensive!" limit. Stacks of items still can't be enchanted. */
    @ModifyConstant(method = "createResult", constant = @Constant(intValue = 40, ordinal = 2), require = 0)
    private int codex_spellbrew$noCap(int cap) {
        return Features.noAnvilCap && inputSlots.getItem(0).getCount() <= 1 ? Integer.MAX_VALUE : cap;
    }
}
