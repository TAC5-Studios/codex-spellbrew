package com.tac5studios.codexspellbrew.registry;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.herb.HerbPatchFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<MapCodec<? extends Feature>> FEATURES = DeferredRegister.create(Registries.FEATURE_TYPE, CodexSpellbrew.MOD_ID);

    @SuppressWarnings("unused") // only registered
    public static final DeferredHolder<MapCodec<? extends Feature>, MapCodec<HerbPatchFeature>> HERB_PATCH = FEATURES.register("herb_patch", () -> HerbPatchFeature.CODEC);

    private ModFeatures() {
    }
}
