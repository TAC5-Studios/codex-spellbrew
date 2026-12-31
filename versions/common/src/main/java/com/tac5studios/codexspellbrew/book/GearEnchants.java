package com.tac5studios.codexspellbrew.book;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Spellbrew enchants on gear: reading them, checking whether a book can go on, and putting it on. */
public final class GearEnchants {
    /** God enchants never go on Crystal Tools gear. */
    private static final String CRYSTAL_TOOLS = "crystal_tools";

    public record Applied(SpellEnchant enchant, Holder<Enchantment> holder, int level, Tier tier) {
    }

    /** Either the finished gear, or the reason the book can't go on it. */
    public record Check(ItemStack result, Component problem) {
        public boolean ok() {
            return problem == null;
        }

        private static Check no(String key, Object... args) {
            return new Check(ItemStack.EMPTY, Component.translatable("arcane_anvil.codex_spellbrew." + key, args));
        }
    }

    private GearEnchants() {
    }

    public static List<Applied> on(ItemStack stack) {
        List<Applied> out = new ArrayList<>();
        Map<ResourceLocation, Tier> tiers = stack.getOrDefault(ModComponents.TIERS.get(), Map.of());
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
            SpellEnchant enchant = of(entry.getKey());
            if (enchant != null) {
                Tier tier = tiers.get(enchant.id());
                out.add(new Applied(enchant, entry.getKey(), entry.getIntValue(), tier != null ? tier : lowestTier(enchant, entry.getIntValue())));
            }
        }
        return out;
    }

    /** The level of one Spellbrew enchant on an item, 0 when it isn't there. */
    public static int level(ItemStack stack, String enchant) {
        for (Applied applied : stack.isEnchanted() ? on(stack) : List.<Applied>of()) {
            if (applied.enchant().id().getPath().equals(enchant)) {
                return applied.level();
            }
        }
        return 0;
    }

    /** The Spellbrew enchant behind an enchantment, or null for everyone else's. */
    public static SpellEnchant of(Holder<Enchantment> holder) {
        return holder.unwrapKey().map(key -> SpellEnchant.byId(key.location())).orElse(null);
    }

    // Enchants put on by other means carry no tier; the lowest one that allows the level is used.
    private static Tier lowestTier(SpellEnchant enchant, int level) {
        for (Tier tier : Tier.values()) {
            if (enchant.hasTier(tier) && enchant.highestLevel(tier) >= level) {
                return tier;
            }
        }
        return enchant.cap();
    }

    /** limits: how many enchants of each tier one item can hold, by tier order; 0 = no limit. */
    public static Check check(HolderLookup.Provider registries, ItemStack gear, ItemStack book, Tier bookTier, int[] limits) {
        BookData data = book.get(ModComponents.BOOK.get());
        SpellEnchant enchant = data == null ? null : SpellEnchant.byId(data.enchant());
        if (enchant == null) {
            return Check.no("blank_book");
        }
        Optional<Holder.Reference<Enchantment>> found = registries.lookupOrThrow(Registries.ENCHANTMENT)
                .get(ResourceKey.create(Registries.ENCHANTMENT, enchant.id()));
        if (found.isEmpty()) {
            return Check.no("blank_book");
        }
        Holder<Enchantment> holder = found.get();
        if (gear.getCount() != 1 || !enchant.gear().fits(gear)) {
            return Check.no("no_fit");
        }
        if (bookTier == Tier.GOD && BuiltInRegistries.ITEM.getKey(gear.getItem()).getNamespace().equals(CRYSTAL_TOOLS)) {
            return Check.no("no_fit");
        }
        int sameTier = 0;
        for (Applied applied : on(gear)) {
            if (applied.enchant() == enchant) {
                boolean better = data.level() > applied.level()
                        || data.level() == applied.level() && bookTier.ordinal() > applied.tier().ordinal();
                if (!better) {
                    return Check.no("already_on");
                }
            } else if (applied.tier() == bookTier) {
                sameTier++;
            }
        }
        for (Holder<Enchantment> other : EnchantmentHelper.getEnchantmentsForCrafting(gear).keySet()) {
            if (!other.equals(holder) && !Enchantment.areCompatible(holder, other)) {
                return Check.no("conflict", other.value().description());
            }
        }
        int limit = limits[bookTier.ordinal()];
        if (limit > 0 && sameTier >= limit) {
            return Check.no("tier_full", limit, Component.translatable("tier.codex_spellbrew." + bookTier.id()));
        }
        ItemStack result = gear.copy();
        EnchantmentHelper.updateEnchantments(result, enchants -> enchants.set(holder, data.level()));
        Map<ResourceLocation, Tier> tiers = new HashMap<>(result.getOrDefault(ModComponents.TIERS.get(), Map.of()));
        tiers.put(enchant.id(), bookTier);
        result.set(ModComponents.TIERS.get(), Map.copyOf(tiers));
        if (enchant.id().getPath().equals("ouroboros") && result.isDamageableItem()) {
            result.set(DataComponents.MAX_DAMAGE, (int) Math.max(1, result.getMaxDamage() * SpellNumbers.get("ouroboros.durability")));
        }
        return new Check(result, null);
    }

    /** Drops stored tiers whose enchant is no longer on the item. */
    public static void pruneTiers(ItemStack stack) {
        Map<ResourceLocation, Tier> tiers = stack.get(ModComponents.TIERS.get());
        if (tiers == null) {
            return;
        }
        Map<ResourceLocation, Tier> kept = new HashMap<>();
        for (Applied applied : on(stack)) {
            kept.put(applied.enchant().id(), applied.tier());
        }
        if (kept.isEmpty()) {
            stack.remove(ModComponents.TIERS.get());
        } else {
            stack.set(ModComponents.TIERS.get(), Map.copyOf(kept));
        }
    }
}
