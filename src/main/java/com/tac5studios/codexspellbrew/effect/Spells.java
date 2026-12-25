package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Reads enchants the way they act right now: Essence Surge raises levels, Attunement raises chances. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Spells {
    private static final Map<UUID, Long> SURGING = new HashMap<>();

    /** The level an enchant acts at, 0 when it isn't there or is switched off. */
    public static int level(LivingEntity wielder, ItemStack stack, String enchant) {
        if (stack.isEmpty() || !stack.isEnchanted() || !SpellNumbers.on(enchant)) {
            return 0;
        }
        for (GearEnchants.Applied applied : GearEnchants.on(stack)) {
            if (applied.enchant().id().getPath().equals(enchant)) {
                return boosted(wielder, stack, applied);
            }
        }
        return 0;
    }

    static int boosted(LivingEntity wielder, ItemStack stack, GearEnchants.Applied applied) {
        SpellEnchant enchant = applied.enchant();
        int level = applied.level();
        if (enchant.id().getPath().equals("essence_surge") || applied.tier() == Tier.GOD || !surging(wielder) || GearEnchants.level(stack, "essence_surge") == 0) {
            return level;
        }
        // One level up, but never past what a Legendary book reaches.
        if (!enchant.hasTier(Tier.LEGENDARY) && enchant.start().ordinal() > Tier.LEGENDARY.ordinal()) {
            return level;
        }
        int most = enchant.highestLevel(enchant.hasTier(Tier.LEGENDARY) ? Tier.LEGENDARY : enchant.cap());
        return Math.max(level, Math.min(level + 1, most));
    }

    /** The tier an enchant on this item has, for its color. */
    static int color(ItemStack stack, String enchant) {
        for (GearEnchants.Applied applied : GearEnchants.on(stack)) {
            if (applied.enchant().id().getPath().equals(enchant)) {
                return applied.tier().color().getValue();
            }
        }
        return 0xFFFFFF;
    }

    /** Rolls a percent chance, with the item's Attunement added. */
    static boolean rolls(LivingEntity wielder, ItemStack stack, double percent) {
        int attuned = percent > 0 ? level(wielder, stack, "attunement") : 0;
        return wielder.getRandom().nextDouble() * 100 < percent + (attuned > 0 ? SpellNumbers.get("attunement.chance", attuned) : 0);
    }

    static void surge(LivingEntity wielder, int ticks) {
        SURGING.put(wielder.getUUID(), wielder.level().getGameTime() + ticks);
    }

    static boolean surging(LivingEntity wielder) {
        Long until = SURGING.get(wielder.getUUID());
        return until != null && wielder.level().getGameTime() < until;
    }

    static LivingEntity targetOf(Mob mob) {
        LivingEntity target = mob.getTarget();
        return target != null ? target : mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                ? mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : null;
    }

    static void clear() {
        SURGING.clear();
    }

    /** The weapon a shot came from, or null when there was none, as with arrows from a dispenser. */
    static @Nullable ItemStack firedFrom(Entity shot) {
        return shot.getWeaponItem();
    }

    private Spells() {
    }
}
