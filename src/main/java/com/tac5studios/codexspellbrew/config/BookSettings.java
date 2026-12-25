package com.tac5studios.codexspellbrew.config;

import com.tac5studios.codexspellbrew.Tier;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** books.toml: the chances a new enchant book rolls. Reloads with /spellbrew reload. */
public final class BookSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew enchant book settings. Reload with /spellbrew reload.

            [chances]
            # The chances a new book rolls, [min, max] in percent, in steps of 5.
            application = [5, 100]
            ascension = [5, 100]

            [attempts]
            # How many tries a new book gets. It is destroyed when the last one fails.
            count = 3

            [limits]
            # How many Spellbrew enchants of each tier one item can hold. 0 means no limit.
            common = 0
            rare = 0
            epic = 4
            legendary = 3
            s_class = 2
            divine = 1

            [divine_tomes]
            # Chance of a Divine Tome in one of these chests, in percent.
            chest_chance = 1
            chests = [
                "minecraft:chests/ancient_city", "minecraft:chests/nether_bridge", "minecraft:chests/end_city_treasure",
                "minecraft:chests/stronghold_corridor", "minecraft:chests/stronghold_crossing", "minecraft:chests/stronghold_library"
            ]

            [arcane_anvil]
            # How long the ritual takes before the result falls, in ticks (20 = 1 second). 0 applies at once.
            ritual_ticks = 50
            # How loud the anvil is, in percent.
            volume = 100

            [arcane_table]
            # How long a shard takes to dissolve into the book, in ticks. 0 works at once.
            channel_ticks = 36
            # How loud the table is, in percent.
            volume = 100
            """;

    public static int[] application = {5, 100};
    public static int[] ascension = {5, 100};
    public static int attempts = 3;
    public static int ritualTicks = 50;
    public static int volume = 100;
    public static int tableTicks = 36;
    public static int tableVolume = 100;
    /** By tier order, 0 = no limit. */
    public static final int[] limits = {0, 0, 4, 3, 2, 1};
    private static final int[] DEFAULT_LIMITS = limits.clone();

    private BookSettings() {
    }

    /** Returns false when books.toml can't be read; the settings already in use are kept. */
    private static final List<String> GOD_CHESTS = List.of("minecraft:chests/ancient_city", "minecraft:chests/nether_bridge", "minecraft:chests/end_city_treasure",
            "minecraft:chests/stronghold_corridor", "minecraft:chests/stronghold_crossing", "minecraft:chests/stronghold_library");
    public static int godChestChance = 1;
    public static Set<String> godChests = Set.copyOf(GOD_CHESTS);

    public static boolean load() {
        Path file = Features.dir().resolve("books.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            return false;
        }
        t.addMissing(file, DEFAULTS);
        godChestChance = t.getInt("divine_tomes.chest_chance", 1, 0, 100);
        godChests = Set.copyOf(t.getStrings("divine_tomes.chests", GOD_CHESTS));
        application = t.getRange("chances.application", 5, 100, 5, 100);
        ascension = t.getRange("chances.ascension", 5, 100, 5, 100);
        attempts = t.getInt("attempts.count", 3, 1, 100);
        ritualTicks = t.getInt("arcane_anvil.ritual_ticks", 50, 0, 1200);
        volume = t.getInt("arcane_anvil.volume", 100, 0, 400);
        tableTicks = t.getInt("arcane_table.channel_ticks", 36, 0, 1200);
        tableVolume = t.getInt("arcane_table.volume", 100, 0, 400);
        for (Tier tier : Tier.values()) {
            limits[tier.ordinal()] = t.getInt("limits." + tier.word(), DEFAULT_LIMITS[tier.ordinal()], 0, 100);
        }
        return true;
    }
}
