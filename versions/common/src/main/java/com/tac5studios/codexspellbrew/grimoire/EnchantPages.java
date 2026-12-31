package com.tac5studios.codexspellbrew.grimoire;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Which numbers from enchants.toml each enchant's page shows. The text is in the language file, under (enchantment).page. */
public final class EnchantPages {
    /** One line: what it says in front, the setting behind it and the unit it is in. */
    public record Row(String label, String path, String unit) {
    }

    private static final String GOD_COOLDOWN = "divine.cooldown";
    private static final Map<String, List<Row>> PAGES = new LinkedHashMap<>();

    static {
        page("nightshade", "lasts", "seconds", "s", "poison", "strength", "");
        page("bloodwake", "healed", "heal", "%", "absorption", "absorption_hearts", "h", "fades", "fade_seconds", "s");
        page("second_skin", "grows_back", "seconds", "s");
        page("rimefang", "chance", "chance", "%", "frozen", "seconds", "s", "attack_slow", "attack_slow", "%");
        page("tempest_edge", "chance", "chance", "%", "hearts", "hearts", "h", "cooldown", "cooldown", "s");
        page("featherstep", "safe_fall", "blocks", "b", "beyond", "reduction", "%");
        page("runebrand", "hearts", "hearts", "h", "hits", "brands", "", "within", "seconds", "s");
        page("brewblade", "kills", "kills", "");
        page("spellthief", "lasts", "seconds", "s");
        page("grudgebearer", "more_damage", "damage", "+");
        page("hexmark", "more_damage", "damage", "+", "lasts", "seconds", "s", "cooldown", "cooldown", "s");
        page("anchor_rune", "hearts", "hearts", "h", "ring", "blocks", "b", "lasts", "seconds", "s");
        page("guardians_oath", "more_damage", "damage", "+");
        page("essence_surge", "lasts", "seconds", "s", "cooldown", "cooldown", "s");
        page("shardseeker", "chance", "chance", "%");
        page("wardbreaker", "ignored", "armor", "%");
        page("glyphshot", "lasts", "seconds", "s", "range", "blocks", "b", "cooldown", "cooldown", "s");
        page("echo_volley", "arrows", "arrows", "", "range", "blocks", "b", "cooldown", "cooldown", "s");
        page("runefuse", "hearts", "hearts", "h", "fuse", "fuse", "s", "armored", "armored", "+");
        page("wayshot", "lasts", "seconds", "s", "cooldown", "cooldown", "s");
        page("essence_draw", "hold", "hold", "s", "more_damage", "damage", "+", "cooldown", "cooldown", "s");
        page("alchemists_eye", "chance", "chance", "%");
        page("transmute", "chance", "chance", "%");
        page("rune_mirror", "chance", "chance", "%");
        page("concord", "shared", "heal", "%", "range", "blocks", "b");
        page("spellguard", "chance", "chance", "%");
        page("counterglyph", "hearts", "hearts", "h", "blocks_needed", "blocks", "");
        page("aftertaste", "of_time", "duration", "%");
        page("rune_step", "distance", "blocks", "b", "cooldown", "cooldown", "s");
        page("wraithstep", "lasts", "seconds", "s", "below", "hearts", "h", "cooldown", "cooldown", "s");
        page("lanternstep", "lasts", "minutes", "m");
        page("depthforged", "up_to", "cap", "", "one_per", "blocks", "b");
        page("essence_tap", "chance", "chance", "%");
        page("verdant_rune", "chance", "chance", "%");
        page("archivist", "chance", "chance", "%");
        page("deepcall", "chance", "chance", "%");
        page("quakeheart", "stunned", "seconds", "s", "range", "blocks", "b", "cooldown", "cooldown", "s");
        page("runemend", "one_point", "seconds", "s");
        page("attunement", "chance_up", "chance", "+");
        page("ouroboros", "durability", "durability", "x", "per_rebirth", "rebirth", "+", "most_rebirths", "most_rebirths", "");
        page("bahamut", "charge", "charge", "s");
        page("leviathan", "range", "blocks", "b", "slowed", "slow_seconds", "s");
        page("tiamat", "hearts_each", "hearts", "h", "range", "blocks", "b");
        page("fafnir", "less_damage", "protection", "%", "lasts", "seconds", "s");
        page("quetzalcoatl", "lifted", "height", "b", "range", "blocks", "b", "lasts", "seconds", "s");
        page("nidhoggr", "lasts", "seconds", "s", "allies", "allies", "", "they_stay", "ally_minutes", "m");
        page("jormungandr", "lasts", "seconds", "s", "across", "size", "b");
        page("apophis", "lasts", "seconds", "s", "range", "blocks", "b");
        page("vritra", "strong_foes", "boss_hearts", "h", "shockwave", "ground_hearts", "h", "range", "blocks", "b");
    }

    private static void page(String enchant, String... rows) {
        List<Row> out = new ArrayList<>();
        for (int i = 0; i + 2 < rows.length; i += 3) {
            out.add(new Row(rows[i], enchant + "." + rows[i + 1], rows[i + 2]));
        }
        PAGES.put(enchant, out);
    }

    public static List<Row> of(String enchant, boolean god) {
        List<Row> rows = new ArrayList<>(PAGES.getOrDefault(enchant, List.of()));
        if (god) {
            rows.add(new Row("cooldown", GOD_COOLDOWN, "m"));
        }
        return rows;
    }

    private EnchantPages() {
    }
}
