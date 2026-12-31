package com.tac5studios.codexspellbrew.herb;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/** Plants an herb. Has a name of its own instead of the plant's. */
public class SeedItem extends BlockItem {
    public SeedItem(Block block, Properties properties) {
        super(block, properties);
    }
}
