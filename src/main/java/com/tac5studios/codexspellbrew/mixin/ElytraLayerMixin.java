package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dragon wings are seen instead of an elytra, which still works. */
@SuppressWarnings("unused") // called by the game
@Mixin(ElytraLayer.class)
public class ElytraLayerMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void spellbrew$hide(ItemStack stack, LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (Wings.on(entity) != null) {
            cir.setReturnValue(false);
        }
    }
}
