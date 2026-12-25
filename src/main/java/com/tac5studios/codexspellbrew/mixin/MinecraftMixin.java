package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hunter's Sense: creatures glow through walls, on this screen only. */
@SuppressWarnings("unused") // called by the game
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Shadow
    @Nullable
    public LocalPlayer player;

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void spellbrew$huntersSense(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (player != null && entity != player && entity instanceof LivingEntity && !(entity instanceof ArmorStand)
                && PotionPowers.has(player, ArcanePotion.HUNTERS_SENSE) && entity.distanceTo(player) <= Stat.HUNTERS_SENSE_RANGE.shown()) {
            cir.setReturnValue(true);
        }
    }
}
