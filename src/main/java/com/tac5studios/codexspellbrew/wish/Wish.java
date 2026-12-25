package com.tac5studios.codexspellbrew.wish;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Everything Aurelios can grant. */
public enum Wish {
    DIVINE_TOME, MAX_BOOK, PERFECT_PIECE, ASCENSION(Asks.ITEM), UNBREAKABLE(Asks.ITEM), SHARD_TROVE,
    BREWERS_CRATE, HERB_GARDEN, ELIXIR, ENDLESS_DRAUGHT, GRIMOIRE_PAGE, SATCHEL,
    DRAGONS_HOARD, ORE_VEIN, SHARD_RAIN, DIVINE_GIFT, EXPERIENCE, COFFERS,
    VIGOR(true), SWIFTNESS(true), SIGHT(true), IRON_WILL(true), STEADY_HUNGER(true), LUCK(true),
    WINGS, DRAGONLING, SCALE_TRIM, FAVOR, RENAME(Asks.NAME), GAZE(Asks.COLOR),
    DRAGONHIDE(true), GILLS(true), SCHOLAR(true), GRIP(true), VENOMBLOOD(true), WITHERPROOF(true), ENDERKIN(true), PIGLINS_FRIEND(true),
    VILLAGE_HERO(true), FROSTBORN(true), HUSHED(true), WYRMSCALE(true), BEASTMASTER(true), DEEP_POCKETS(true), LIGHTBEARER(true), SOULKEEPER(true),
    TIDEWARD(true), SMITHS_BLESSING(true), CREEPERS_RESPECT(true), WEBWALKER(true);

    /** What he needs to know before he can grant it. */
    public enum Asks { NOTHING, ITEM, NAME, COLOR }

    private final Asks asks;
    private final boolean lasting;

    Wish() {
        this(Asks.NOTHING, false);
    }

    Wish(Asks asks) {
        this(asks, false);
    }

    Wish(boolean lasting) {
        this(Asks.NOTHING, lasting);
    }

    Wish(Asks asks, boolean lasting) {
        this.asks = asks;
        this.lasting = lasting;
    }

    public Asks asks() {
        return asks;
    }

    /** A blessing that stays with the player for good. */
    public boolean lasting() {
        return lasting || this == GAZE;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static Wish byId(String id) {
        for (Wish wish : values()) {
            if (wish.id().equals(id)) {
                return wish;
            }
        }
        return null;
    }
}
