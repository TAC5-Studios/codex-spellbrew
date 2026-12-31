package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** Since 1.21.2 everything has to know its own name before it is made. */
public final class Ids {
    public static ResourceLocation of(String path) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, path);
    }

    public static Item.Properties item(String path) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, of(path)));
    }

    public static ResourceKey<EntityType<?>> entity(String path) {
        return ResourceKey.create(Registries.ENTITY_TYPE, of(path));
    }

    private Ids() {
    }
}
