package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Wish;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Steady hunger: a quarter less. */
@SuppressWarnings({"unused", "DataFlowIssue"}) // called by the game; "this" is the class it is mixed into
@Mixin(Player.class)
public abstract class PlayerHungerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float spellbrew$steady(float exhaustion) {
        return Blessings.has((Player) (Object) this, Wish.STEADY_HUNGER) ? exhaustion * 0.75F : exhaustion;
    }
}
