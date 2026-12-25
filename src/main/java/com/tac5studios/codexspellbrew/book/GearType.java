package com.tac5studios.codexspellbrew.book;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * What an enchant fits on. Gear counts when it is in the type's item tag (codex_spellbrew:fits/...) or when its
 * class says so, which picks up most modded gear without any setup.
 */
public enum GearType {
    BLADES(item -> item instanceof SwordItem),
    MELEE(item -> item instanceof SwordItem || item instanceof AxeItem || item instanceof MaceItem || item instanceof TridentItem),
    WEAPONS(item -> MELEE.byClass.test(item) || item instanceof ProjectileWeaponItem),
    SWORDS_AND_MACES(item -> item instanceof SwordItem || item instanceof MaceItem),
    WEAPONS_AND_TOOLS(item -> WEAPONS.byClass.test(item) || item instanceof TieredItem),
    ARMOR_AND_SHIELDS(item -> item instanceof ArmorItem || item instanceof ShieldItem),
    HELMETS(item -> armor(item, EquipmentSlot.HEAD)),
    CHESTPLATES(item -> armor(item, EquipmentSlot.CHEST)),
    LEGGINGS(item -> armor(item, EquipmentSlot.LEGS)),
    BOOTS(item -> armor(item, EquipmentSlot.FEET)),
    AXES(item -> item instanceof AxeItem),
    TRIDENTS(item -> item instanceof TridentItem),
    BOWS(item -> item instanceof BowItem),
    SHIELDS(item -> item instanceof ShieldItem),
    SWORDS(item -> item instanceof SwordItem),
    SWORDS_AND_AXES(item -> item instanceof SwordItem || item instanceof AxeItem),
    MACES(item -> item instanceof MaceItem),
    CROSSBOWS(item -> item instanceof CrossbowItem),
    BOWS_AND_CROSSBOWS(item -> item instanceof BowItem || item instanceof CrossbowItem),
    ARMOR(item -> item instanceof ArmorItem),
    PICKAXES(item -> item instanceof PickaxeItem),
    HOES(item -> item instanceof HoeItem),
    FISHING_RODS(item -> item instanceof FishingRodItem),
    ANY(item -> WEAPONS_AND_TOOLS.byClass.test(item) || ARMOR_AND_SHIELDS.byClass.test(item) || item instanceof FishingRodItem);

    private final TagKey<Item> tag = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "fits/" + name().toLowerCase(Locale.ROOT)));
    private final Predicate<Item> byClass;

    GearType(Predicate<Item> byClass) {
        this.byClass = byClass;
    }

    public boolean fits(ItemStack stack) {
        return stack.is(tag) || byClass.test(stack.getItem());
    }

    /** True for anything at least one enchant could go on. */
    public static boolean isGear(ItemStack stack) {
        return ANY.fits(stack) || WEAPONS_AND_TOOLS.fits(stack) || ARMOR_AND_SHIELDS.fits(stack) || BLADES.fits(stack)
                || TRIDENTS.fits(stack) || BOWS.fits(stack);
    }

    private static boolean armor(Item item, EquipmentSlot slot) {
        return item instanceof ArmorItem armor && armor.getEquipmentSlot() == slot;
    }
}
