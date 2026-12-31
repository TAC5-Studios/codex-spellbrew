package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.magus.Purse;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A trade paid from a balance needs no coins in the payment slots. */
@SuppressWarnings({"unused", "FieldCanBeLocal"}) // called by the game; the fields are the game's own
@Mixin(MerchantContainer.class)
public class MerchantContainerMixin {
    @Shadow
    @Final
    private Merchant merchant;
    @Shadow
    @Final
    private NonNullList<ItemStack> itemStacks;
    @Shadow
    private MerchantOffer activeOffer;
    @Shadow
    private int selectionHint;
    @Shadow
    private int futureXp;

    @Unique
    private MerchantOffer codex_spellbrew$picked() {
        return selectionHint >= 0 && selectionHint < merchant.getOffers().size() ? merchant.getOffers().get(selectionHint) : null;
    }

    @Inject(method = "updateSellItem", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$fromBalance(CallbackInfo ci) {
        MerchantOffer offer = codex_spellbrew$picked();
        if (!Purse.asks(offer)) {
            return;
        }
        ci.cancel();
        // The client doesn't know the balance; it shows what the server puts in the slot.
        if (merchant.getTradingPlayer() instanceof ServerPlayer player) {
            boolean can = Purse.affords(player, offer, itemStacks.get(0), itemStacks.get(1));
            activeOffer = can ? offer : null;
            futureXp = can ? offer.getXp() : 0;
            itemStacks.set(2, can ? offer.assemble() : ItemStack.EMPTY);
            merchant.notifyTradeUpdated(itemStacks.get(2));
        }
    }

    @Inject(method = "setSelectionHint", at = @At("TAIL"))
    private void codex_spellbrew$tooPoor(int hint, CallbackInfo ci) {
        MerchantOffer offer = codex_spellbrew$picked();
        if (Purse.asks(offer) && merchant.getTradingPlayer() instanceof ServerPlayer player) {
            Purse.complain(player, offer);
        }
    }
}
