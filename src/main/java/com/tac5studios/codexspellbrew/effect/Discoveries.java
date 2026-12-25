package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.grimoire.MissingPageItem;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.herb.HerbBlock;
import com.tac5studios.codexspellbrew.item.ArcanePotionItem;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/** What each player has brewed and which herbs they found in the wild. Stays with the player through death. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Discoveries {
    private static final String KEY = "codex_spellbrew.discoveries";
    private static final String POTIONS = "potions";
    private static final String HERBS = "herbs";
    private static final String ENCHANTS = "enchants";
    private static final String READ = "read";
    private static final String PAGES = "pages";
    private static final String FRESH = "fresh";
    private static final String GUIDE = "guide";
    private static final List<String> FIRST_PAGES = List.of("block:arcane_table", "block:arcane_anvil", "block:arcane_cauldron");
    private static final int LOOK_EVERY = 20;

    private static List<String> known(Player player, String kind) {
        ListTag list = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY).getList(kind, Tag.TAG_STRING);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
        return out;
    }

    /** False when it was known already. */
    private static boolean learn(Player player, String kind, String id) {
        if (id.isEmpty() || known(player, kind).contains(id)) {
            return false;
        }
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag all = kept.getCompound(KEY);
        ListTag list = all.getList(kind, Tag.TAG_STRING);
        list.add(StringTag.valueOf(id));
        all.put(kind, list);
        kept.put(KEY, all);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        return true;
    }

    /** True once this player has opened a Grimoire: that is what makes the Arcane blocks craftable. */
    public static boolean hasRead(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY).getBoolean(READ);
    }

    /** True the first time. */
    public static boolean read(Player player) {
        if (hasRead(player)) {
            return false;
        }
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag all = kept.getCompound(KEY);
        all.putBoolean(READ, true);
        kept.put(KEY, all);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        FIRST_PAGES.forEach(page -> learn(player, FRESH, page));
        return true;
    }

    /** True once per player: whether they still have to get their guide book. */
    public static boolean firstGuide(Player player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag all = kept.getCompound(KEY);
        if (all.getBoolean(GUIDE)) {
            return false;
        }
        all.putBoolean(GUIDE, true);
        kept.put(KEY, all);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        return true;
    }

    /** Pages that have filled in but were never looked at. */
    public static List<String> fresh(Player player) {
        return known(player, FRESH);
    }

    public static void seen(Player player, String page) {
        CompoundTag all = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
        all.getList(FRESH, Tag.TAG_STRING).removeIf(tag -> tag.getAsString().equals(page));
    }

    /** Enchants whose book this player has held. */
    public static List<String> enchants(Player player) {
        return known(player, ENCHANTS);
    }

    /** A page writes itself for every new enchant book a player carries. */
    @SubscribeEvent
    public void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % LOOK_EVERY != 0) {
            return;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            BookData book = player.getInventory().getItem(i).get(ModComponents.BOOK.get());
            SpellEnchant enchant = book == null ? null : SpellEnchant.byId(book.enchant());
            if (enchant != null && learn(player, ENCHANTS, enchant.id().getPath())) {
                learn(player, FRESH, "enchant:" + enchant.id().getPath());
                tell(player, enchant.name().withStyle(s -> s.withColor(enchant.start().color())));
            }
        }
    }

    private static void tell(Player player, Component page) {
        if (hasRead(player)) {
            player.displayClientMessage(Component.translatable("message.codex_spellbrew.new_page", page).withStyle(ChatFormatting.AQUA), true);
            player.level().playSound(null, player.blockPosition(), ModSounds.GRIMOIRE_WRITE.get(), SoundSource.PLAYERS, 0.7F, 1);
        }
    }

    /** Potion ids: the item for Arcane Cauldron potions, the potion itself for the brewing stand's. */
    public static List<String> potions(Player player) {
        return known(player, POTIONS);
    }

    public static List<String> herbs(Player player) {
        return known(player, HERBS);
    }

    public static String idOf(ItemStack potion) {
        if (potion.getItem() instanceof ArcanePotionItem) {
            return BuiltInRegistries.ITEM.getKey(potion.getItem()).toString();
        }
        PotionContents contents = potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        return contents.hasEffects() ? contents.potion().flatMap(Holder::unwrapKey).map(key -> key.location().toString()).orElse("") : "";
    }

    private static List<String> unknownEnchants(Player player) {
        List<String> known = known(player, ENCHANTS);
        return SpellEnchant.all().stream().filter(SpellEnchant::isOn).map(enchant -> enchant.id().getPath()).filter(id -> !known.contains(id)).toList();
    }

    private static List<ArcanePotion> unknownPotions(Player player) {
        if (!Features.customPotions) {
            return List.of();
        }
        List<String> known = known(player, POTIONS);
        return Arrays.stream(ArcanePotion.values()).filter(potion -> !known.contains(idOf(new ItemStack(ModItems.POTIONS.get(potion).get())))).toList();
    }

    static boolean knowsEveryPotion(Player player) {
        return Features.customPotions && unknownPotions(player).isEmpty();
    }

    /** Whether the Grimoire still has a page for this player to find. */
    public static boolean somethingLeft(Player player) {
        return !unknownEnchants(player).isEmpty() || !unknownPotions(player).isEmpty();
    }

    /** Fills in one page at random, recipes first. */
    public static void reveal(Player player) {
        List<ArcanePotion> potions = unknownPotions(player);
        if (!potions.isEmpty()) {
            brewed(player, new ItemStack(ModItems.POTIONS.get(potions.get(player.getRandom().nextInt(potions.size()))).get()));
            return;
        }
        List<String> enchants = unknownEnchants(player);
        if (!enchants.isEmpty()) {
            String id = enchants.get(player.getRandom().nextInt(enchants.size()));
            learn(player, ENCHANTS, id);
            learn(player, FRESH, "enchant:" + id);
        }
    }

    /** False when it was known already. */
    public static boolean brewed(Player player, ItemStack potion) {
        if (!learn(player, POTIONS, idOf(potion))) {
            return false;
        }
        if (potion.getItem() instanceof ArcanePotionItem) {
            learn(player, FRESH, "potion:" + idOf(potion));
            tell(player, potion.getHoverName());
            Milestones.check(player);
        }
        return true;
    }

    /** The Missing Pages this player has put back. */
    public static List<Integer> pages(Player player) {
        return known(player, PAGES).stream().map(Integer::valueOf).toList();
    }

    /** Puts a page back; false when it is there already. With the last one, all of them are new again: now they can be read. */
    public static boolean returned(Player player, int page) {
        if (!learn(player, PAGES, String.valueOf(page))) {
            return false;
        }
        learn(player, FRESH, "page:" + page);
        if (pages(player).size() >= MissingPageItem.PAGES) {
            IntStream.rangeClosed(1, MissingPageItem.PAGES).forEach(one -> learn(player, FRESH, "page:" + one));
        }
        Milestones.check(player);
        return true;
    }

    public static void found(Player player, Herb herb) {
        learn(player, HERBS, herb.id());
    }

    @SubscribeEvent
    public void onBrewed(PlayerBrewedPotionEvent event) {
        brewed(event.getEntity(), event.getStack());
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        BlockState state = event.getState();
        if (state.getBlock() instanceof HerbBlock block && state.getValue(HerbBlock.WILD) && !event.getPlayer().level().isClientSide()) {
            block.herb().ifPresent(herb -> found(event.getPlayer(), herb));
        }
    }
}
