package com.tac5studios.codexspellbrew.drop;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.ShardSettings;
import com.tac5studios.codexspellbrew.config.ShardSettings.Group;
import com.tac5studios.codexspellbrew.item.ShardItem;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/** Rolls shard drops for one kill or one loot chest. */
public final class ShardRoller {
    private ShardRoller() {
    }

    /** One kill: roll chance (picked inside its range), then the drop chance, then the shard. */
    public static ItemStack rollKill(RandomSource random, Group group) {
        int[] range = ShardSettings.rollChance;
        int rollChance = range[0] + random.nextInt(range[1] - range[0] + 1);
        if (!percent(random, rollChance) || !percent(random, ShardSettings.mobDropChance)) {
            return ItemStack.EMPTY;
        }
        return pickShard(random, group);
    }

    /** One loot chest: the chest drop chance, then a shard with the normal weights. */
    public static ItemStack rollChest(RandomSource random) {
        if (!percent(random, ShardSettings.chestDropChance)) {
            return ItemStack.EMPTY;
        }
        return pickShard(random, Group.NORMAL);
    }

    private static ItemStack pickShard(RandomSource random, Group group) {
        if (percent(random, ShardSettings.divineShare)) {
            return new ItemStack(ModItems.DIVINE_SHARD.get());
        }
        Tier tier = pickTier(random, ShardSettings.WEIGHTS.get(group));
        if (tier == null) {
            return ItemStack.EMPTY;
        }
        return shardOf(tier != Tier.COMMON && random.nextBoolean() ? ModItems.ASCENSION_SHARDS.get(tier).get() : ModItems.ESSENCE_SHARDS.get(tier).get(), random);
    }

    private static ItemStack shardOf(ShardItem item, RandomSource random) {
        ItemStack shard = new ItemStack(item);
        rollSuccess(shard, item.kind(), random);
        return shard;
    }

    /** An Essence Shard with the normal weights. */
    public static ItemStack rollEssence(RandomSource random) {
        Tier tier = pickTier(random, ShardSettings.WEIGHTS.get(Group.NORMAL));
        return shardOf(ModItems.ESSENCE_SHARDS.get(tier == null ? Tier.COMMON : tier).get(), random);
    }

    /** An Essence Shard of this tier. */
    public static ItemStack essence(Tier tier, RandomSource random) {
        return shardOf(ModItems.ESSENCE_SHARDS.get(tier).get(), random);
    }

    /** The same Essence Shard one tier higher; anything else, and S Class, comes back as it is. */
    public static ItemStack raise(ItemStack shard) {
        if (!(shard.getItem() instanceof ShardItem item) || item.kind() != ShardItem.Kind.ESSENCE || item.tier() == Tier.S_CLASS) {
            return shard;
        }
        return shard.transmuteCopy(ModItems.ESSENCE_SHARDS.get(Tier.values()[item.tier().ordinal() + 1]).get());
    }

    /** Gives a shard its success chance: a random step of 5 inside the configured range. */
    public static void rollSuccess(ItemStack shard, ShardItem.Kind kind, RandomSource random) {
        int[] range = kind == ShardItem.Kind.ASCENSION ? ShardSettings.ascensionSuccess : ShardSettings.essenceSuccess;
        shard.set(ModComponents.SUCCESS.get(), rollPercent(range, random));
    }

    /** A random step of 5 inside the range. */
    public static int rollPercent(int[] range, RandomSource random) {
        int low = (range[0] + 4) / 5;
        int high = Math.max(low, range[1] / 5);
        return 5 * (low + random.nextInt(high - low + 1));
    }

    private static Tier pickTier(RandomSource random, Map<Tier, Integer> weights) {
        if (weights == null) {
            return null;
        }
        int total = 0;
        for (int w : weights.values()) {
            total += w;
        }
        if (total <= 0) {
            return null;
        }
        int r = random.nextInt(total);
        for (Map.Entry<Tier, Integer> e : weights.entrySet()) {
            r -= e.getValue();
            if (r < 0) {
                return e.getKey();
            }
        }
        return null;
    }

    private static boolean percent(RandomSource random, int chance) {
        return chance > 0 && random.nextInt(100) < chance;
    }

    /** Essence of Magic made from one Essence Shard of the given tier. */
    public static int essenceAmount(Tier tier, RandomSource random) {
        int[] range = ShardSettings.ESSENCE_OF_MAGIC.get(tier);
        if (range == null) {
            return 1;
        }
        return range[0] + random.nextInt(range[1] - range[0] + 1);
    }
}
