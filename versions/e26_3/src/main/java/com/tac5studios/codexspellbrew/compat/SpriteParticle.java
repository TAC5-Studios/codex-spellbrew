package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.jetbrains.annotations.NotNull;

/** A small picture that always faces the camera. */
@SuppressWarnings("deprecation")
public abstract class SpriteParticle extends SingleQuadParticle {
    private static final Layer GLOW = new Layer(true, TextureAtlas.LOCATION_PARTICLES, Pipes.GLOW_PARTICLE, Pipes.GLOW_SORTED);

    protected SpriteParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z, sprites.first());
    }

    protected void pickSprite(SpriteSet sprites) {
        setSprite(sprites.get(random));
    }

    /** Whether it adds light instead of covering what is behind it. */
    protected boolean glows() {
        return false;
    }

    @Override
    protected final @NotNull Layer getLayer() {
        return glows() ? GLOW : Layer.TRANSLUCENT;
    }
}
