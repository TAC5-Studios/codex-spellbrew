package com.tac5studios.codexspellbrew.drop;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.config.Features;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/** Gives every loot chest table (chests/...) a chance to hold a shard. */
public class ChestShardModifier extends LootModifier {
    public static final MapCodec<ChestShardModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            codecStart(inst).apply(inst, ChestShardModifier::new));

    public ChestShardModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(@NotNull ObjectArrayList<ItemStack> loot, @NotNull LootContext context) {
        if (!Features.chestLoot) {
            return loot;
        }
        if (!context.getQueriedLootTableId().getPath().startsWith("chests/")) {
            return loot;
        }
        ItemStack shard = ShardRoller.rollChest(context.getRandom());
        if (!shard.isEmpty()) {
            loot.add(shard);
        }
        return loot;
    }

    @Override
    public @NotNull MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
