package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import org.jetbrains.annotations.NotNull;

/** A small picture that always faces the camera. */
public abstract class SpriteParticle extends TextureSheetParticle {
    @SuppressWarnings("unused") // later versions want a sprite right away
    protected SpriteParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
    }

    /** Whether it adds light instead of covering what is behind it. */
    protected boolean glows() {
        return false;
    }

    @Override
    public final @NotNull ParticleRenderType getRenderType() {
        return glows() ? Looks.NOW.glow() : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
