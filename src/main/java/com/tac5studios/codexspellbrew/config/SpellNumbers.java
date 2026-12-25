package com.tac5studios.codexspellbrew.config;

import java.util.HashMap;
import java.util.Map;

/** The numbers of every enchant after the starter set, read from enchants.toml by path ("runebrand.hearts"). */
public final class SpellNumbers {
    static final String DEFAULTS = """

            # Weapons

            [runebrand]
            enabled = true
            # This many brands inside this many seconds go off together, for this many hearts.
            brands = 3
            seconds = 4
            hearts = [2, 2.5, 3]
            # How hard the blast throws the target, as a level of the vanilla Knockback enchant. 0 turns it off.
            knockback = 3

            [brewblade]
            enabled = true
            # A potion every this many kills. Divine potions are left out unless this is true.
            kills = [20, 15, 10]
            divine_potions = false

            [spellthief]
            enabled = true
            # How long a borrowed enchant stays, in seconds.
            seconds = [60, 90, 120]

            [grudgebearer]
            enabled = true
            # Percent more damage to the last mob that hurt you.
            damage = [10, 15, 20]

            [hexmark]
            enabled = true
            # Percent more damage the marked target takes from everyone.
            damage = [5, 10, 15]
            seconds = 5
            cooldown = 10

            [anchor_rune]
            enabled = true
            seconds = 10
            blocks = 6
            hearts = [1, 2, 3]

            [guardians_oath]
            enabled = true
            # Percent more damage to mobs attacking your pets or villagers. 100 = double.
            damage = [100, 100, 100]

            [essence_surge]
            enabled = true
            # The sword's other Spellbrew enchants act one level higher for this many seconds, never past Legendary.
            seconds = [5, 8, 10]
            cooldown = 60

            [shardseeker]
            enabled = true
            chance = [10, 15, 20]

            [wardbreaker]
            enabled = true
            # Percent of the target's armor a hit ignores.
            armor = [5, 10, 15]

            [counterglyph]
            enabled = true
            # Blocks needed, and the extra hearts of the attack after them.
            blocks = 10
            hearts = [3, 4, 5]

            [quakeheart]
            enabled = true
            blocks = 4
            seconds = [1, 1.5, 2]
            cooldown = 60

            # Bows and crossbows

            [glyphshot]
            enabled = true
            blocks = 3
            seconds = [3, 4, 5]
            cooldown = 15

            [echo_volley]
            enabled = true
            arrows = [3, 5, 8]
            blocks = 16
            cooldown = 20

            [runefuse]
            enabled = true
            # Seconds until the bolt bursts, its hearts, and the percent more against armor.
            fuse = 2
            hearts = [3, 4]
            armored = 25

            [wayshot]
            enabled = true
            seconds = 3
            cooldown = 10

            [essence_draw]
            enabled = true
            # Seconds to hold a full draw, and the percent more damage.
            hold = 3
            damage = 25
            cooldown = 10

            # Armor

            [alchemists_eye]
            enabled = true
            chance = [10, 15, 20]

            [transmute]
            enabled = true
            chance = [20, 35, 50]

            [rune_mirror]
            enabled = true
            chance = [5, 10, 15]

            [concord]
            enabled = true
            # Percent of your healing that players within this many blocks get too.
            heal = [10, 20, 30]
            blocks = 8

            [spellguard]
            enabled = true
            chance = [10, 20, 30]

            [aftertaste]
            enabled = true
            # Percent of the potion's time it comes back for.
            duration = [25, 35, 50]

            [rune_step]
            enabled = true
            blocks = [5, 8, 10]
            cooldown = 20

            [wraithstep]
            enabled = true
            # Starts below this many hearts.
            hearts = 4
            seconds = [2, 3, 4]
            cooldown = 60

            [lanternstep]
            enabled = true
            minutes = [1, 2, 3]

            [depthforged]
            enabled = true
            # One point of armor toughness for every this many blocks below Y 0, up to a cap. Only the best piece counts.
            blocks = 16
            cap = [2, 3, 4]

            # Tools

            [essence_tap]
            enabled = true
            chance = [2, 4, 6]

            [verdant_rune]
            enabled = true
            # The herbs of Divine potions are left out unless this is true.
            chance = [3, 6, 9]
            divine_herbs = false

            [archivist]
            enabled = true
            chance = [5, 10, 15]
            # Weights of what drops.
            vanilla = 30
            common = 20
            rare = 20
            epic = 15
            legendary = 10
            s_class = 5
            # Success chance of Epic books and better from a bookshelf.
            success = 5

            [deepcall]
            enabled = true
            chance = [5, 10, 15]
            # Weights of what comes up.
            essence_shard = 50
            nautilus_shell = 30
            herb = 20

            [runemend]
            enabled = true
            # Seconds per point of durability.
            seconds = [30, 20, 10]

            [attunement]
            enabled = true
            # Percentage points added to the chance of the item's other Spellbrew enchants.
            chance = [5, 10, 15]

            # Divine enchants

            [divine]
            # Every Divine enchant, in minutes.
            cooldown = 15
            # Leviathan and Vritra only answer when you sneak while throwing or shooting.
            sneak_to_call = true
            # While one is at work, no other can be called. Ouroboros works by itself and doesn't count.
            one_at_a_time = true

            [ouroboros]
            enabled = true
            # Times the usual durability, set when the book is applied.
            durability = 2
            # Percent more damage and mining speed for each rebirth, and how many of them count.
            rebirth = 5
            most_rebirths = 5

            [bahamut]
            enabled = true
            # Seconds to hold right-click.
            charge = 2
            # The blast is this many TNT along each side of a cube: 3 = 27 TNT at once.
            tnt = 3
            break_blocks = true

            [leviathan]
            enabled = true
            blocks = 12
            slow_seconds = 5
            # Seconds of drowning (1 heart each) within a quarter, half, three quarters and all of the range.
            drowning = [15, 10, 5, 3]

            [tiamat]
            enabled = true
            blocks = 16
            hearts = 8
            # No boost pushes a head past this.
            most_hearts = 10
            burn = 5
            frost = 8
            poison_hearts = 3
            stun = 2
            acid_armor = 25
            acid_seconds = 10

            [fafnir]
            enabled = true
            seconds = 10
            # Percent less damage from everywhere but behind.
            protection = 90

            [quetzalcoatl]
            enabled = true
            seconds = 10
            blocks = 10
            height = 20

            [nidhoggr]
            enabled = true
            seconds = 30
            ally_minutes = 5
            allies = 5

            [jormungandr]
            enabled = true
            seconds = 20
            # Blocks across.
            size = 9
            venom = 4

            [apophis]
            enabled = true
            seconds = 20
            blocks = 15

            [vritra]
            enabled = true
            # Hearts against bosses and players; anything else is erased by a direct hit.
            boss_hearts = 15
            ground_hearts = 8
            blocks = 12
            slow_seconds = 30
            """;

    private static final Map<String, double[]> BUILT_IN = TomlFile.of(DEFAULTS).numbers();
    private static Map<String, double[]> live = BUILT_IN;

    private SpellNumbers() {
    }

    static void load(TomlFile file) {
        Map<String, double[]> read = new HashMap<>(BUILT_IN);
        file.numbers().forEach((path, values) -> {
            if (BUILT_IN.containsKey(path) && values.length > 0) {
                read.put(path, values);
            }
        });
        live = read;
    }

    public static boolean on(String enchant) {
        double[] enabled = live.get(enchant + ".enabled");
        return enabled == null || enabled[0] != 0;
    }

    /** The value for a level. Settings with a single value ignore the level. */
    public static double get(String path, int level) {
        return EnchantSettings.at(live.get(path), level);
    }

    public static double get(String path) {
        return get(path, 1);
    }

    public static int ticks(String path, int level) {
        return (int) Math.round(get(path, level) * 20);
    }
}
