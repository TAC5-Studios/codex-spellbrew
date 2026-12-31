package com.tac5studios.codexspellbrew.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Dragon wings carry like an elytra that never wears out. */
@SuppressWarnings({"unused", "DataFlowIssue"}) // called by the game; "this" is the class it is mixed into
@Mixin(LivingEntity.class)
public class LivingFlightMixin {
    @ModifyReturnValue(method = "canGlide", at = @At("RETURN"))
    private boolean spellbrew$wings(boolean glides) {
        LivingEntity self = (LivingEntity) (Object) this;
        return glides || !self.onGround() && !self.isPassenger() && !self.hasEffect(MobEffects.LEVITATION) && Wings.carry(self);
    }

    @WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/Util;getRandom(Ljava/util/List;Lnet/minecraft/util/RandomSource;)Ljava/lang/Object;"))
    private Object spellbrew$noElytra(List<?> slots, RandomSource random, Operation<Object> original) {
        return slots.isEmpty() ? EquipmentSlot.CHEST : original.call(slots, random);
    }

    @WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void spellbrew$noWear(ItemStack chest, int amount, LivingEntity entity, EquipmentSlot slot, Operation<Void> original) {
        if (!Wings.carry(entity)) {
            original.call(chest, amount, entity, slot);
        }
    }
}
