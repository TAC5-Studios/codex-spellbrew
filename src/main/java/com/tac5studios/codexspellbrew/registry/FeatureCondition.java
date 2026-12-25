package com.tac5studios.codexspellbrew.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.config.Features;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.NotNull;

/** Recipe condition that follows a features.toml switch. */
public record FeatureCondition(String feature) implements ICondition {
    public static final MapCodec<FeatureCondition> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.STRING.fieldOf("feature").forGetter(FeatureCondition::feature)
    ).apply(inst, FeatureCondition::new));

    @Override
    public boolean test(@NotNull IContext context) {
        return Features.byName(feature);
    }

    @Override
    public @NotNull MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
