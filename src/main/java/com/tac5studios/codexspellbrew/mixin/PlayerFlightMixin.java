package com.tac5studios.codexspellbrew.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Dragon wings open in the air like an elytra. */
@SuppressWarnings("unused") // called by the game
@Mixin(Player.class)
public class PlayerFlightMixin {
    @WrapOperation(method = "tryToStartFallFlying", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean spellbrew$wings(ItemStack chest, LivingEntity entity, Operation<Boolean> original) {
        return Wings.carry(entity) || original.call(chest, entity);
    }
}
