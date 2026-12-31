package com.tac5studios.codexspellbrew.config;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** wishes.toml: the seven Celestial Stars and the seeker. */
public final class WishSettings {
    private static final String DEFAULTS = """
            # Codex: Spellbrew Celestial Stars. Reload with /spellbrew reload.

            [stars]
            # Seven stars lie hidden in the Overworld. There are never more than seven on a server.
            enabled = true
            # They scatter anywhere inside the world border. The game's own border and ChunkyBorder are both noticed.
            # Stars left outside when the border shrinks hide again inside it.
            within_border = true
            # Without a border, or with within_border off: how far from the world spawn they scatter, in blocks.
            distance = [300, 3000]
            # A star nobody has carried for this many real days slips away and hides again. 0 keeps it forever.
            lost_after_days = 7

            [summoning]
            # Right-clicking a star with all seven in your pockets calls Aurelios. Only in the Overworld, under open sky.
            enabled = true
            # He stays until the caller says farewell. If the caller logs off, dies, goes out of sight or is AFK,
            # he waits this long for them to come back, in seconds.
            waits = 180
            # How far away players see him and the dark sky, in blocks.
            seen_from = 256

            [wishes]
            # How many wishes he offers, picked at random.
            offers = 5
            # Wishes he never offers, for example without = ["dragons_hoard", "unbreakable"].
            without = []
            # Shards in the Shard trove and the Shard rain.
            trove = 32
            rain = 64
            # What the Server coffers pay, in the server's money. Needs Elements: Vault. 0 turns it off.
            coffers = 10000
            # Dragon wings glide like an elytra, without wearing down. false makes them looks only.
            wings_fly = true

            [seeker]
            # The Star Seeker also points to stars other players carry.
            finds_carried = false
            """;

    public static boolean stars = true;
    public static boolean wingsFly = true;
    public static boolean withinBorder = true;
    public static int[] distance = {300, 3000};
    public static int lostAfterDays = 7;
    public static boolean findsCarried;
    public static boolean summoning = true;
    public static int stays = 180;
    public static int offers = 5;
    public static Set<String> without = Set.of();
    public static int trove = 32;
    public static int rain = 64;
    public static int coffers = 10000;
    public static int seenFrom = 256;

    public static boolean load() {
        Path file = Features.dir().resolve("wishes.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            return false;
        }
        t.addMissing(file, DEFAULTS);
        t.addMissingKeys(file, DEFAULTS);
        stars = t.getBool("stars.enabled", true);
        withinBorder = t.getBool("stars.within_border", true);
        distance = t.getRange("stars.distance", 300, 3000, 32, 1_000_000);
        lostAfterDays = t.getInt("stars.lost_after_days", 7, 0, 3650);
        summoning = t.getBool("summoning.enabled", true);
        stays = t.getInt("summoning.waits", 180, 10, 3600);
        offers = t.getInt("wishes.offers", 5, 1, 8);
        without = Set.copyOf(t.getStrings("wishes.without", List.of()));
        trove = t.getInt("wishes.trove", 32, 1, 1024);
        rain = t.getInt("wishes.rain", 64, 1, 1024);
        coffers = t.getInt("wishes.coffers", 10000, 0, Integer.MAX_VALUE);
        wingsFly = t.getBool("wishes.wings_fly", true);
        seenFrom = t.getInt("summoning.seen_from", 256, 48, 1024);
        findsCarried = t.getBool("seeker.finds_carried", false);
        return true;
    }

    private WishSettings() {
    }
}
