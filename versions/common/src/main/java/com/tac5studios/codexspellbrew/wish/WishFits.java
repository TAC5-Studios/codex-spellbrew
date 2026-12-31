package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** What the talk shows of the wishes. */
public final class WishFits {
    /** Whether the wish can be about this item. */
    public static boolean fits(Wish wish, ItemStack stack) {
        return wish != null && Granting.fits(wish, stack);
    }

    public static ItemStack icon(Wish wish) {
        ItemLike item = switch (wish) {
            case DIVINE_TOME -> ModItems.BOOKS.get(Tier.GOD).get();
            case MAX_BOOK -> Items.ENCHANTED_BOOK;
            case PERFECT_PIECE -> Items.NETHERITE_SWORD;
            case ASCENSION -> ModItems.ASCENSION_SHARDS.get(Tier.S_CLASS).get();
            case UNBREAKABLE -> Items.ANVIL;
            case SHARD_TROVE -> ModItems.ASCENSION_SHARDS.get(Tier.LEGENDARY).get();
            case BREWERS_CRATE -> ModItems.POTIONS.get(ArcanePotion.PLUNDER).get();
            case HERB_GARDEN -> ModItems.SEEDS.get(Herb.HUSHPETAL).get();
            case ELIXIR -> ModItems.POTIONS.get(ArcanePotion.WYRMBLOOD).get();
            case ENDLESS_DRAUGHT -> ModItems.POTIONS.get(ArcanePotion.STONESKIN).get();
            case GRIMOIRE_PAGE -> ModItems.GRIMOIRE.get();
            case SATCHEL -> ModItems.ALCHEMISTS_SATCHEL.get();
            case DRAGONS_HOARD -> Items.CHEST;
            case ORE_VEIN -> Items.DIAMOND;
            case SHARD_RAIN -> ModItems.ESSENCE_SHARDS.get(Tier.EPIC).get();
            case DIVINE_GIFT -> ModItems.DIVINE_SHARD.get();
            case EXPERIENCE, SOULKEEPER -> Items.EXPERIENCE_BOTTLE;
            case COFFERS -> Items.GOLD_INGOT;
            case VIGOR -> Items.GOLDEN_APPLE;
            case SWIFTNESS -> Items.FEATHER;
            case SIGHT -> Items.ENDER_EYE;
            case IRON_WILL -> Items.SHIELD;
            case STEADY_HUNGER -> Items.COOKED_BEEF;
            case LUCK -> Items.RABBIT_FOOT;
            case WINGS -> ModItems.DRAGON_WINGS.get(Dragon.BAHAMUT).get();
            case DRAGONLING -> ModItems.DRAGONLING_EGG.get();
            case SCALE_TRIM -> ModItems.DRAGON_SCALE_TRIM.get();
            case FAVOR -> Items.DRAGON_HEAD;
            case RENAME -> Items.NAME_TAG;
            case GAZE -> Items.GLOW_INK_SAC;
            case DRAGONHIDE -> Items.MAGMA_BLOCK;
            case GILLS -> Items.HEART_OF_THE_SEA;
            case SCHOLAR -> Items.WRITABLE_BOOK;
            case GRIP -> Items.DIAMOND_PICKAXE;
            case VENOMBLOOD -> Items.SPIDER_EYE;
            case WITHERPROOF -> Items.WITHER_ROSE;
            case ENDERKIN -> Items.ENDER_PEARL;
            case PIGLINS_FRIEND -> Items.GOLD_NUGGET;
            case VILLAGE_HERO -> Items.EMERALD;
            case FROSTBORN -> Items.POWDER_SNOW_BUCKET;
            case HUSHED -> Items.SCULK_SHRIEKER;
            case WYRMSCALE -> Items.TURTLE_SCUTE;
            case BEASTMASTER -> Items.BONE;
            case DEEP_POCKETS -> Items.BUNDLE;
            case LIGHTBEARER -> Items.GLOWSTONE;
            case TIDEWARD -> Items.PRISMARINE_SHARD;
            case SMITHS_BLESSING -> Items.SMITHING_TABLE;
            case CREEPERS_RESPECT -> Items.CREEPER_HEAD;
            case WEBWALKER -> Items.COBWEB;
        };
        return new ItemStack(item);
    }

    private WishFits() {
    }
}
