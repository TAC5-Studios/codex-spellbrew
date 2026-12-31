package com.tac5studios.codexspellbrew.compat;

import net.minecraft.world.entity.Entity;

/** What an entity's drawing state was taken from. The game forgets it, and most of what we draw on a body depends on it. */
@SuppressWarnings("unused") // called through the mixin that puts it on the game's own states
public interface Seen {
    Entity spellbrew$entity();

    float spellbrew$partialTick();

    void spellbrew$see(Entity entity, float partialTick);

    static Entity in(Object state) {
        return ((Seen) state).spellbrew$entity();
    }
}
