package com.tac5studios.codexspellbrew.drop;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.config.BookSettings;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

/** The very rare God book in a chest, only in the places listed in books.toml. */
public class ChestGodBookModifier extends LootModifier {
    public static final MapCodec<ChestGodBookModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            codecStart(inst).apply(inst, ChestGodBookModifier::new));

    public ChestGodBookModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(@NotNull ObjectArrayList<ItemStack> loot, @NotNull LootContext context) {
        if (!BookSettings.godChests.contains(context.getQueriedLootTableId().toString()) || context.getRandom().nextInt(100) >= BookSettings.godChestChance) {
            return loot;
        }
        BookData data = BookData.rollAny(Tier.GOD, context.getRandom());
        if (data != null) {
            ItemStack book = new ItemStack(ModItems.BOOKS.get(Tier.GOD).get());
            book.set(ModComponents.BOOK.get(), data);
            loot.add(book);
        }
        return loot;
    }

    @Override
    public @NotNull MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
