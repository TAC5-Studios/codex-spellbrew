package com.tac5studios.codexspellbrew.drop;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Added to the stonecutter menu so its result slot can report a take. */
public interface EssenceCutter {
    void codex_spellbrew$onTake(Player player, ItemStack leftInSlot);
}
