package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.magus.Purse;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prices in the server's currency go along with the trades. */
@SuppressWarnings({"unused", "DataFlowIssue"}) // called by the game; "this" is the class it is mixed into
@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "sendMerchantOffers", at = @At("HEAD"))
    private void codex_spellbrew$tags(int menu, MerchantOffers offers, int level, int xp, boolean progress, boolean restocks, CallbackInfo ci) {
        Purse.sendTags((ServerPlayer) (Object) this, offers);
    }
}
