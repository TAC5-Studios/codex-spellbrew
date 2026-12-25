package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.magus.Purse;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Taking the goods is what pays for them. */
@SuppressWarnings("unused") // called by the game
@Mixin(MerchantResultSlot.class)
public abstract class MerchantResultSlotMixin extends Slot {
    @Shadow
    @Final
    private MerchantContainer slots;
    @Shadow
    @Final
    private Merchant merchant;

    private MerchantResultSlotMixin(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    /** The balance may have changed since the goods were laid out. */
    @Override
    public boolean mayPickup(@NotNull Player taker) {
        MerchantOffer offer = slots.getActiveOffer();
        if (taker instanceof ServerPlayer player && Purse.asks(offer) && !Purse.affords(player, offer, slots.getItem(0), slots.getItem(1))) {
            slots.updateSellItem();
            return false;
        }
        return super.mayPickup(taker);
    }

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void codex_spellbrew$pay(Player taker, ItemStack goods, CallbackInfo ci) {
        MerchantOffer offer = slots.getActiveOffer();
        if (!(taker instanceof ServerPlayer player) || !Purse.asks(offer)) {
            return;
        }
        ci.cancel();
        if (!Purse.charge(player, offer, slots.getItem(0), slots.getItem(1))) {
            goods.setCount(0);
            slots.updateSellItem();
            return;
        }
        checkTakeAchievements(goods);
        merchant.notifyTrade(offer);
        player.awardStat(Stats.TRADED_WITH_VILLAGER);
        merchant.overrideXp(merchant.getVillagerXp() + offer.getXp());
        // Lays out the next one, if there is one.
        slots.setItem(0, slots.getItem(0));
        slots.setItem(1, slots.getItem(1));
    }
}
