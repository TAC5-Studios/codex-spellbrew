package com.tac5studios.codexspellbrew.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps someone with dragon wings in the air. An elytra worn as well doesn't wear down. */
@SuppressWarnings("unused") // called by the game
@Mixin(LivingEntity.class)
public class LivingFlightMixin {
    @WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean spellbrew$wings(ItemStack chest, LivingEntity entity, Operation<Boolean> original) {
        return Wings.carry(entity) || original.call(chest, entity);
    }

    @WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;elytraFlightTick(Lnet/minecraft/world/entity/LivingEntity;I)Z"))
    private boolean spellbrew$noWear(ItemStack chest, LivingEntity entity, int ticks, Operation<Boolean> original) {
        return Wings.carry(entity) || original.call(chest, entity, ticks);
    }
}
