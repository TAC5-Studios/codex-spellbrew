package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.compat.Ids;
import com.tac5studios.codexspellbrew.herb.SeedItem;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.grimoire.MissingPageItem;
import com.tac5studios.codexspellbrew.grimoire.RecipeItem;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.item.ArcanePotionItem;
import com.tac5studios.codexspellbrew.item.BookItem;
import com.tac5studios.codexspellbrew.item.GrimoireItem;
import com.tac5studios.codexspellbrew.item.GuideBookItem;
import com.tac5studios.codexspellbrew.item.HerbItem;
import com.tac5studios.codexspellbrew.item.ShardItem.Kind;
import com.tac5studios.codexspellbrew.item.ShardItem;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternItem;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.warp.WarpPadItem;
import com.tac5studios.codexspellbrew.wish.Dragon;
import com.tac5studios.codexspellbrew.wish.DragonWingsItem;
import com.tac5studios.codexspellbrew.wish.DragonlingEggItem;
import com.tac5studios.codexspellbrew.wish.SatchelItem;
import com.tac5studios.codexspellbrew.wish.SeekerItem;
import com.tac5studios.codexspellbrew.wish.StarHoard;
import com.tac5studios.codexspellbrew.wish.StarItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CodexSpellbrew.MOD_ID);

    /** Essence Shards: Common through S Class. */
    public static final List<Tier> ESSENCE_TIERS = List.of(Tier.COMMON, Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS);
    /** Ascension Shards: Rare through S Class (no Common Ascension Shard). */
    public static final List<Tier> ASCENSION_TIERS = List.of(Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS);

    public static final Map<Tier, DeferredItem<ShardItem>> ESSENCE_SHARDS = new EnumMap<>(Tier.class);
    public static final Map<Tier, DeferredItem<ShardItem>> ASCENSION_SHARDS = new EnumMap<>(Tier.class);

    /** Enchant books come in every tier, God included. */
    public static final List<Tier> BOOK_TIERS = List.of(Tier.COMMON, Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS, Tier.GOD);
    /** Enchant books, one item per tier. */
    public static final Map<Tier, DeferredItem<BookItem>> BOOKS = new EnumMap<>(Tier.class);

    public static final DeferredItem<ShardItem> DIVINE_SHARD = ITEMS.register("divine_shard",
            () -> new ShardItem(Kind.DIVINE, Tier.GOD, Ids.item("divine_shard").rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<Item> ESSENCE_OF_MAGIC = ITEMS.registerSimpleItem("essence_of_magic");

    public static final DeferredItem<GrimoireItem> GRIMOIRE = ITEMS.register("grimoire", () -> new GrimoireItem(Ids.item("grimoire").stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<MissingPageItem> MISSING_PAGE = ITEMS.register("missing_page", () -> new MissingPageItem(Ids.item("missing_page").stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<RecipeItem> POTION_RECIPE = ITEMS.register("potion_recipe", () -> new RecipeItem(Ids.item("potion_recipe").stacksTo(16)));

    public static final DeferredItem<BlockItem> ARCANE_ANVIL = ITEMS.registerSimpleBlockItem(ModBlocks.ARCANE_ANVIL, new Item.Properties().rarity(Rarity.RARE));

    public static final DeferredItem<BlockItem> ARCANE_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.ARCANE_TABLE, new Item.Properties().rarity(Rarity.RARE));

    public static final DeferredItem<BlockItem> ARCANE_CAULDRON = ITEMS.registerSimpleBlockItem(ModBlocks.ARCANE_CAULDRON, new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    /** The seven Celestial Stars by number. They are only worth something with the hoard's stamp on them. */
    public static final Map<Integer, DeferredItem<StarItem>> CELESTIAL_STARS = stars();

    public static final DeferredItem<SatchelItem> ALCHEMISTS_SATCHEL = ITEMS.register("alchemists_satchel", () -> new SatchelItem(Ids.item("alchemists_satchel").stacksTo(1).rarity(Rarity.RARE)));

    /** A pair of wings for every Divine dragon. */
    public static final Map<Dragon, DeferredItem<DragonWingsItem>> DRAGON_WINGS = new EnumMap<>(Dragon.class);

    public static final DeferredItem<DragonlingEggItem> DRAGONLING_EGG = ITEMS.register("dragonling_egg", () -> new DragonlingEggItem(Ids.item("dragonling_egg").stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<SmithingTemplateItem> DRAGON_SCALE_TRIM = ITEMS.register("dragon_scale_armor_trim_smithing_template",
            () -> SmithingTemplateItem.createArmorTrimTemplate(Ids.item("dragon_scale_armor_trim_smithing_template")));

    public static final DeferredItem<SeekerItem> STAR_SEEKER = ITEMS.register("star_seeker", () -> new SeekerItem(Ids.item("star_seeker").stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<GuideBookItem> GUIDE_BOOK = ITEMS.register("guide_book", () -> new GuideBookItem(Ids.item("guide_book").stacksTo(1)));

    public static final DeferredItem<MaterialLecternItem> LECTERN = ITEMS.register("lectern", () -> new MaterialLecternItem(ModBlocks.LECTERN.get(), Ids.item("lectern").useBlockDescriptionPrefix()));

    public static final DeferredItem<WarpPadItem> WARP_PAD = ITEMS.register("warp_pad", () -> new WarpPadItem(ModBlocks.WARP_PAD.get(), Ids.item("warp_pad").useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> RUNED_OBSIDIAN = ITEMS.registerSimpleBlockItem(ModBlocks.RUNED_OBSIDIAN);

    public static final DeferredItem<BlockItem> RUNE_HEART = ITEMS.registerSimpleBlockItem(ModBlocks.RUNE_HEART, new Item.Properties().rarity(Rarity.RARE));

    public static final Map<Herb, DeferredItem<HerbItem>> HERBS = new EnumMap<>(Herb.class);
    public static final Map<Herb, DeferredItem<SeedItem>> SEEDS = new EnumMap<>(Herb.class);
    public static final Map<ArcanePotion, DeferredItem<ArcanePotionItem>> POTIONS = new EnumMap<>(ArcanePotion.class);

    static {
        for (Dragon dragon : Dragon.values()) {
            DRAGON_WINGS.put(dragon, ITEMS.register("dragon_wings_" + dragon.id(), () -> new DragonWingsItem(dragon, Ids.item("dragon_wings_" + dragon.id()).stacksTo(1).rarity(Rarity.EPIC).fireResistant())));
        }
        for (Herb herb : Herb.values()) {
            HERBS.put(herb, ITEMS.register(herb.id(), () -> new HerbItem(Ids.item(herb.id()))));
            SEEDS.put(herb, ITEMS.register(herb.id() + "_seeds", () -> new SeedItem(ModBlocks.HERBS.get(herb).get(), Ids.item(herb.id() + "_seeds"))));
        }
        for (ArcanePotion potion : ArcanePotion.values()) {
            POTIONS.put(potion, ITEMS.register("potion_" + potion.id(), () -> {
                Item.Properties properties = Ids.item("potion_" + potion.id()).stacksTo(1);
                return new ArcanePotionItem(potion, potion.tier() == Tier.GOD ? properties.fireResistant() : properties);
            }));
        }
        for (Tier tier : ESSENCE_TIERS) {
            ESSENCE_SHARDS.put(tier, ITEMS.register("essence_shard_" + tier.id(),
                    () -> new ShardItem(Kind.ESSENCE, tier, Ids.item("essence_shard_" + tier.id()))));
        }
        for (Tier tier : BOOK_TIERS) {
            BOOKS.put(tier, ITEMS.register("enchant_book_" + tier.id(), () -> {
                Item.Properties properties = Ids.item("enchant_book_" + tier.id()).stacksTo(1);
                return new BookItem(tier, tier == Tier.GOD ? properties.fireResistant() : properties);
            }));
        }
        for (Tier tier : ASCENSION_TIERS) {
            ASCENSION_SHARDS.put(tier, ITEMS.register("ascension_shard_" + tier.id(),
                    () -> new ShardItem(Kind.ASCENSION, tier, Ids.item("ascension_shard_" + tier.id()))));
        }
    }

    private static Map<Integer, DeferredItem<StarItem>> stars() {
        Map<Integer, DeferredItem<StarItem>> out = new LinkedHashMap<>();
        for (int i = 1; i <= StarHoard.STARS; i++) {
            int number = i;
            out.put(number, ITEMS.register("celestial_star_" + number, () -> new StarItem(number, Ids.item("celestial_star_" + number).stacksTo(1).fireResistant())));
        }
        return out;
    }

    private ModItems() {
    }

    /** Tier of an Essence Shard item, or null if the item isn't one. */
    public static Tier essenceTier(Item item) {
        for (Map.Entry<Tier, DeferredItem<ShardItem>> e : ESSENCE_SHARDS.entrySet()) {
            if (e.getValue().get() == item) {
                return e.getKey();
            }
        }
        return null;
    }
}
