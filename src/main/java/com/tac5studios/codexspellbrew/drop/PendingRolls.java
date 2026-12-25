package com.tac5studios.codexspellbrew.drop;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.ShardSettings;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Essence of Magic amount each player gets from their next shard of a tier. It is rolled once and
 * kept until a shard is used, so re-opening the menu or clicking again can't get a better roll.
 */
@SuppressWarnings("resource") // levels are the game's to close
public final class PendingRolls {
    private static final Map<UUID, Map<Tier, Integer>> ROLLS = new HashMap<>();

    private PendingRolls() {
    }

    /** The amount to show. The client only shows the lowest amount until the server sends the real one. */
    public static int amount(Player player, Tier tier) {
        int[] range = ShardSettings.ESSENCE_OF_MAGIC.getOrDefault(tier, new int[]{1, 1});
        if (player.level().isClientSide()) {
            return range[0];
        }
        Map<Tier, Integer> rolls = ROLLS.computeIfAbsent(player.getUUID(), id -> new EnumMap<>(Tier.class));
        Integer rolled = rolls.get(tier);
        if (rolled == null || rolled < range[0] || rolled > range[1]) {
            rolled = ShardRoller.essenceAmount(tier, player.getRandom());
            rolls.put(tier, rolled);
        }
        return rolled;
    }

    /** A shard was used: the next one gets a new roll. */
    public static void used(Player player, Tier tier) {
        if (player.level().isClientSide()) {
            return;
        }
        Map<Tier, Integer> rolls = ROLLS.get(player.getUUID());
        if (rolls != null) {
            rolls.remove(tier);
        }
    }

    public static void clear() {
        ROLLS.clear();
    }
}
