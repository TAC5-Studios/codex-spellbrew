package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.drop.EssenceCutter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The stonecutter's result slot: tells the menu when a result is taken, before the shard is used up. */
@SuppressWarnings("unused") // mixin
@Mixin(targets = "net.minecraft.world.inventory.StonecutterMenu$2")
public abstract class StonecutterResultSlotMixin extends Slot {
    @Shadow
    @Final
    StonecutterMenu this$0;

    private StonecutterResultSlotMixin(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    private void codex_spellbrew$onTake(Player player, ItemStack taken, CallbackInfo ci) {
        ((EssenceCutter) this$0).codex_spellbrew$onTake(player, getItem());
    }
}
