package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.cauldron.BrewingRecipe;
import com.tac5studios.codexspellbrew.config.ShardSettings;
import com.tac5studios.codexspellbrew.config.WishNames;
import com.tac5studios.codexspellbrew.config.WishSettings;
import com.tac5studios.codexspellbrew.drop.ShardRoller;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.effect.SpellVisuals;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.network.WishSpoken;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModRecipes;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Makes the wishes come true. */
final class Granting {
    private static final String TITLE_SCROLLS = "titlescrolls";
    private static final String TITLE = "dragons_favor";
    /** One for each piece of armor. */
    private static final int TRIMS = 4;
    private static final int HOARD = 27;
    private static final int HOARD_TRIES = 1200;
    private static final int[] NO_LIMITS = new int[Tier.values().length];

    /** Whether it would do anything for this player at all. */
    static boolean possible(ServerPlayer player, Wish wish) {
        if (wish.lasting()) {
            return wish == Wish.GAZE || !Blessings.has(player, wish);
        }
        return switch (wish) {
            case ASCENSION, UNBREAKABLE, RENAME -> anyFits(player, wish);
            case DIVINE_TOME -> !SpellEnchant.ofTier(Tier.GOD).isEmpty();
            case GRIMOIRE_PAGE -> Discoveries.somethingLeft(player);
            case BREWERS_CRATE, ELIXIR, ENDLESS_DRAUGHT, SATCHEL -> Features.customPotions;
            case COFFERS -> Coffers.open();
            case FAVOR -> ModList.get().isLoaded(TITLE_SCROLLS);
            default -> true;
        };
    }

