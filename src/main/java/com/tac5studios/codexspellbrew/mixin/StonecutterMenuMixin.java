package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.drop.EssenceConversion;
import com.tac5studios.codexspellbrew.drop.EssenceCutter;
import com.tac5studios.codexspellbrew.drop.PendingRolls;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives the shard recipes a rolled Essence of Magic amount. */
@SuppressWarnings("unused") // mixin
@Mixin(StonecutterMenu.class)
public abstract class StonecutterMenuMixin implements EssenceCutter {
    @Shadow
    @Final
    Slot resultSlot;
    @Shadow
    @Final
    public Container container;
    @Unique
    private Player codex_spellbrew$player;
    @Unique
    private Tier codex_spellbrew$shownTier;

    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("RETURN"))
    private void codex_spellbrew$keepPlayer(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        codex_spellbrew$player = inventory.player;
    }

    @Inject(method = "setupResultSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/StonecutterMenu;broadcastChanges()V"))
    private void codex_spellbrew$rollEssence(CallbackInfo ci) {
        ItemStack result = resultSlot.getItem();
        codex_spellbrew$shownTier = result.is(ModItems.ESSENCE_OF_MAGIC.get())
                ? ModItems.essenceTier(container.getItem(0).getItem()) : null;
        if (codex_spellbrew$shownTier != null) {
            result.setCount(PendingRolls.amount(codex_spellbrew$player, codex_spellbrew$shownTier));
        }
    }

    @Override
    public void codex_spellbrew$onTake(Player player, ItemStack leftInSlot) {
        if (codex_spellbrew$shownTier != null) {
            PendingRolls.used(player, codex_spellbrew$shownTier);
            EssenceConversion.dropLeftover(player, leftInSlot);
        }
    }
}
