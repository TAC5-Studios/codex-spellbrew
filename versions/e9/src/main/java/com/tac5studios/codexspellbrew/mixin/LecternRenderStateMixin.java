package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.compat.Covered;
import net.minecraft.client.renderer.blockentity.state.LecternRenderState;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Remembers the cover of the book. */
@SuppressWarnings("unused") // mixin
@Mixin(LecternRenderState.class)
public class LecternRenderStateMixin implements Covered {
    @Unique
    private ResourceLocation spellbrew$sheet;

    @Override
    public ResourceLocation spellbrew$cover() {
        return spellbrew$sheet;
    }

    @Override
    public void spellbrew$cover(ResourceLocation cover) {
        spellbrew$sheet = cover;
    }
}
