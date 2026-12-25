package com.tac5studios.codexspellbrew.book;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.EnchantSettings;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One Spellbrew enchant: the tier it starts at, the tier it can ascend to, its highest level and the gear it fits. */
public record SpellEnchant(ResourceLocation id, Tier start, Tier cap, int maxLevel, GearType gear) {
    private static final Map<ResourceLocation, SpellEnchant> ALL = new LinkedHashMap<>();

    static {
        add("nightshade", Tier.COMMON, Tier.S_CLASS, 5, GearType.BLADES);
        add("bloodwake", Tier.RARE, Tier.LEGENDARY, 3, GearType.MELEE);
        add("second_skin", Tier.RARE, Tier.LEGENDARY, 3, GearType.ARMOR_AND_SHIELDS);
        add("rimefang", Tier.EPIC, Tier.S_CLASS, 3, GearType.WEAPONS);
        add("tempest_edge", Tier.EPIC, Tier.S_CLASS, 3, GearType.SWORDS_AND_MACES);
        add("featherstep", Tier.S_CLASS, Tier.S_CLASS, 1, GearType.BOOTS);
        add("runebrand", Tier.RARE, Tier.LEGENDARY, 3, GearType.SWORDS_AND_AXES);
        add("brewblade", Tier.EPIC, Tier.S_CLASS, 3, GearType.SWORDS);
        add("spellthief", Tier.LEGENDARY, Tier.S_CLASS, 3, GearType.SWORDS);
        add("grudgebearer", Tier.COMMON, Tier.EPIC, 3, GearType.SWORDS_AND_AXES);
        add("hexmark", Tier.RARE, Tier.LEGENDARY, 3, GearType.BOWS);
        add("anchor_rune", Tier.RARE, Tier.EPIC, 3, GearType.SWORDS_AND_MACES);
        add("guardians_oath", Tier.COMMON, Tier.EPIC, 3, GearType.SWORDS);
        add("essence_surge", Tier.LEGENDARY, Tier.LEGENDARY, 3, GearType.SWORDS);
        add("shardseeker", Tier.COMMON, Tier.RARE, 3, GearType.MELEE);
        add("wardbreaker", Tier.RARE, Tier.LEGENDARY, 3, GearType.AXES);
        add("glyphshot", Tier.RARE, Tier.LEGENDARY, 3, GearType.BOWS_AND_CROSSBOWS);
        add("echo_volley", Tier.EPIC, Tier.S_CLASS, 3, GearType.BOWS);
        add("runefuse", Tier.EPIC, Tier.LEGENDARY, 2, GearType.CROSSBOWS);
        add("wayshot", Tier.S_CLASS, Tier.S_CLASS, 1, GearType.BOWS);
        add("essence_draw", Tier.LEGENDARY, Tier.LEGENDARY, 1, GearType.BOWS);
        add("alchemists_eye", Tier.LEGENDARY, Tier.S_CLASS, 3, GearType.HELMETS);
        add("transmute", Tier.EPIC, Tier.S_CLASS, 3, GearType.HELMETS);
        add("rune_mirror", Tier.RARE, Tier.LEGENDARY, 3, GearType.CHESTPLATES);
        add("concord", Tier.LEGENDARY, Tier.S_CLASS, 3, GearType.CHESTPLATES);
        add("spellguard", Tier.LEGENDARY, Tier.S_CLASS, 3, GearType.CHESTPLATES);
        add("counterglyph", Tier.EPIC, Tier.S_CLASS, 3, GearType.SHIELDS);
        add("aftertaste", Tier.RARE, Tier.LEGENDARY, 3, GearType.LEGGINGS);
        add("rune_step", Tier.EPIC, Tier.LEGENDARY, 3, GearType.BOOTS);
        add("wraithstep", Tier.LEGENDARY, Tier.LEGENDARY, 3, GearType.BOOTS);
        add("lanternstep", Tier.COMMON, Tier.RARE, 3, GearType.BOOTS);
        add("depthforged", Tier.RARE, Tier.EPIC, 3, GearType.ARMOR);
        add("essence_tap", Tier.RARE, Tier.LEGENDARY, 3, GearType.PICKAXES);
        add("verdant_rune", Tier.COMMON, Tier.EPIC, 3, GearType.HOES);
        add("archivist", Tier.RARE, Tier.RARE, 3, GearType.AXES);
        add("deepcall", Tier.EPIC, Tier.LEGENDARY, 3, GearType.FISHING_RODS);
        add("quakeheart", Tier.EPIC, Tier.S_CLASS, 3, GearType.MACES);
        add("runemend", Tier.EPIC, Tier.EPIC, 3, GearType.ANY);
        add("attunement", Tier.RARE, Tier.EPIC, 3, GearType.ANY);
        add("ouroboros", Tier.GOD, Tier.GOD, 1, GearType.WEAPONS_AND_TOOLS);
        add("bahamut", Tier.GOD, Tier.GOD, 1, GearType.SWORDS_AND_MACES);
        add("leviathan", Tier.GOD, Tier.GOD, 1, GearType.TRIDENTS);
        add("tiamat", Tier.GOD, Tier.GOD, 1, GearType.CHESTPLATES);
        add("fafnir", Tier.GOD, Tier.GOD, 1, GearType.LEGGINGS);
        add("quetzalcoatl", Tier.GOD, Tier.GOD, 1, GearType.BOOTS);
        add("nidhoggr", Tier.GOD, Tier.GOD, 1, GearType.AXES);
        add("jormungandr", Tier.GOD, Tier.GOD, 1, GearType.SHIELDS);
        add("apophis", Tier.GOD, Tier.GOD, 1, GearType.HELMETS);
        add("vritra", Tier.GOD, Tier.GOD, 1, GearType.BOWS);
    }

    private static void add(String name, Tier start, Tier cap, int maxLevel, GearType gear) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, name);
        ALL.put(id, new SpellEnchant(id, start, cap, maxLevel, gear));
    }

    public static List<SpellEnchant> all() {
        return List.copyOf(ALL.values());
    }

    /** Null when no enchant has this id. */
    public static SpellEnchant byId(ResourceLocation id) {
        return ALL.get(id);
    }

    /** Every switched-on enchant that has books of this tier. */
    public static List<SpellEnchant> ofTier(Tier tier) {
        List<SpellEnchant> out = new ArrayList<>();
        for (SpellEnchant enchant : ALL.values()) {
            if (enchant.isOn() && enchant.hasTier(tier)) {
                out.add(enchant);
            }
        }
        return out;
    }

    /** Off means no new books of it turn up anywhere. */
    public boolean isOn() {
        return EnchantSettings.on(id.getPath());
    }

    public boolean hasTier(Tier tier) {
        return tier.ordinal() >= start.ordinal() && tier.ordinal() <= cap.ordinal();
    }

    // Ascending goes tier, level, tier, level: a book reaches a new tier one level below that tier's highest.
    // At the cap only levels are left, so every level can be found there.
    public int lowestLevel(Tier tier) {
        return Math.min(maxLevel, Math.max(1, tier.ordinal() - start.ordinal()));
    }

    public int highestLevel(Tier tier) {
        return tier == cap ? maxLevel : Math.min(maxLevel, tier.ordinal() - start.ordinal() + 1);
    }

    public MutableComponent name() {
        return Component.translatable("enchantment." + id.getNamespace() + "." + id.getPath());
    }

    public MutableComponent lore() {
        return Component.translatable("enchantment." + id.getNamespace() + "." + id.getPath() + ".lore");
    }

    public MutableComponent fits() {
        return Component.translatable("enchantment." + id.getNamespace() + "." + id.getPath() + ".fits");
    }
}
