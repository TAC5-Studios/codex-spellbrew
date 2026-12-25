package com.tac5studios.codexspellbrew.table;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.item.BookItem;
import com.tac5studios.codexspellbrew.item.ShardItem;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What one shard would do to one book. */
public record BookUpgrade(Kind kind, ItemStack result, int chance, Component problem) {
    public enum Kind { INFUSE, TIER, LEVEL, NONE }

    public boolean ok() {
        return problem == null;
    }

    private static BookUpgrade no(String key, Object... args) {
        return new BookUpgrade(Kind.NONE, ItemStack.EMPTY, 0, Component.translatable("arcane_table.codex_spellbrew." + key, args));
    }

    /** Null until both the book and the shard are in. */
    public static BookUpgrade of(ItemStack book, ItemStack shard) {
        if (!(book.getItem() instanceof BookItem bookItem) || !(shard.getItem() instanceof ShardItem shardItem)) {
            return null;
        }
        BookData data = book.get(ModComponents.BOOK.get());
        SpellEnchant enchant = data == null ? null : SpellEnchant.byId(data.enchant());
        if (enchant == null) {
            return no("blank_book");
        }
        Tier tier = bookItem.tier();
        if (tier == Tier.GOD) {
            return no("god_book");
        }
        Integer success = shard.get(ModComponents.SUCCESS.get());
        int bonus = success == null ? 0 : success;
        return switch (shardItem.kind()) {
            case ESSENCE -> infuse(book, data, tier, shardItem.tier(), bonus);
            case ASCENSION -> ascend(book, data, enchant, tier, shardItem.tier(), bonus);
            case DIVINE -> no("divine_shard");
        };
    }

    private static BookUpgrade infuse(ItemStack book, BookData data, Tier tier, Tier shardTier, int bonus) {
        if (shardTier != tier) {
            return no("needs_essence", tier.displayName());
        }
        if (data.application() >= 100) {
            return no("chance_full");
        }
        ItemStack result = book.copy();
        result.set(ModComponents.BOOK.get(), new BookData(data.enchant(), data.level(), Math.min(100, data.application() + bonus), data.ascension(), data.attempts()));
        return new BookUpgrade(Kind.INFUSE, result, 100, null);
    }

    // Tier and level take turns: a tier's level is filled before the next tier opens. At the cap only levels are left.
    private static BookUpgrade ascend(ItemStack book, BookData data, SpellEnchant enchant, Tier tier, Tier shardTier, int bonus) {
        boolean level = data.level() < (tier == enchant.cap() ? enchant.maxLevel() : enchant.highestLevel(tier));
        if (!level && tier == enchant.cap()) {
            return no("fully_ascended");
        }
        Tier next = level ? tier : Tier.values()[tier.ordinal() + 1];
        if (shardTier != next) {
            return no("needs_ascension", next.displayName());
        }
        int chance = Math.min(100, data.ascension() + bonus);
        ItemStack result = level ? book.copy() : book.transmuteCopy(ModItems.BOOKS.get(next).get());
        if (level) {
            result.set(ModComponents.BOOK.get(), new BookData(data.enchant(), data.level() + 1, data.application(), data.ascension(), data.attempts()));
        }
        return new BookUpgrade(level ? Kind.LEVEL : Kind.TIER, result, chance, null);
    }
}
