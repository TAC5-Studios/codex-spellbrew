package com.tac5studios.codexspellbrew.config;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** enchants.toml: every number behind the enchants. Lists hold one value per level. Reloads with /spellbrew reload. */
public final class EnchantSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew enchant numbers. Reload with /spellbrew reload.
            # Lists hold one value per level, starting at level 1.

            [nightshade]
            enabled = true
            # How long the poison lasts, in seconds. Poisoned targets can't heal.
            seconds = [2, 3, 4, 5, 6]
            # 1 = Poison I, 2 = Poison II.
            strength = [1, 1, 1, 2, 2]

            [bloodwake]
            enabled = true
            # Percent of the damage dealt that comes back as health.
            heal = [5, 10, 15]
            # Healing past full health turns into absorption: at most this many hearts, gone after this many seconds.
            absorption_hearts = 4
            fade_seconds = 5

            [second_skin]
            enabled = true
            # Blocks one hit every this many seconds. Only the best piece counts.
            seconds = [30, 25, 20]

            [rimefang]
            enabled = true
            # Percent chance per hit, and how long the target stays frozen.
            chance = [10, 15, 20]
            seconds = [2, 3, 4]
            # Percent slower while frozen. 100 for move_slow holds the target in place.
            move_slow = 100
            attack_slow = 30

            [tempest_edge]
            enabled = true
            # Percent chance per hit to call lightning, the hearts it deals, and the seconds until it can strike again.
            chance = [8, 12, 16]
            hearts = 5
            cooldown = 10

            [featherstep]
            enabled = true
            # No fall damage up to this many blocks. Higher falls deal this many percent less.
            blocks = 30
            reduction = 50
            """;

    public static boolean nightshade = true;
    public static double[] nightshadeSeconds = {2, 3, 4, 5, 6};
    public static double[] nightshadeStrength = {1, 1, 1, 2, 2};

    public static boolean bloodwake = true;
    public static double[] bloodwakeHeal = {5, 10, 15};
    public static double bloodwakeAbsorption = 4;
    public static double bloodwakeFade = 5;

    public static boolean secondSkin = true;
    public static double[] secondSkinSeconds = {30, 25, 20};

    public static boolean rimefang = true;
    public static double[] rimefangChance = {10, 15, 20};
    public static double[] rimefangSeconds = {2, 3, 4};
    public static double rimefangMoveSlow = 100;
    public static double rimefangAttackSlow = 30;

    public static boolean tempestEdge = true;
    public static double[] tempestEdgeChance = {8, 12, 16};
    public static double tempestEdgeHearts = 5;
    public static double tempestEdgeCooldown = 10;

    public static boolean featherstep = true;
    public static double featherstepBlocks = 30;
    public static double featherstepReduction = 50;

    /** Every number in the file, for the Grimoire. */
    private static Map<String, double[]> all = TomlFile.of(DEFAULTS + SpellNumbers.DEFAULTS).numbers();

    private EnchantSettings() {
    }

    public static double[] shown(String path) {
        return all.getOrDefault(path, new double[]{0});
    }

    /** Whether an enchant is switched on in enchants.toml. */
    public static boolean on(String enchant) {
        double[] enabled = all.get(enchant + ".enabled");
        return enabled == null || enabled[0] != 0;
    }

    /** The value for a level; levels past the end of the list use the last one. */
    public static double at(double[] values, int level) {
        return values[Math.max(0, Math.min(values.length, level) - 1)];
    }

    /** Returns false when enchants.toml can't be read; the settings already in use are kept. */
    public static boolean load() {
        Path file = Features.dir().resolve("enchants.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS + SpellNumbers.DEFAULTS);
        if (t == null) {
            return false;
        }
        t.addMissing(file, DEFAULTS + SpellNumbers.DEFAULTS);
        SpellNumbers.load(t);
        Map<String, double[]> read = TomlFile.of(DEFAULTS + SpellNumbers.DEFAULTS).numbers();
        read = new HashMap<>(read);
        read.putAll(t.numbers());
        all = read;
        nightshade = t.getBool("nightshade.enabled", true);
        nightshadeSeconds = t.getNumbers("nightshade.seconds", new double[]{2, 3, 4, 5, 6}, 0, 3600);
        nightshadeStrength = t.getNumbers("nightshade.strength", new double[]{1, 1, 1, 2, 2}, 1, 10);

        bloodwake = t.getBool("bloodwake.enabled", true);
        bloodwakeHeal = t.getNumbers("bloodwake.heal", new double[]{5, 10, 15}, 0, 1000);
        bloodwakeAbsorption = t.getNumber("bloodwake.absorption_hearts", 4, 0, 500);
        bloodwakeFade = t.getNumber("bloodwake.fade_seconds", 5, 0.05, 3600);

        secondSkin = t.getBool("second_skin.enabled", true);
        secondSkinSeconds = t.getNumbers("second_skin.seconds", new double[]{30, 25, 20}, 0, 86400);

        rimefang = t.getBool("rimefang.enabled", true);
        rimefangChance = t.getNumbers("rimefang.chance", new double[]{10, 15, 20}, 0, 100);
        rimefangSeconds = t.getNumbers("rimefang.seconds", new double[]{2, 3, 4}, 0, 3600);
        rimefangMoveSlow = t.getNumber("rimefang.move_slow", 100, 0, 100);
        rimefangAttackSlow = t.getNumber("rimefang.attack_slow", 30, 0, 95);

        tempestEdge = t.getBool("tempest_edge.enabled", true);
        tempestEdgeChance = t.getNumbers("tempest_edge.chance", new double[]{8, 12, 16}, 0, 100);
        tempestEdgeHearts = t.getNumber("tempest_edge.hearts", 5, 0, 1000);
        tempestEdgeCooldown = t.getNumber("tempest_edge.cooldown", 10, 0, 86400);

        featherstep = t.getBool("featherstep.enabled", true);
        featherstepBlocks = t.getNumber("featherstep.blocks", 30, 0, 10000);
        featherstepReduction = t.getNumber("featherstep.reduction", 50, 0, 100);
        return true;
    }
}
