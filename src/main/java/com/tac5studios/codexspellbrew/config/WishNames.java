package com.tac5studios.codexspellbrew.config;

import net.minecraft.util.RandomSource;

import java.nio.file.Path;
import java.util.List;

/** wish_names.toml: the words the Perfect piece gets its name from. */
public final class WishNames {
    private static final List<String> PLAIN = List.of("Star");

    private static final String DEFAULTS = """
            # Codex: Spellbrew names for the Perfect piece Aurelios can grant. Reload with /spellbrew reload.
            # Every name is put together at random from the words of its group: "Starfang", "Silent Oath" or "Requiem of the Seventh Star".
            # Add as many words of your own as you like.

            [weapons]
            first = ["Star", "Dusk", "Dawn", "Storm", "Ember", "Frost", "Rune", "Void", "Moon", "Sun", "Night", "Ash", "Soul", "Blood", "Thunder", "Wyrm", "Drake", "Grim", "Hollow", "Bright", "Iron", "Gloom", "Sky", "Wraith", "Fate", "Doom", "Oath", "Light", "Shadow", "Comet"]
            second = ["fang", "edge", "reaver", "bane", "song", "render", "cleaver", "brand", "strike", "talon", "bite", "fall", "breaker", "howl", "piercer", "thorn", "wrath", "reach", "cutter", "flare"]
            grand = ["Silent", "Last", "First", "Seventh", "Burning", "Sleepless", "Forgotten", "Crowned", "Starlit", "Endless", "Unbroken", "Weeping", "Golden", "Patient", "Merciful", "Restless", "Hollow", "Radiant", "Ancient", "Wandering"]
            thing = ["Oath", "Requiem", "Verdict", "Promise", "Judgment", "Hymn", "Farewell", "Answer", "Vigil", "Whisper", "Reckoning", "Lament", "Testament", "Rapture", "Mercy", "Hunger", "Sorrow", "Triumph", "Omen", "Dirge"]
            place = ["the Seventh Star", "the Open Sky", "Fallen Kings", "the Long Night", "Aurelios", "the First Dawn", "Quiet Seas", "the Deep Dark", "Broken Crowns", "the Last Wish", "a Thousand Suns", "the Pale Moon", "Lost Constellations", "the Storm's Heart", "Distant Thunder", "the Dragon's Road", "Unspoken Names", "the Sleeping World", "Seven Lights", "the World's Edge"]

            [armor]
            first = ["Star", "Dusk", "Dawn", "Storm", "Ember", "Frost", "Rune", "Moon", "Sun", "Night", "Stone", "Soul", "Wyrm", "Drake", "Iron", "Sky", "Oath", "Light", "Shadow", "Comet", "Tide", "Mist", "Bright", "Titan", "Silver", "Gold", "Ward", "Dream", "Echo", "Cloud"]
            second = ["guard", "ward", "shell", "hide", "scale", "mantle", "shroud", "wall", "weave", "keep", "hold", "veil", "shield", "bastion", "skin", "bulwark", "aegis", "plate", "crest", "embrace"]
            grand = ["Silent", "Last", "First", "Seventh", "Unyielding", "Sleepless", "Forgotten", "Crowned", "Starlit", "Endless", "Unbroken", "Steadfast", "Golden", "Patient", "Merciful", "Towering", "Hallowed", "Radiant", "Ancient", "Wandering"]
            thing = ["Vow", "Refuge", "Vigil", "Sanctuary", "Promise", "Haven", "Embrace", "Watch", "Resolve", "Shelter", "Bastion", "Blessing", "Covenant", "Shroud", "Grace", "Patience", "Burden", "Honor", "Dream", "Legacy"]
            place = ["the Seventh Star", "the Open Sky", "Fallen Kings", "the Long Night", "Aurelios", "the First Dawn", "Quiet Seas", "the Deep Dark", "Broken Crowns", "the Last Wish", "a Thousand Suns", "the Pale Moon", "Lost Constellations", "the Storm's Heart", "Distant Thunder", "the Dragon's Road", "Unspoken Names", "the Sleeping World", "Seven Lights", "the World's Edge"]

            [tools]
            first = ["Star", "Deep", "Stone", "Ember", "Iron", "Rune", "Earth", "Moon", "Sun", "Vein", "Ore", "Crystal", "Wyrm", "Drake", "Dusk", "Dawn", "Gem", "Root", "Core", "Echo", "Grave", "Hollow", "Mountain", "Quarry", "Comet", "Silver", "Gold", "Thunder", "Ridge", "Shard"]
            second = ["delver", "breaker", "seeker", "hewer", "splitter", "finder", "carver", "bite", "tooth", "claw", "caller", "crusher", "singer", "drinker", "shaper", "eater", "reaper", "turner", "fall", "strike"]
            grand = ["Tireless", "Last", "First", "Seventh", "Patient", "Sleepless", "Forgotten", "Crowned", "Starlit", "Endless", "Unbroken", "Hungry", "Golden", "Honest", "Lucky", "Restless", "Deepest", "Radiant", "Ancient", "Wandering"]
            thing = ["Labor", "Harvest", "Descent", "Promise", "Fortune", "Toil", "Discovery", "Hunger", "Search", "Echo", "Bounty", "Craft", "Reward", "Patience", "Heartbeat", "Verdict", "Legacy", "Claim", "Dream", "Answer"]
            place = ["the Seventh Star", "the Deep Dark", "Fallen Kings", "the Long Night", "Aurelios", "the First Forge", "Buried Suns", "the Old Mountain", "Broken Crowns", "the Last Wish", "a Thousand Veins", "the Hollow Hills", "Lost Constellations", "the World's Heart", "Distant Thunder", "the Dragon's Road", "Unspoken Names", "the Sleeping Stone", "Seven Lights", "the World's Root"]
            """;

    private static TomlFile words = TomlFile.of(DEFAULTS);

    public static boolean load() {
        Path file = Features.dir().resolve("wish_names.toml");
        TomlFile t = TomlFile.load(file, DEFAULTS);
        if (t == null) {
            return false;
        }
        words = t;
        return true;
    }

    /** pool is weapons, armor or tools. */
    public static String make(String pool, RandomSource random) {
        return switch (random.nextInt(3)) {
            case 0 -> word(pool, "first", random) + word(pool, "second", random);
            case 1 -> word(pool, "grand", random) + " " + word(pool, "thing", random);
            default -> word(pool, "thing", random) + " of " + word(pool, "place", random);
        };
    }

    private static String word(String pool, String kind, RandomSource random) {
        List<String> all = words.getStrings(pool + "." + kind, PLAIN);
        return all.isEmpty() ? "Star" : all.get(random.nextInt(all.size()));
    }

    private WishNames() {
    }
}
