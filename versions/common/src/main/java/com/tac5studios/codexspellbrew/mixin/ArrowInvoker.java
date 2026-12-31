package com.tac5studios.codexspellbrew.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets Essence Draw's bolt pierce. */
@Mixin(AbstractArrow.class)
public interface ArrowInvoker {
    @Invoker("setPierceLevel")
    void spellbrew$pierce(byte level);

    @Accessor("baseDamage")
    double spellbrew$damage();
}
