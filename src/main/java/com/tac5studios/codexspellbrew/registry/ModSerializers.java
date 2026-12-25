package com.tac5studios.codexspellbrew.registry;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.drop.ChestGodBookModifier;
import com.tac5studios.codexspellbrew.drop.ChestShardModifier;
import com.tac5studios.codexspellbrew.drop.PaperDrops;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModSerializers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, CodexSpellbrew.MOD_ID);
    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, CodexSpellbrew.MOD_ID);

    @SuppressWarnings("unused") // only registered
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ChestShardModifier>> CHEST_SHARDS =
            LOOT_MODIFIERS.register("chest_shards", () -> ChestShardModifier.CODEC);
    @SuppressWarnings("unused") // only registered
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ChestGodBookModifier>> CHEST_GOD_BOOKS =
            LOOT_MODIFIERS.register("chest_god_books", () -> ChestGodBookModifier.CODEC);
    @SuppressWarnings("unused") // only registered
    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<PaperDrops.Chests>> CHEST_PAPERS =
            LOOT_MODIFIERS.register("chest_papers", () -> PaperDrops.Chests.CODEC);
    public static final DeferredHolder<MapCodec<? extends ICondition>, MapCodec<FeatureCondition>> FEATURE =
            CONDITIONS.register("feature", () -> FeatureCondition.CODEC);

    private ModSerializers() {
    }
}
