package com.tac5studios.codexspellbrew.config;

import com.tac5studios.codexspellbrew.Tier;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/** papers.toml: Potion Recipes and the Grimoire's Missing Pages. Reloads with /spellbrew reload. */
public final class PaperSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew papers found in the world. Reload with /spellbrew reload.
            # Chances are in percent and may have decimals. 0 switches that source off.
            # player_kills_only and fake_player_kills in shards.toml count here too.

            [potion_recipes]
            # Chance that a killed mob drops one.
            mob_chance = 1.0
            # Chance that a loot chest holds one.
            chest_chance = 10.0
            # Only recipes the player doesn't know and isn't carrying. Nothing drops once they know them all.
            only_new = true

            # How often each tier comes up.
            [potion_recipes.weights]
            epic = 60
            legendary = 28
            s_class = 10
            divine = 2

            [missing_pages]
            # The seven pages about Aurelios.
            mob_chance = 0.5
            chest_chance = 6.0
            # Only pages the player hasn't returned and isn't carrying. Nothing drops once their Grimoire is whole.
            only_new = true
            """;

    public static double recipeMobs = 1;
    public static double recipeChests = 10;
    public static boolean newRecipes = true;
    public static double pageMobs = 0.5;
    public static double pageChests = 6;
    public static boolean newPages = true;
    public static final Map<Tier, Integer> WEIGHTS = new EnumMap<>(Map.of(Tier.EPIC, 60, Tier.LEGENDARY, 28, Tier.S_CLASS, 10, Tier.GOD, 2));

    public static boolean load() {
        Path file = Features.dir().resolve("papers.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            return false;
        }
        t.addMissing(file, DEFAULTS);
        t.addMissingKeys(file, DEFAULTS);
        recipeMobs = t.getNumber("potion_recipes.mob_chance", 1, 0, 100);
        recipeChests = t.getNumber("potion_recipes.chest_chance", 10, 0, 100);
        newRecipes = t.getBool("potion_recipes.only_new", true);
        WEIGHTS.put(Tier.EPIC, t.getInt("potion_recipes.weights.epic", 60, 0, 10000));
        WEIGHTS.put(Tier.LEGENDARY, t.getInt("potion_recipes.weights.legendary", 28, 0, 10000));
        WEIGHTS.put(Tier.S_CLASS, t.getInt("potion_recipes.weights.s_class", 10, 0, 10000));
        WEIGHTS.put(Tier.GOD, t.getInt("potion_recipes.weights.divine", 2, 0, 10000));
        pageMobs = t.getNumber("missing_pages.mob_chance", 0.5, 0, 100);
        pageChests = t.getNumber("missing_pages.chest_chance", 6, 0, 100);
        newPages = t.getBool("missing_pages.only_new", true);
        return true;
    }

    private PaperSettings() {
    }
}
