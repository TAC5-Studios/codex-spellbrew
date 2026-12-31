package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.compat.Seen;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Remembers whose state it is. */
@SuppressWarnings("unused") // mixin
@Mixin(EntityRenderState.class)
public class EntityRenderStateMixin implements Seen {
    @Unique
    private Entity spellbrew$from;
    @Unique
    private float spellbrew$part;

    @Override
    public Entity spellbrew$entity() {
        return spellbrew$from;
    }

    @Override
    public float spellbrew$partialTick() {
        return spellbrew$part;
    }

    @Override
    public void spellbrew$see(Entity entity, float partialTick) {
        spellbrew$from = entity;
        spellbrew$part = partialTick;
    }
}
