package com.tac5studios.codexspellbrew.config;

import java.nio.file.Path;

/** potions.toml: the Arcane Cauldron and every number behind its potions. Reloads with /spellbrew reload. */
public final class PotionSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew potion settings. Reload with /spellbrew reload.

            [arcane_cauldron]
            # How long a brew takes, in ticks (20 = 1 second). 0 finishes at once.
            brew_ticks = 60
            # How loud the cauldron is, in percent.
            volume = 100

            # Percentages below are whole numbers, ranges are in blocks.

            [stoneskin]
            seconds = 180
            less_damage = 20

            [magnetism]
            seconds = 300
            range = 8

            [calm]
            seconds = 180

            [surefoot]
            seconds = 180

            [windward]
            seconds = 180

            [kinship]
            seconds = 300
            pets = 5
            range = 16
            # Half a heart every this many seconds.
            heal_every = 2
            more_damage = 100

            [plunder]
            seconds = 300
            # 2 = double loot and experience.
            multiplier = 2

            [hunters_sense]
            seconds = 180
            range = 30

            [prospector]
            seconds = 180
            range = 10

            [purity]
            seconds = 240

            [shardcaller]
            seconds = 300
            multiplier = 2

            [timeless]
            seconds = 300

            [undying]
            seconds = 30

            [renewal]
            # Per player, before another one can be drunk.
            cooldown_minutes = 30

            [iron_gut]
            seconds = 300
            more_food = 25

            [titan]
            seconds = 60
            more_size = 100
            more_reach = 100
            more_attack = 100
            more_health = 100

            [dragonheart]
            seconds = 120

            [wyrmblood]
            seconds = 30

            [wyrmheart]
            hearts = 3
            max_drinks = 3

            [dominion]
            seconds = 60
            range = 20
            """;

    /** Every potion number. */
    public enum Stat {
        STONESKIN_SECONDS("stoneskin.seconds", 180, 1, 86400),
        STONESKIN_LESS_DAMAGE("stoneskin.less_damage", 20, 0, 100),
        MAGNETISM_SECONDS("magnetism.seconds", 300, 1, 86400),
        MAGNETISM_RANGE("magnetism.range", 8, 1, 32),
        CALM_SECONDS("calm.seconds", 180, 1, 86400),
        SUREFOOT_SECONDS("surefoot.seconds", 180, 1, 86400),
        WINDWARD_SECONDS("windward.seconds", 180, 1, 86400),
        KINSHIP_SECONDS("kinship.seconds", 300, 1, 86400),
        KINSHIP_PETS("kinship.pets", 5, 1, 100),
        KINSHIP_RANGE("kinship.range", 16, 1, 64),
        KINSHIP_HEAL_EVERY("kinship.heal_every", 2, 1, 60),
        KINSHIP_MORE_DAMAGE("kinship.more_damage", 100, 0, 1000),
        PLUNDER_SECONDS("plunder.seconds", 300, 1, 86400),
        PLUNDER_MULTIPLIER("plunder.multiplier", 2, 1, 10),
        HUNTERS_SENSE_SECONDS("hunters_sense.seconds", 180, 1, 86400),
        HUNTERS_SENSE_RANGE("hunters_sense.range", 30, 1, 128),
        PROSPECTOR_SECONDS("prospector.seconds", 180, 1, 86400),
        PROSPECTOR_RANGE("prospector.range", 10, 1, 24),
        PURITY_SECONDS("purity.seconds", 240, 1, 86400),
        SHARDCALLER_SECONDS("shardcaller.seconds", 300, 1, 86400),
        SHARDCALLER_MULTIPLIER("shardcaller.multiplier", 2, 1, 10),
        TIMELESS_SECONDS("timeless.seconds", 300, 1, 86400),
        UNDYING_SECONDS("undying.seconds", 30, 1, 86400),
        RENEWAL_COOLDOWN("renewal.cooldown_minutes", 30, 0, 10080),
        IRON_GUT_SECONDS("iron_gut.seconds", 300, 1, 86400),
        IRON_GUT_MORE_FOOD("iron_gut.more_food", 25, 0, 400),
        TITAN_SECONDS("titan.seconds", 60, 1, 86400),
        TITAN_MORE_SIZE("titan.more_size", 100, 0, 700),
        TITAN_MORE_REACH("titan.more_reach", 100, 0, 700),
        TITAN_MORE_ATTACK("titan.more_attack", 100, 0, 1000),
        TITAN_MORE_HEALTH("titan.more_health", 100, 0, 1000),
        DRAGONHEART_SECONDS("dragonheart.seconds", 120, 1, 86400),
        WYRMBLOOD_SECONDS("wyrmblood.seconds", 30, 1, 86400),
        WYRMHEART_HEARTS("wyrmheart.hearts", 3, 1, 100),
        WYRMHEART_MAX("wyrmheart.max_drinks", 3, 1, 100),
        DOMINION_SECONDS("dominion.seconds", 60, 1, 86400),
        DOMINION_RANGE("dominion.range", 20, 1, 64);

        private final String path;
        private final int fallback;
        private final int min;
        private final int max;
        private int value;
        private int shown;

        Stat(String path, int fallback, int min, int max) {
            this.path = path;
            this.fallback = fallback;
            this.min = min;
            this.max = max;
            value = fallback;
            shown = fallback;
        }

        /** The server's number. */
        public int get() {
            return value;
        }

        /** What tooltips and client effects use: the number the server sent. */
        public int shown() {
            return shown;
        }
    }

    public static int brewTicks = 60;
    public static int volume = 100;

    /** False when the file can't be read; the old values stay. */
    public static boolean load() {
        Path file = Features.dir().resolve("potions.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            return false;
        }
        t.addMissing(file, DEFAULTS);
        brewTicks = t.getInt("arcane_cauldron.brew_ticks", 60, 0, 1200);
        volume = t.getInt("arcane_cauldron.volume", 100, 0, 400);
        for (Stat stat : Stat.values()) {
            stat.value = t.getInt(stat.path, stat.fallback, stat.min, stat.max);
            stat.shown = stat.value;
        }
        return true;
    }

    public static int[] values() {
        Stat[] stats = Stat.values();
        int[] out = new int[stats.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = stats[i].value;
        }
        return out;
    }

    /** Client side, when the server sends its numbers. */
    public static void show(int[] values) {
        Stat[] stats = Stat.values();
        for (int i = 0; i < Math.min(values.length, stats.length); i++) {
            stats[i].shown = values[i];
        }
    }

    private PotionSettings() {
    }
}
