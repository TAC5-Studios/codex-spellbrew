package com.tac5studios.codexspellbrew.compat;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Hands items over; what does not fit lands at the player's feet. */
public final class Gifts {
    public static void giveItemToPlayer(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        Level level = player.level();
        ItemStack left = stack.copy();
        // A full inventory in creative swallows what is added to it.
        if (!player.hasInfiniteMaterials() || player.getInventory().getFreeSlot() >= 0) {
            player.getInventory().add(left);
        }
        if (left.getCount() != stack.getCount()) {
            float pitch = ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1) * 2;
            level.playSound(null, player.getX(), player.getY() + 0.5, player.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, pitch);
        }
        if (!left.isEmpty() && !level.isClientSide()) {
            ItemEntity dropped = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), left);
            dropped.setPickUpDelay(40);
            dropped.setDeltaMovement(dropped.getDeltaMovement().multiply(0, 1, 0));
            level.addFreshEntity(dropped);
        }
    }

    private Gifts() {
    }
}
