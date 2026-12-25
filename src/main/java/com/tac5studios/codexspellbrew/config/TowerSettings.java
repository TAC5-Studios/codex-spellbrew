package com.tac5studios.codexspellbrew.config;

import java.nio.file.Path;

/** tower.toml: Magus towers and warp pads. */
public final class TowerSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew towers and warp pads. Reload with /spellbrew reload.

            [tower]
            # Magus towers in the world.
            enabled = true
            # Towers stand on their own, anywhere in the biomes that suit them, away from villages.
            # Each kind has its biomes in the tags codex_spellbrew:magus_tower/plains, desert, savanna, taiga and snowy.
            random_placement = true
            # Chunks between two such towers on average, and at least.
            spacing = 40
            separation = 16
            # Towers stand close to villages, in the village's own style. For servers with villages of their own design.
            near_villages = false
            # Also raise them in land that was generated before this mod was added, as players come near.
            # Never on claimed land (Elements: Claims, FTB Chunks, Open Parties and Claims) or where anything has been built.
            existing_land = true
            # With near_villages: one tower for this many villages, rolled anew for each village between the two numbers.
            villages_per_tower = [1, 3]
            # With near_villages: how far from the middle of the village, in blocks. At most 88.
            distance = [70, 88]
            # Most Runeleaf growing wild around a tower.
            runeleaf = 9

            [warp_pads]
            # How far a warp pad reaches, in blocks.
            range = 32
            """;
    private static final int FARTHEST = 88;

    public static boolean towers = true;
    public static boolean oldLand = true;
    public static boolean randomPlacement = true;
    public static int spacing = 40;
    public static int separation = 16;
    public static boolean nearVillages = false;
    public static int[] villagesPerTower = {1, 3};
    public static int[] distance = {70, FARTHEST};
    public static int runeleaf = 9;
    public static int padRange = 32;

    public static boolean load() {
        Path file = Features.dir().resolve("tower.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            return false;
        }
        t.addMissing(file, DEFAULTS);
        t.addMissingKeys(file, DEFAULTS);
        towers = t.getBool("tower.enabled", true);
        oldLand = t.getBool("tower.existing_land", true);
        randomPlacement = t.getBool("tower.random_placement", true);
        spacing = t.getInt("tower.spacing", 40, 8, 1000);
        separation = Math.min(spacing - 1, t.getInt("tower.separation", 16, 0, 999));
        nearVillages = t.getBool("tower.near_villages", false);
        villagesPerTower = t.getRange("tower.villages_per_tower", 1, 3, 1, 1000);
        distance = t.getRange("tower.distance", 70, FARTHEST, 40, FARTHEST);
        runeleaf = t.getInt("tower.runeleaf", 9, 0, 64);
        padRange = t.getInt("warp_pads.range", 32, 4, 128);
        return true;
    }

    private TowerSettings() {
    }
}
