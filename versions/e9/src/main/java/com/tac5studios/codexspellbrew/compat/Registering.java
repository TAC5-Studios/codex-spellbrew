package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;

/** Registers blocks and their items the same way on every NeoForge build from 1.21.9 on. */
public final class Registering {
    public static <B extends Block> DeferredBlock<B> block(DeferredRegister.Blocks blocks, String name, Function<BlockBehaviour.Properties, ? extends B> maker, BlockBehaviour.Properties properties) {
        return blocks.register(name, id -> maker.apply(properties.setId(ResourceKey.create(Registries.BLOCK, id))));
    }

    public static DeferredItem<BlockItem> blockItem(DeferredRegister.Items items, DeferredBlock<?> block, Item.Properties properties) {
        return items.register(block.getId().getPath(), id -> new BlockItem(block.get(), properties.setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
    }

    public static DeferredItem<BlockItem> blockItem(DeferredRegister.Items items, DeferredBlock<?> block) {
        return blockItem(items, block, new Item.Properties());
    }

    private Registering() {
    }
}
