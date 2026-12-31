package com.tac5studios.codexspellbrew.mixin;

import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Villager.class)
public interface VillagerInvoker {
    /** Adds the trades of the level he is on. */
    @Invoker("updateTrades")
    void codex_spellbrew$learn();
}
