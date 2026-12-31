package com.tac5studios.codexspellbrew.config;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** magus.toml: what the Magus asks for his goods. */
public final class MagusSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew Magus settings. Reload with /spellbrew reload.
            # A Magus keeps the prices he had when he learned a trade; new trades use these.

            [currency]
            # The item he takes for everything but Divine Tomes.
            item = "minecraft:emerald"
            # With server_currency switched on in features.toml, every 1 in the prices below costs this much of the server's currency.
            worth = 10

            [restock]
            # A Magus restocks more often the better somebody has treated him: trade with him, or cure him as a zombie.
            by_reputation = true
            # How often a day at most. Other villagers restock twice.
            most_per_day = 6
            # The reputation it takes for that. Trading alone gets up to 25, a cure to 125.
            full_reputation = 100

            [grimoire]
            # Sold by an Apprentice: this much of the currency (one stack at most) and this many Essence of Magic.
            price = 64
            essence_of_magic = 1
            stock = 1
            # The Arcane Table, Anvil and Cauldron can only be crafted by a player who has opened a Grimoire.
            lock_crafting = true
            # Off: a Grimoire on a lectern only opens for players who have already read one of their own.
            lectern_teaches = false

            [books]
            # Price of a random enchant book with a 50% apply chance, by tier. Better chances cost more, worse ones less.
            # Up to two stacks; 0 leaves the trade out.
            common = 8
            rare = 20
            epic = 36
            legendary = 60
            s_class = 96
            # How many he sells before he has to restock.
            stock = 3

            [essence_shards]
            # The same, by how much the shard adds.
            common = 4
            rare = 8
            epic = 14
            legendary = 24
            s_class = 40
            stock = 8

            [divine_tomes]
            # A Master sells one random Divine Tome, for this many Divine Shards. 0 means he never has that one.
            ouroboros = 6
            bahamut = 8
            leviathan = 6
            tiamat = 8
            fafnir = 5
            quetzalcoatl = 6
            nidhoggr = 6
            jormungandr = 5
            apophis = 6
            vritra = 7
            stock = 1
            """;
    private static final List<Tier> TIERS = List.of(Tier.COMMON, Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS);
    private static final int[] BOOK_PRICES = {8, 20, 36, 60, 96};
    private static final int[] SHARD_PRICES = {4, 8, 14, 24, 40};
    private static final int MOST = 128;
    private static final int GOD_PRICE = 6;

    public static final Map<Tier, Integer> BOOKS = new EnumMap<>(Tier.class);
    public static final Map<Tier, Integer> SHARDS = new EnumMap<>(Tier.class);
    /** Looked up when it is needed: settings load before items exist. */
    public static final Supplier<Item> CURRENCY = MagusSettings::item;
    public static int grimoirePrice = 64;
    public static int grimoireEssence = 1;
    public static int grimoireStock = 1;
    public static boolean lockCrafting = true;
    public static boolean lecternTeaches;
    public static int worth = 10;
    public static boolean byReputation = true;
    public static int mostRestocks = 6;
    public static int fullReputation = 100;
    public static int bookStock = 3;
    public static int shardStock = 8;
    public static int godStock = 1;
    private static final Map<String, Integer> GODS = new HashMap<>();
    private static String currency = "minecraft:emerald";

    private static Item item() {
        ResourceLocation id = ResourceLocation.tryParse(currency);
        Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(id);
        if (item == Items.AIR) {
            CodexSpellbrew.LOGGER.error("magus.toml: there is no item called {}, the Magus takes emeralds instead", currency);
            return Items.EMERALD;
        }
        return item;
    }

    public static int godPrice(SpellEnchant god) {
        return GODS.getOrDefault(god.id().getPath(), GOD_PRICE);
    }

    /** Returns false when magus.toml can't be read; the settings already in use are kept. */
    public static boolean load() {
        Path file = Features.dir().resolve("magus.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            return false;
        }
        t.addMissing(file, DEFAULTS);
        currency = t.getString("currency.item", "minecraft:emerald");
        worth = t.getInt("currency.worth", 10, 1, 1_000_000);
        byReputation = t.getBool("restock.by_reputation", true);
        mostRestocks = t.getInt("restock.most_per_day", 6, 2, 100);
        fullReputation = t.getInt("restock.full_reputation", 100, 1, 10_000);
        for (int i = 0; i < TIERS.size(); i++) {
            Tier tier = TIERS.get(i);
            BOOKS.put(tier, t.getInt("books." + tier.id(), BOOK_PRICES[i], 0, MOST));
            SHARDS.put(tier, t.getInt("essence_shards." + tier.id(), SHARD_PRICES[i], 0, MOST));
        }
        grimoirePrice = t.getInt("grimoire.price", 64, 0, 64);
        grimoireEssence = t.getInt("grimoire.essence_of_magic", 1, 0, 64);
        grimoireStock = t.getInt("grimoire.stock", 1, 0, 999);
        lockCrafting = t.getBool("grimoire.lock_crafting", true);
        lecternTeaches = t.getBool("grimoire.lectern_teaches", false);
        bookStock = t.getInt("books.stock", 3, 0, 999);
        shardStock = t.getInt("essence_shards.stock", 8, 0, 999);
        godStock = t.getInt("divine_tomes.stock", 1, 0, 999);
        TomlFile usual = TomlFile.of(DEFAULTS);
        for (SpellEnchant god : SpellEnchant.all()) {
            if (!god.hasTier(Tier.GOD)) {
                continue;
            }
            String path = "divine_tomes." + god.id().getPath();
            GODS.put(god.id().getPath(), t.getInt(path, usual.getInt(path, GOD_PRICE, 0, MOST), 0, MOST));
        }
        return true;
    }

    private MagusSettings() {
    }
}
