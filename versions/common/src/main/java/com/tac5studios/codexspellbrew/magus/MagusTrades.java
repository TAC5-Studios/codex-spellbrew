package com.tac5studios.codexspellbrew.magus;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.config.MagusSettings;
import com.tac5studios.codexspellbrew.drop.ShardRoller;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** What the Magus sells: one tier per level, a book and an Essence Shard each, and a Divine Tome for a Master. */
public final class MagusTrades {
    private static final Tier[] LEVELS = {Tier.COMMON, Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS};
    private static final int[] BOOK_XP = {3, 10, 20, 30, 30};
    private static final int[] SHARD_XP = {2, 6, 12, 18, 30};
    private static final int APPRENTICE = 2;
    private static final int MASTER = 5;
    private static final int GRIMOIRE_XP = 10;
    private static final int GOD_XP = 30;
    private static final float BOOK_HAGGLE = 0.2F;
    private static final float SHARD_HAGGLE = 0.05F;

    /** Everything he offers from this level on, each made anew for every Magus. Null for what is switched off. */
    public static List<Function<RandomSource, MerchantOffer>> lessons(int level) {
        if (level < 1 || level > LEVELS.length) {
            return List.of();
        }
        Tier tier = LEVELS[level - 1];
        List<Function<RandomSource, MerchantOffer>> offers = new ArrayList<>();
        if (level == APPRENTICE) {
            offers.add(random -> grimoire());
        }
        offers.add(random -> sellBook(tier, random, BOOK_XP[level - 1]));
        offers.add(random -> sellShard(tier, random, SHARD_XP[level - 1]));
        if (level == MASTER) {
            offers.add(MagusTrades::godBook);
        }
        return offers;
    }

    private static MerchantOffer sellBook(Tier tier, RandomSource random, int xp) {
        BookData data = BookData.rollAny(tier, random);
        return data == null ? null : sell(book(tier, data), worth(MagusSettings.BOOKS.get(tier), data.application()), MagusSettings.bookStock, xp, BOOK_HAGGLE);
    }

    private static MerchantOffer sellShard(Tier tier, RandomSource random, int xp) {
        ItemStack shard = ShardRoller.essence(tier, random);
        return sell(shard, worth(MagusSettings.SHARDS.get(tier), shard.getOrDefault(ModComponents.SUCCESS.get(), 50)), MagusSettings.shardStock, xp, SHARD_HAGGLE);
    }

    /** The set price is for 50%: half as much again for 100%, about half for 5%. */
    private static int worth(int price, int percent) {
        return price <= 0 ? 0 : Math.max(1, (int) Math.round(price * (0.5 + percent / 100.0)));
    }

    private static ItemStack book(Tier tier, BookData data) {
        ItemStack book = new ItemStack(ModItems.BOOKS.get(tier).get());
        book.set(ModComponents.BOOK.get(), data);
        return book;
    }

    private static MerchantOffer grimoire() {
        int price = MagusSettings.grimoirePrice;
        if (price <= 0 || MagusSettings.grimoireStock <= 0) {
            return null;
        }
        ItemCost essence = MagusSettings.grimoireEssence > 0 ? new ItemCost(ModItems.ESSENCE_OF_MAGIC.get(), MagusSettings.grimoireEssence) : null;
        Price cost = price(price, essence);
        return new MerchantOffer(cost.first, cost.second, new ItemStack(ModItems.GRIMOIRE.get()), MagusSettings.grimoireStock, GRIMOIRE_XP, BOOK_HAGGLE);
    }

    private static MerchantOffer godBook(RandomSource random) {
        List<SpellEnchant> gods = SpellEnchant.ofTier(Tier.GOD).stream().filter(god -> MagusSettings.godPrice(god) > 0).toList();
        if (gods.isEmpty()) {
            return null;
        }
        SpellEnchant god = gods.get(random.nextInt(gods.size()));
        int price = Math.min(64, MagusSettings.godPrice(god));
        return MagusSettings.godStock <= 0 ? null : new MerchantOffer(new ItemCost(ModItems.DIVINE_SHARD.get(), price), book(Tier.GOD, BookData.roll(god, 1, random)), MagusSettings.godStock, GOD_XP, BOOK_HAGGLE);
    }

    /** The two costs of a trade. */
    record Price(ItemCost first, Optional<ItemCost> second) {
    }

    /** Whether this trade is paid in the currency, not in Divine Shards. */
    static boolean takesCurrency(MerchantOffer offer) {
        return !offer.getItemCostA().item().is(ModItems.DIVINE_SHARD.getKey());
    }

    /** A price in the currency that is switched on, and what else is asked for. Without anything else, more than one stack goes into both slots. */
    static Price price(int price, @Nullable ItemCost other) {
        if (Purse.inUse()) {
            return new Price(Purse.cost(price, other != null), Optional.ofNullable(other));
        }
        Item item = MagusSettings.CURRENCY.get();
        int stack = Math.min(64, item.getDefaultMaxStackSize());
        int first = Math.min(price, stack);
        int second = Math.min(price - first, stack);
        return new Price(new ItemCost(item, first), other != null || second <= 0 ? Optional.ofNullable(other) : Optional.of(new ItemCost(item, second)));
    }

    /** A price or stock of 0 leaves the trade out. */
    private static MerchantOffer sell(ItemStack goods, int price, int stock, int xp, float haggle) {
        if (goods.isEmpty() || price <= 0 || stock <= 0) {
            return null;
        }
        Price cost = price(price, null);
        return new MerchantOffer(cost.first, cost.second, goods, stock, xp, haggle);
    }

    private MagusTrades() {
    }
}
