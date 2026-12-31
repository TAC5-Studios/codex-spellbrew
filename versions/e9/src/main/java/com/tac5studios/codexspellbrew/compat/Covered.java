package com.tac5studios.codexspellbrew.compat;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** The cover of our own books on a lectern, or null for any other book. */
public interface Covered {
    @Nullable ResourceLocation spellbrew$cover();

    void spellbrew$cover(@Nullable ResourceLocation cover);
}
