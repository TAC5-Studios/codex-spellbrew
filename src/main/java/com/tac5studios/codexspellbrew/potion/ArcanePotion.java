package com.tac5studios.codexspellbrew.potion;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;

import java.util.Locale;

/** Every potion of the Arcane Cauldron, with its tier and the color of its liquid. */
public enum ArcanePotion {
    STONESKIN(Tier.EPIC, 0x8C97A6, Stat.STONESKIN_SECONDS, 2),
    MAGNETISM(Tier.EPIC, 0xE2503A, Stat.MAGNETISM_SECONDS, 1),
    CALM(Tier.EPIC, 0xF2C9E6, Stat.CALM_SECONDS, 2),
    SUREFOOT(Tier.EPIC, 0x7FD0FF, Stat.SUREFOOT_SECONDS, 2),
    WINDWARD(Tier.EPIC, 0xC9F2DD, Stat.WINDWARD_SECONDS, 1),
    KINSHIP(Tier.EPIC, 0xFF9A4A, Stat.KINSHIP_SECONDS, 3),
    PLUNDER(Tier.LEGENDARY, 0xF0B020, Stat.PLUNDER_SECONDS, 2),
    HUNTERS_SENSE(Tier.LEGENDARY, 0x2FD6B0, Stat.HUNTERS_SENSE_SECONDS, 1),
    PROSPECTOR(Tier.LEGENDARY, 0xFFE95A, Stat.PROSPECTOR_SECONDS, 1),
    PURITY(Tier.LEGENDARY, 0xF7FBFF, Stat.PURITY_SECONDS, 2),
    SHARDCALLER(Tier.LEGENDARY, 0xB56AFF, Stat.SHARDCALLER_SECONDS, 1),
    TIMELESS(Tier.LEGENDARY, 0x9DB37A, Stat.TIMELESS_SECONDS, 1),
    UNDYING(Tier.S_CLASS, 0x1FC7C0, Stat.UNDYING_SECONDS, 1),
    RENEWAL(Tier.S_CLASS, 0xC08AFF, null, 2),
    IRON_GUT(Tier.S_CLASS, 0xFF8A1E, Stat.IRON_GUT_SECONDS, 2),
    TITAN(Tier.S_CLASS, 0xD8283A, Stat.TITAN_SECONDS, 4),
    DRAGONHEART(Tier.S_CLASS, 0xFF5A1A, Stat.DRAGONHEART_SECONDS, 1),
    WYRMBLOOD(Tier.GOD, 0xFFE9A0, Stat.WYRMBLOOD_SECONDS, 1),
    WYRMHEART(Tier.GOD, 0xFF3F78, null, 2),
    DOMINION(Tier.GOD, 0x7A3CF0, Stat.DOMINION_SECONDS, 2);

    private final Tier tier;
    private final int color;
    private final Stat seconds;
    private final int lines;

    ArcanePotion(Tier tier, int color, Stat seconds, int lines) {
        this.tier = tier;
        this.color = color;
        this.seconds = seconds;
        this.lines = lines;
    }

    public Tier tier() {
        return tier;
    }

    public int color() {
        return color;
    }

    /** How long it lasts, or null if it works at once. */
    public Stat seconds() {
        return seconds;
    }

    /** How many lines its effects take in the tooltip. */
    public int lines() {
        return lines;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
