package com.tac5studios.codexspellbrew.drop;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AnvilUpdateEvent;

/** Essence Shard alone in the anvil's first slot -> Essence of Magic. One shard is used per take. */
@SuppressWarnings("resource") // levels are the game's to close
public final class EssenceConversion {
    @SubscribeEvent
    public void onAnvil(AnvilUpdateEvent event) {
        Tier tier = anvilTier(event.getLeft(), event.getRight());
        if (tier == null) {
            return;
        }
        event.setOutput(new ItemStack(ModItems.ESSENCE_OF_MAGIC.get(), PendingRolls.amount(event.getPlayer(), tier)));
        event.setCost(0);
        event.setMaterialCost(0);
    }

    /** Tier of a lone Essence Shard in the anvil's first slot, or null when there is nothing to convert. */
    public static Tier anvilTier(ItemStack left, ItemStack right) {
        return Features.anvil && right.isEmpty() ? ModItems.essenceTier(left.getItem()) : null;
    }

    /** Shift-clicking into a nearly full inventory leaves part of the result behind; hand it to the player. */
    public static void dropLeftover(Player player, ItemStack leftInSlot) {
        if (!player.level().isClientSide() && leftInSlot.is(ModItems.ESSENCE_OF_MAGIC.get())) {
            player.drop(leftInSlot.copy(), false);
        }
    }
}
