package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Wish;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Surefoot: cobwebs, powder snow and berry bushes don't hold on, honey doesn't shorten a jump. Wraithstep: ghosts pass through mobs. */
@SuppressWarnings({"unused", "ConstantValue"}) // called by the game; "this" is the class it is mixed into
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
    private void spellbrew$walkOn(BlockState state, Vec3 slowdown, CallbackInfo ci) {
        if ((Object) this instanceof LivingEntity entity && (PotionPowers.has(entity, ArcanePotion.SUREFOOT) || state.is(Blocks.COBWEB) && Blessings.has(entity, Wish.WEBWALKER))) {
            entity.resetFallDistance();
            ci.cancel();
        }
    }

    /** Ghosts and whoever they walk into don't push each other. */
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void spellbrew$passThrough(Entity other, CallbackInfo ci) {
        if ((Object) this instanceof LivingEntity self && self.hasEffect(ModEffects.WRAITH) || other instanceof LivingEntity them && them.hasEffect(ModEffects.WRAITH)) {
            ci.cancel();
        }
    }

    @Inject(method = "getBlockJumpFactor", at = @At("RETURN"), cancellable = true)
    private void spellbrew$fullJump(CallbackInfoReturnable<Float> cir) {
        if (cir.getReturnValueF() < 1 && (Object) this instanceof LivingEntity entity && PotionPowers.has(entity, ArcanePotion.SUREFOOT)) {
            cir.setReturnValue(1F);
        }
    }
}
