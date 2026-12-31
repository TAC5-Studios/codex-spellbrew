package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** The shared tags NeoForge is moving to another class during 26.3. */
public final class CommonTags {
    public static final class Blocks {
        public static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, id("ores"));
        public static final TagKey<Block> BOOKSHELVES = TagKey.create(Registries.BLOCK, id("bookshelves"));
        public static final TagKey<Block> END_STONES = TagKey.create(Registries.BLOCK, id("end_stones"));
        public static final TagKey<Block> STRIPPED_LOGS = TagKey.create(Registries.BLOCK, id("stripped_logs"));
        public static final TagKey<Block> STRIPPED_WOODS = TagKey.create(Registries.BLOCK, id("stripped_woods"));

        private Blocks() {
        }
    }

    public static final class Items {
        public static final TagKey<Item> STORAGE_BLOCKS = TagKey.create(Registries.ITEM, id("storage_blocks"));

        private Items() {
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("c", path);
    }

    private CommonTags() {
    }
}
