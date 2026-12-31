package com.tac5studios.codexspellbrew.config;

import com.tac5studios.codexspellbrew.Tier;
import net.minecraft.resources.ResourceLocation;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** shards.toml: drop chances, tier weights, success chances and Essence of Magic amounts. Reloads with /spellbrew reload. */
public final class ShardSettings {
    private static final List<String> DEFAULT_MINIBOSSES = List.of(
            "minecraft:warden", "minecraft:elder_guardian", "minecraft:ravager", "minecraft:evoker", "minecraft:piglin_brute");

    private static final String DEFAULTS = """
            # Codex: Spellbrew shard settings. Reload with /spellbrew reload.

            [mobs]
            # Each kill first rolls whether it gets a shard roll at all. The chance is picked
            # fresh inside this range (whole percent) on every kill.
            roll_chance = [10, 30]
            # When a kill gets its roll, this is the chance a shard drops.
            drop_chance = 40
            # Only kills made by a player count.
            player_kills_only = true
            # Kills made by fake players (machines that act as a player) count too.
            fake_player_kills = true
            # Mobs that use the miniboss weights. Bosses are found through the c:bosses entity tag.
            minibosses = ["minecraft:warden", "minecraft:elder_guardian", "minecraft:ravager", "minecraft:evoker", "minecraft:piglin_brute"]

            [chests]
            # Chance a loot chest holds a shard. Chests use the normal tier weights.
            drop_chance = 40

            [divine]
            # Share of shard drops (whole percent) that become a Divine Shard instead.
            share = 1

            # Tier weights: the share of drops for each tier. A dropped shard is a random
            # Essence or Ascension Shard of that tier; Common is always an Essence Shard.
            [weights.normal]
            common = 60
            rare = 25
            epic = 10
            legendary = 4
            s_class = 1

            [weights.miniboss]
            common = 25
            rare = 30
            epic = 25
            legendary = 13
            s_class = 7

            [weights.boss]
            common = 10
            rare = 25
            epic = 30
            legendary = 20
            s_class = 15

            # Success chance a shard adds to a book, [min, max]. Each shard rolls its own value in
            # steps of 5 when it drops. Essence Shards raise the application chance, Ascension
            # Shards the ascension chance.
            [success]
            essence = [5, 100]
            ascension = [5, 100]

            # Essence of Magic made from one Essence Shard, [min, max] by shard tier.
            [essence_of_magic]
            common = [1, 2]
            rare = [2, 3]
            epic = [3, 4]
            legendary = [4, 5]
            s_class = [5, 6]
            """;

    public enum Group { NORMAL, MINIBOSS, BOSS }

    public static final Map<Group, Map<Tier, Integer>> WEIGHTS = new EnumMap<>(Group.class);
    public static final Map<Tier, int[]> ESSENCE_OF_MAGIC = new EnumMap<>(Tier.class);
    public static final Set<ResourceLocation> MINIBOSSES = new HashSet<>();
    public static int[] rollChance = {10, 30};
    public static int mobDropChance = 40;
    public static int chestDropChance = 40;
    public static int divineShare = 1;
    public static int[] essenceSuccess = {5, 100};
    public static int[] ascensionSuccess = {5, 100};
    public static boolean playerKillsOnly = true;
    public static boolean fakePlayerKills = true;
    private static boolean loaded;

    private static final Tier[] SHARD_TIERS = {Tier.COMMON, Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS};
    private static final int[][] DEFAULT_WEIGHTS = {
            {60, 25, 10, 4, 1},
            {25, 30, 25, 13, 7},
            {10, 25, 30, 20, 15}};

    private ShardSettings() {
    }

    /** Returns false when shards.toml can't be read; the settings already in use are kept. */
    public static boolean load() {
        Path file = Features.dir().resolve("shards.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        boolean readable = t != null;
        if (!readable) {
            if (loaded) {
                return false;
            }
            t = TomlFile.of(DEFAULTS);
        } else {
            t.addMissing(file, DEFAULTS);
            t.addMissingKeys(file, DEFAULTS);
        }
        loaded = true;
        rollChance = t.getRange("mobs.roll_chance", 10, 30, 0, 100);
        mobDropChance = t.getInt("mobs.drop_chance", 40, 0, 100);
        playerKillsOnly = t.getBool("mobs.player_kills_only", true);
        fakePlayerKills = t.getBool("mobs.fake_player_kills", true);
        MINIBOSSES.clear();
        for (String id : t.getStrings("mobs.minibosses", DEFAULT_MINIBOSSES)) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null) {
                MINIBOSSES.add(rl);
            }
        }
        chestDropChance = t.getInt("chests.drop_chance", 40, 0, 100);
        divineShare = t.getInt("divine.share", 1, 0, 100);
        essenceSuccess = t.getRange("success.essence", 5, 100, 5, 100);
        ascensionSuccess = t.getRange("success.ascension", 5, 100, 5, 100);
        Group[] groups = Group.values();
        for (int g = 0; g < groups.length; g++) {
            Map<Tier, Integer> w = new EnumMap<>(Tier.class);
            String base = "weights." + groups[g].name().toLowerCase(Locale.ROOT) + ".";
            for (int i = 0; i < SHARD_TIERS.length; i++) {
                w.put(SHARD_TIERS[i], t.getInt(base + SHARD_TIERS[i].id(), DEFAULT_WEIGHTS[g][i], 0, 10000));
            }
            WEIGHTS.put(groups[g], w);
        }
        ESSENCE_OF_MAGIC.put(Tier.COMMON, t.getRange("essence_of_magic.common", 1, 2, 1, 64));
        ESSENCE_OF_MAGIC.put(Tier.RARE, t.getRange("essence_of_magic.rare", 2, 3, 1, 64));
        ESSENCE_OF_MAGIC.put(Tier.EPIC, t.getRange("essence_of_magic.epic", 3, 4, 1, 64));
        ESSENCE_OF_MAGIC.put(Tier.LEGENDARY, t.getRange("essence_of_magic.legendary", 4, 5, 1, 64));
        ESSENCE_OF_MAGIC.put(Tier.S_CLASS, t.getRange("essence_of_magic.s_class", 5, 6, 1, 64));
        return readable;
    }
}
