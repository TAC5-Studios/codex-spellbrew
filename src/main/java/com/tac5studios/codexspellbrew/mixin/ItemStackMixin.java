package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.effect.DragonWeapons;
import com.tac5studios.codexspellbrew.magus.Purse;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.wish.StarName;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/** Timeless: gear doesn't wear down. Ouroboros: it is reborn instead of breaking. */
@SuppressWarnings({"unused", "DataFlowIssue"}) // called by the game; "this" is the class it is mixed into
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true)
    private void spellbrew$wear(int damage, ServerLevel level, @Nullable LivingEntity holder, Consumer<Item> onBreak, CallbackInfo ci) {
        if (holder != null && PotionPowers.has(holder, ArcanePotion.TIMELESS)) {
            ci.cancel();
        } else if (DragonWeapons.cheatsDeath((ItemStack) (Object) this, damage, holder)) {
            ci.cancel();
        }
    }

    /** A name Aurelios wrote, or a price. */
    @Inject(method = "getHoverName", at = @At("HEAD"), cancellable = true)
    private void spellbrew$starName(CallbackInfoReturnable<Component> cir) {
        StarName name = ((ItemStack) (Object) this).get(ModComponents.STAR_NAME.get());
        if (name != null) {
            cir.setReturnValue(name.shown());
            return;
        }
        // A price in the server's currency is called what the server's economy calls it.
        Component price = Purse.shown((ItemStack) (Object) this);
        if (price != null) {
            cir.setReturnValue(price);
        }
    }
}
