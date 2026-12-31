package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.config.TomlFile;

import java.nio.file.Path;

/** client.toml: how strong the effects are on this computer. Read at startup and every time a Spellbrew menu opens. */
final class ClientSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew client settings. Read at startup and every time a Spellbrew menu is opened.

            [arcane_anvil]
            # Strength in percent, 0 turns that part off.
            effects = 100
            lightning = 100
            shake = 100
            # The menu lighting up on a strike. Always off while the game's "Hide Lightning Flashes" option is on.
            flash = 100

            [arcane_table]
            effects = 100

            [arcane_cauldron]
            effects = 100
            shake = 100

            [magus_tower]
            # The runes rising around Magus towers.
            runes = 100

            [warp_pad]
            # How fast the runes turn, in percent. 0 keeps them still.
            spin = 100

            [aurelios]
            # The aurora around him, in percent.
            aurora = 100
            # Whether the sky turns to night while he is there.
            dark_sky = true

            [second_skin]
            # The shell that lights up around your screen when Second Skin blocks a hit for you.
            screen_flash = 100
            """;

    static float secondSkinFlash = 1;
    static float towerRunes = 1;
    static float padSpin = 1;
    static float wishEffects = 1;
    static float wishSky = 1;
    static float tableEffects = 1;
    static float cauldronEffects = 1;
    static float cauldronShake = 1;

    static TomlFile load() {
        Path file = Features.dir().resolve("client.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t != null) {
            t.addMissing(file, DEFAULTS);
            padSpin = t.getInt("warp_pad.spin", 100, 0, 1000) / 100F;
            tableEffects = t.getInt("arcane_table.effects", 100, 0, 200) / 100F;
            cauldronEffects = t.getInt("arcane_cauldron.effects", 100, 0, 200) / 100F;
            cauldronShake = t.getInt("arcane_cauldron.shake", 100, 0, 300) / 100F;
            wishEffects = t.getInt("aurelios.aurora", 100, 0, 200) / 100F;
            wishSky = t.getBool("aurelios.dark_sky", true) ? 1 : 0;
            towerRunes = t.getInt("magus_tower.runes", 100, 0, 200) / 100F;
            secondSkinFlash = t.getInt("second_skin.screen_flash", 100, 0, 150) / 100F;
        }
        return t;
    }

    static void apply(AnvilRitual ritual, boolean hideFlashes) {
        TomlFile t = load();
        if (t != null) {
            ritual.effects = t.getInt("arcane_anvil.effects", 100, 0, 200) / 100F;
            ritual.lightning = t.getInt("arcane_anvil.lightning", 100, 0, 200) / 100F;
            ritual.shake = t.getInt("arcane_anvil.shake", 100, 0, 300) / 100F;
            ritual.flash = t.getInt("arcane_anvil.flash", 100, 0, 150) / 100F;
        }
        if (hideFlashes) {
            ritual.flash = 0;
        }
    }

    private ClientSettings() {
    }
}