    private static boolean anyFits(ServerPlayer player, Wish wish) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (fits(wish, player.getInventory().getItem(i))) {
                return true;
            }
        }
        return false;
    }

    /** Whether the wish can be about this item. Also asked by the screen. */
    static boolean fits(Wish wish, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return switch (wish) {
            case ASCENSION -> GearEnchants.on(stack).stream().anyMatch(on -> on.tier().ordinal() < on.enchant().cap().ordinal());
            case UNBREAKABLE -> stack.isDamageableItem() && !stack.has(DataComponents.UNBREAKABLE);
            case RENAME -> !(stack.getItem() instanceof StarItem);
            default -> false;
        };
    }

    /** Null when it worked, otherwise what he says instead. */
    @Nullable
    static Component grant(ServerPlayer player, Wish wish, WishSpoken spoken) {
        ItemStack chosen = ItemStack.EMPTY;
        if (wish.asks() == Wish.Asks.ITEM || wish.asks() == Wish.Asks.NAME) {
            if (spoken.slot() < 0 || spoken.slot() >= player.getInventory().getContainerSize() || !fits(wish, player.getInventory().getItem(spoken.slot()))) {
                return Component.translatable("wish.codex_spellbrew.gone");
            }
            chosen = player.getInventory().getItem(spoken.slot());
        }
        if (!possible(player, wish)) {
            return Component.translatable("wish.codex_spellbrew.gone");
        }
        RandomSource random = player.getRandom();
        if (wish.lasting()) {
            Blessings.give(player, wish, spoken.color());
        } else {
            switch (wish) {
                case DIVINE_TOME -> give(player, tome(SpellEnchant.ofTier(Tier.GOD), Tier.GOD, random));
                case MAX_BOOK -> give(player, maxBook(player, random));
                case PERFECT_PIECE -> give(player, perfectPiece(player, random));
                case ASCENSION -> ascend(chosen);
                case UNBREAKABLE -> {
                    chosen.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
                    chosen.setDamageValue(0);
                }
                case SHARD_TROVE -> shards(player, ModItems.ASCENSION_SHARDS, WishSettings.trove, random);
                case BREWERS_CRATE -> {
                    List<ArcanePotion> potions = potions(null);
                    for (int i = 0; i < 5; i++) {
                        give(player, new ItemStack(ModItems.POTIONS.get(potions.get(random.nextInt(potions.size()))).get()));
                    }
                }
                case HERB_GARDEN -> {
                    List<Herb> herbs = new ArrayList<>(List.of(Herb.values()));
                    for (int i = 0; i < 6; i++) {
                        give(player, new ItemStack(ModItems.SEEDS.get(herbs.remove(random.nextInt(herbs.size()))).get(), 4));
                    }
                }
                case ELIXIR -> give(player, bottle(Tier.GOD, random));
                case ENDLESS_DRAUGHT -> {
                    ItemStack bottle = bottle(Tier.EPIC, random);
                    bottle.set(ModComponents.ENDLESS.get(), true);
                    give(player, bottle);
                }
                case GRIMOIRE_PAGE -> Discoveries.reveal(player);
                case SATCHEL -> give(player, satchel(player, random));
                case DRAGONS_HOARD -> give(player, hoard(player, random));
                case ORE_VEIN -> {
                    give(player, new ItemStack(Items.DIAMOND, 64));
                    give(player, new ItemStack(Items.EMERALD, 64));
                    give(player, new ItemStack(Items.NETHERITE_SCRAP, 64));
                }
                case SHARD_RAIN -> shards(player, ModItems.ESSENCE_SHARDS, WishSettings.rain, random);
                case DIVINE_GIFT -> give(player, new ItemStack(ModItems.DIVINE_SHARD.get(), 5));
                case EXPERIENCE -> player.giveExperienceLevels(30);
                case COFFERS -> {
                    Component paid = Coffers.pay(player);
                    if (paid == null) {
                        return Component.translatable("wish.codex_spellbrew.gone");
                    }
                    player.displayClientMessage(Component.translatable("message.codex_spellbrew.coffers", paid), false);
                }
                case WINGS -> give(player, new ItemStack(ModItems.DRAGON_WINGS.get(Dragon.byNumber(random.nextInt(Dragon.values().length))).get()));
                case DRAGONLING -> give(player, Dragonling.egg(Dragon.byNumber(random.nextInt(Dragon.values().length))));
                case SCALE_TRIM -> give(player, new ItemStack(ModItems.DRAGON_SCALE_TRIM.get(), TRIMS));
                case FAVOR -> favor(player);
                case RENAME -> {
                    String name = StringUtil.filterText(spoken.text()).replace("§", "").strip();
                    if (name.isEmpty()) {
                        return Component.translatable("wish.codex_spellbrew.no_name");
                    }
                    chosen.set(ModComponents.STAR_NAME.get(), new StarName(name.substring(0, Math.min(StarName.LONGEST, name.length())), spoken.color() & 0xFFFFFF, spoken.other() & 0xFFFFFF));
                }
                default -> {
                    return Component.translatable("wish.codex_spellbrew.gone");
                }
            }
        }
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position().add(0, 1, 0);
        level.playSound(null, player.blockPosition(), ModSounds.WISH_GRANTED.get(), SoundSource.PLAYERS, 1.2F, 1);
        SpellVisuals.pulse(level, player.position().add(0, 0.1, 0), 5, 22, 0xA9B4FF);
        for (int number = 1; number <= StarHoard.STARS; number++) {
            SpellVisuals.runes(level, at, StarItem.color(number), 4, 0.16);
        }
        CodexSpellbrew.LOGGER.info("Aurelios granted {} the wish {}", player.getGameProfile().getName(), wish.id());
        return null;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        // Bigger piles than a slot holds are split up.
        while (!stack.isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(player, stack.split(Math.min(stack.getCount(), stack.getMaxStackSize())));
        }
    }

    private static List<ArcanePotion> potions(@Nullable Tier tier) {
        List<ArcanePotion> out = new ArrayList<>();
        for (ArcanePotion potion : ArcanePotion.values()) {
            if (tier == null ? potion.tier() != Tier.GOD : potion.tier() == tier) {
                out.add(potion);
            }
        }
        return out;
    }

    private static ItemStack bottle(Tier tier, RandomSource random) {
        List<ArcanePotion> potions = potions(tier);
        return new ItemStack(ModItems.POTIONS.get(potions.get(random.nextInt(potions.size()))).get());
    }

    private static ItemStack tome(List<SpellEnchant> from, Tier tier, RandomSource random) {
        return book(from.get(random.nextInt(from.size())), tier);
    }

    /** A book that can't fail, at the highest level its tier has. */
    private static ItemStack book(SpellEnchant enchant, Tier tier) {
        ItemStack out = new ItemStack(ModItems.BOOKS.get(tier).get());
        out.set(ModComponents.BOOK.get(), new BookData(enchant.id(), enchant.highestLevel(tier), 100, 0, 3));
        return out;
    }

    private static ItemStack maxBook(ServerPlayer player, RandomSource random) {
        List<Holder.Reference<Enchantment>> vanilla = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(e -> e.key().location().getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && !e.key().location().getPath().endsWith("_curse")).toList();
        List<SpellEnchant> own = SpellEnchant.all().stream().filter(e -> e.isOn() && e.cap() != Tier.GOD).toList();
        int pick = random.nextInt(vanilla.size() + own.size());
        if (pick < own.size()) {
            return book(own.get(pick), own.get(pick).cap());
        }
        Holder<Enchantment> enchant = vanilla.get(pick - own.size());
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchant, enchant.value().getMaxLevel()));
    }

    private static ItemStack perfectPiece(ServerPlayer player, RandomSource random) {
        record Piece(Item item, String pool) {
        }
        List<Piece> pieces = List.of(new Piece(Items.NETHERITE_HELMET, "armor"), new Piece(Items.NETHERITE_CHESTPLATE, "armor"), new Piece(Items.NETHERITE_LEGGINGS, "armor"),
                new Piece(Items.NETHERITE_BOOTS, "armor"), new Piece(Items.NETHERITE_SWORD, "weapons"), new Piece(Items.NETHERITE_SWORD, "weapons"),
                new Piece(Items.NETHERITE_AXE, "weapons"), new Piece(Items.NETHERITE_PICKAXE, "tools"));
        Piece piece = pieces.get(random.nextInt(pieces.size()));
        ItemStack out = new ItemStack(piece.item);
        ItemStack done = out;
        int on = 0;
        // Legendary ones first. Where fewer than three fit together, S Class ones fill up the rest.
        for (Tier tier : List.of(Tier.LEGENDARY, Tier.S_CLASS, Tier.EPIC)) {
            List<SpellEnchant> fitting = new ArrayList<>(SpellEnchant.ofTier(tier).stream().filter(e -> e.gear().fits(out)).toList());
            while (on < 3 && !fitting.isEmpty()) {
                SpellEnchant next = fitting.remove(random.nextInt(fitting.size()));
                if (GearEnchants.level(done, next.id().getPath()) > 0) {
                    continue;
                }
                GearEnchants.Check check = GearEnchants.check(player.registryAccess(), done, book(next, tier), tier, NO_LIMITS);
                if (check.ok()) {
                    done = check.result();
                    on++;
                }
            }
        }
        done.set(ModComponents.STAR_NAME.get(), new StarName(WishNames.make(piece.pool, random), 0xFFC64A, 0x7FF0FF));
        return done;
    }

    /** Every Spellbrew enchant on it goes up one tier, and never comes out with a lower level than that tier starts at. */
    private static void ascend(ItemStack stack) {
        Map<ResourceLocation, Tier> tiers = new HashMap<>(stack.getOrDefault(ModComponents.TIERS.get(), Map.of()));
        for (GearEnchants.Applied on : GearEnchants.on(stack)) {
            Tier next = on.tier();
            if (next.ordinal() < on.enchant().cap().ordinal()) {
                next = Tier.values()[next.ordinal() + 1];
                int level = Math.max(on.level(), on.enchant().highestLevel(next));
                EnchantmentHelper.updateEnchantments(stack, enchants -> enchants.set(on.holder(), level));
            }
            tiers.put(on.enchant().id(), next);
        }
        stack.set(ModComponents.TIERS.get(), Map.copyOf(tiers));
    }

    private static void shards(ServerPlayer player, Map<Tier, ? extends java.util.function.Supplier<? extends Item>> kinds, int count, RandomSource random) {
        List<Tier> tiers = new ArrayList<>(kinds.keySet());
        Map<Tier, Integer> split = new EnumMap<>(Tier.class);
        for (int i = 0; i < count; i++) {
            split.merge(tiers.get(random.nextInt(tiers.size())), 1, Integer::sum);
        }
        split.forEach((tier, many) -> {
            ItemStack stack = new ItemStack(kinds.get(tier).get(), many);
            stack.set(ModComponents.SUCCESS.get(), ShardRoller.rollPercent(kinds == ModItems.ASCENSION_SHARDS ? ShardSettings.ascensionSuccess : ShardSettings.essenceSuccess, random));
            give(player, stack);
        });
    }

    /** Everything one potion needs. */
    private static ItemStack satchel(ServerPlayer player, RandomSource random) {
        List<RecipeHolder<BrewingRecipe>> recipes = new ArrayList<>(player.server.getRecipeManager().getAllRecipesFor(ModRecipes.BREWING.get()));
        ItemStack out = new ItemStack(ModItems.ALCHEMISTS_SATCHEL.get());
        if (recipes.isEmpty()) {
            return out;
        }
        BrewingRecipe recipe = recipes.get(random.nextInt(recipes.size())).value();
        List<ItemStack> parts = new ArrayList<>();
        for (Ingredient part : recipe.parts()) {
            ItemStack[] any = part.getItems();
            if (any.length > 0) {
                parts.add(any[random.nextInt(any.length)].copyWithCount(1));
            }
        }
        out.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(parts));
        out.set(ModComponents.BREWS.get(), recipe.result().getItem());
        return out;
    }

    private static int shine(ItemStack stack) {
        return stack.getRarity().ordinal() * 4 + (stack.isEnchanted() || stack.has(DataComponents.STORED_ENCHANTMENTS) ? 3 : 0) + (stack.is(Tags.Items.GEMS_DIAMOND) || stack.is(Tags.Items.INGOTS_NETHERITE) ? 5 : 0);
    }

    private static boolean isTreasure(ItemStack stack) {
        return stack.getRarity() != Rarity.COMMON || stack.isEnchanted() || stack.has(DataComponents.STORED_ENCHANTMENTS) || stack.is(Tags.Items.GEMS)
                || stack.is(Tags.Items.INGOTS_NETHERITE) || stack.is(Tags.Items.STORAGE_BLOCKS) || stack.getMaxStackSize() == 1 && stack.getMaxDamage() > 500;
    }

    /** A chest with one thing in every slot, from the chests of every mod there is. Each mod has the same chance. */
    private static ItemStack hoard(ServerPlayer player, RandomSource random) {
        ServerLevel level = player.serverLevel();
        Map<String, List<ResourceLocation>> chests = new TreeMap<>();
        for (ResourceLocation id : player.server.reloadableRegistries().getKeys(Registries.LOOT_TABLE)) {
            if (id.getPath().startsWith("chests/")) {
                chests.computeIfAbsent(id.getNamespace(), n -> new ArrayList<>()).add(id);
            }
        }
        List<String> mods = new ArrayList<>(chests.keySet());
        List<ItemStack> found = new ArrayList<>();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player).withLuck(5).create(LootContextParamSets.CHEST);
        for (int i = 0; i < HOARD_TRIES && found.size() < HOARD && !mods.isEmpty(); i++) {
            List<ResourceLocation> tables = chests.get(mods.get(random.nextInt(mods.size())));
            LootTable table = player.server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, tables.get(random.nextInt(tables.size()))));
            List<ItemStack> loot = new ArrayList<>(table.getRandomItems(params));
            Collections.shuffle(loot, new java.util.Random(random.nextLong()));
            // Only treasure, as long as there is enough of it.
            boolean picky = i < HOARD_TRIES * 3 / 4;
            loot.stream().filter(s -> !s.isEmpty() && s.getItem().canFitInsideContainerItems(s) && (!picky || isTreasure(s))).max(Comparator.comparingInt(Granting::shine)).ifPresent(found::add);
        }
        ItemStack out = new ItemStack(Items.CHEST);
        out.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(found));
        out.set(DataComponents.CUSTOM_NAME, Component.translatable("item.codex_spellbrew.dragons_hoard").withStyle(s -> s.withColor(0xFFC64A).withItalic(false)));
        out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        out.set(DataComponents.MAX_STACK_SIZE, 1);
        return out;
    }

    /** The title comes as a file of Title Scrolls' own, so its owner can change it. */
    private static void favor(ServerPlayer player) {
        Path file = FMLPaths.CONFIGDIR.get().resolve("titlescrolls").resolve("titles").resolve(TITLE + ".json");
        CommandSourceStack quiet = player.server.createCommandSourceStack().withSuppressedOutput().withSource(CommandSource.NULL);
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, """
                        {
                          "display": "&bDragon's Favor",
                          "rarity": "legendary",
                          "flavor_text": "Aurelios remembers."
                        }
                        """);
                player.server.getCommands().performPrefixedCommand(quiet, "titlescroll reload");
            }
        } catch (IOException e) {
            CodexSpellbrew.LOGGER.warn("Couldn't write the title {}", TITLE, e);
        }
        player.server.getCommands().performPrefixedCommand(quiet, "titlescroll give " + player.getGameProfile().getName() + " " + TITLE);
    }

    private Granting() {
    }
}
