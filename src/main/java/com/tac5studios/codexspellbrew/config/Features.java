package com.tac5studios.codexspellbrew.config;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.List;

/** Master switches (features.toml). Read once at startup; changes need a restart. */
public final class Features {
    private static final String DEFAULTS = """
            # Codex: Spellbrew master switches.
            # Changes in this file need a server restart. Everything else reloads with /spellbrew reload.

            [shards]
            # Essence, Ascension and Divine Shards drop from mobs.
            mob_drops = true
            # Essence, Ascension and Divine Shards can show up in loot chests.
            chest_loot = true

            [essence_of_magic]
            # Essence Shard -> Essence of Magic in the stonecutter.
            stonecutter = true
            # Essence Shard -> Essence of Magic in the anvil (shard in the first slot).
            anvil = true

            [arcane_anvil]
            # The Arcane Anvil and its recipe.
            enabled = true

            [arcane_table]
            # The Arcane Table and its recipe.
            enabled = true

            [arcane_cauldron]
            # The Arcane Cauldron and its recipe.
            enabled = true

            [custom_potions]
            # The twenty potions of the Arcane Cauldron. false: nothing can be brewed in it and no Potion Recipes drop.
            enabled = true

            [warp_pads]
            # Crafting Warp Pads. Pads that already stand, as in Magus towers, always work.
            enabled = true

            [lecterns]
            # Crafting lecterns out of stone, metal and the like. Those that already stand stay.
            enabled = true
            # They also take the game's own enchanted books.
            vanilla_books = true

            [attunement]
            # The Arcane Table, Anvil and Cauldron can only be broken by the player who placed them, and repel everyone else.
            enabled = true

            [magus]
            # The Magus takes the item set in magus.toml, emeralds by default.
            # true: he takes this server's own currency instead, from the player's balance. Needs Elements: Vault and an economy.
            server_currency = false

            [guide_book]
            # Every player gets the guide book the first time they join.
            give_on_join = true

            [herbs]
            # Potion herbs grow wild.
            wild = true
            # Also sow them, once, in chunks that were generated before this mod was added.
            existing_land = true

            [anvil]
            # Removes the vanilla anvil's "Too Expensive!" limit.
            no_cost_cap = true

            [overlap_guard]
            # A switch in this file turns itself off while a mod that does the same job is installed: "section.switch=modid".
            mods = ["anvil.no_cost_cap=apothic_enchanting", "anvil.no_cost_cap=easyanvils", "anvil.no_cost_cap=taxfreelevels"]
            # Switches to keep on anyway, for example force_on = ["anvil.no_cost_cap"].
            force_on = []
            """;

    public static boolean mobDrops = true;
    public static boolean chestLoot = true;
    public static boolean stonecutter = true;
    public static boolean anvil = true;

    public static boolean arcaneAnvil = true;
    public static boolean arcaneTable = true;
    public static boolean arcaneCauldron = true;
    public static boolean customPotions = true;
    public static boolean warpPads = true;
    public static boolean lecterns = true;
    public static boolean vanillaBooksOnLecterns = true;
    public static boolean attunement = true;
    public static boolean serverCurrency;
    public static boolean guideOnJoin = true;
    public static boolean wildHerbs = true;
    public static boolean herbsInOldLand = true;
    public static boolean noAnvilCap = true;

    private static final List<String> GUARDED = List.of("anvil.no_cost_cap=apothic_enchanting", "anvil.no_cost_cap=easyanvils", "anvil.no_cost_cap=taxfreelevels");

    private Features() {
    }

    public static Path dir() {
        return FMLPaths.CONFIGDIR.get().resolve("codex_spellbrew");
    }

    public static void load() {
        Path file = dir().resolve("features.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            t = TomlFile.of(DEFAULTS);
        } else {
            t.addMissing(file, DEFAULTS);
            t.addMissingKeys(file, DEFAULTS);
        }
        mobDrops = on(t, "shards.mob_drops", true);
        chestLoot = on(t, "shards.chest_loot", true);
        stonecutter = on(t, "essence_of_magic.stonecutter", true);
        anvil = on(t, "essence_of_magic.anvil", true);
        arcaneAnvil = on(t, "arcane_anvil.enabled", true);
        arcaneTable = on(t, "arcane_table.enabled", true);
        arcaneCauldron = on(t, "arcane_cauldron.enabled", true);
        customPotions = on(t, "custom_potions.enabled", true);
        warpPads = on(t, "warp_pads.enabled", true);
        lecterns = on(t, "lecterns.enabled", true);
        vanillaBooksOnLecterns = on(t, "lecterns.vanilla_books", true);
        attunement = on(t, "attunement.enabled", true);
        serverCurrency = on(t, "magus.server_currency", false);
        guideOnJoin = on(t, "guide_book.give_on_join", true);
        wildHerbs = on(t, "herbs.wild", true);
        herbsInOldLand = on(t, "herbs.existing_land", true);
        noAnvilCap = on(t, "anvil.no_cost_cap", true);
    }

    /** What the file says, unless another installed mod already does it. */
    private static boolean on(TomlFile t, String path, boolean fallback) {
        if (!t.getBool(path, fallback)) {
            return false;
        }
        if (t.getStrings("overlap_guard.force_on", List.of()).contains(path)) {
            return true;
        }
        for (String pair : t.getStrings("overlap_guard.mods", GUARDED)) {
            String[] sides = pair.split("=", 2);
            if (sides.length == 2 && sides[0].strip().equals(path) && ModList.get().isLoaded(sides[1].strip())) {
                CodexSpellbrew.LOGGER.info("{} is off because {} already does it. overlap_guard.force_on in features.toml keeps it on.", path, sides[1].strip());
                return false;
            }
        }
        return true;
    }

    public static boolean byName(String name) {
        return switch (name) {
            case "mob_drops" -> mobDrops;
            case "chest_loot" -> chestLoot;
            case "stonecutter" -> stonecutter;
            case "anvil" -> anvil;
            case "arcane_anvil" -> arcaneAnvil;
            case "arcane_table" -> arcaneTable;
            case "arcane_cauldron" -> arcaneCauldron;
            case "custom_potions" -> customPotions;
            case "warp_pads" -> warpPads;
            case "lecterns" -> lecterns;
            case "stars" -> WishSettings.stars;
            default -> false;
        };
    }
}
