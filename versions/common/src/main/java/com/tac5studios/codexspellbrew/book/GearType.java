package com.tac5studios.codexspellbrew.book;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * What an enchant fits on. Gear counts when it is in the type's item tag (codex_spellbrew:fits/...) or when its
 * class says so, which picks up most modded gear without any setup.
 */
public enum GearType {
    BLADES(stack -> stack.is(ItemTags.SWORDS)),
    MELEE(stack -> stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.getItem() instanceof MaceItem || stack.getItem() instanceof TridentItem),
    WEAPONS(stack -> MELEE.byKind.test(stack) || stack.getItem() instanceof ProjectileWeaponItem),
    SWORDS_AND_MACES(stack -> stack.is(ItemTags.SWORDS) || stack.getItem() instanceof MaceItem),
    WEAPONS_AND_TOOLS(stack -> WEAPONS.byKind.test(stack) || tool(stack)),
    ARMOR_AND_SHIELDS(stack -> armor(stack) || stack.getItem() instanceof ShieldItem),
    HELMETS(stack -> stack.is(ItemTags.HEAD_ARMOR)),
    CHESTPLATES(stack -> stack.is(ItemTags.CHEST_ARMOR)),
    LEGGINGS(stack -> stack.is(ItemTags.LEG_ARMOR)),
    BOOTS(stack -> stack.is(ItemTags.FOOT_ARMOR)),
    AXES(stack -> stack.is(ItemTags.AXES)),
    TRIDENTS(stack -> stack.getItem() instanceof TridentItem),
    BOWS(stack -> stack.getItem() instanceof BowItem),
    SHIELDS(stack -> stack.getItem() instanceof ShieldItem),
    SWORDS(stack -> stack.is(ItemTags.SWORDS)),
    SWORDS_AND_AXES(stack -> stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)),
    MACES(stack -> stack.getItem() instanceof MaceItem),
    CROSSBOWS(stack -> stack.getItem() instanceof CrossbowItem),
    BOWS_AND_CROSSBOWS(stack -> stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem),
    ARMOR(GearType::armor),
    PICKAXES(stack -> stack.is(ItemTags.PICKAXES)),
    HOES(stack -> stack.is(ItemTags.HOES)),
    FISHING_RODS(stack -> stack.getItem() instanceof FishingRodItem),
    ANY(stack -> WEAPONS_AND_TOOLS.byKind.test(stack) || ARMOR_AND_SHIELDS.byKind.test(stack) || stack.getItem() instanceof FishingRodItem);

    private final TagKey<Item> tag = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "fits/" + name().toLowerCase(Locale.ROOT)));
    private final Predicate<ItemStack> byKind;

    GearType(Predicate<ItemStack> byKind) {
        this.byKind = byKind;
    }

    public boolean fits(ItemStack stack) {
        return stack.is(tag) || byKind.test(stack);
    }

    /** True for anything at least one enchant could go on. */
    public static boolean isGear(ItemStack stack) {
        return ANY.fits(stack) || WEAPONS_AND_TOOLS.fits(stack) || ARMOR_AND_SHIELDS.fits(stack) || BLADES.fits(stack)
                || TRIDENTS.fits(stack) || BOWS.fits(stack);
    }

    private static boolean armor(ItemStack stack) {
        return stack.is(ItemTags.HEAD_ARMOR) || stack.is(ItemTags.CHEST_ARMOR) || stack.is(ItemTags.LEG_ARMOR) || stack.is(ItemTags.FOOT_ARMOR);
    }

    private static boolean tool(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
    }
}
