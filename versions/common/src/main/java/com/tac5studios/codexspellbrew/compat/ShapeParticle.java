package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** An effect that draws its own shape out of particle sprites. */
public abstract class ShapeParticle extends TextureSheetParticle {
    protected ShapeParticle(ClientLevel level, double x, double y, double z, @Nullable SpriteSet sprites) {
        super(level, x, y, z);
        hasPhysics = false;
        if (sprites != null) {
            pickSprite(sprites);
        }
    }

    /** Whether it adds light instead of covering what is behind it. */
    protected boolean glows() {
        return false;
    }

    /** How far it is seen. */
    protected abstract AABB reach();

    protected abstract void draw(VertexConsumer buffer, Camera camera, Vec3 eye, float partialTick);

    /** As what a particle type makes. */
    public Particle asParticle() {
        return this;
    }

    public void show() {
        Minecraft.getInstance().particleEngine.add(this);
    }

    @Override
    public final void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTick) {
        draw(buffer, camera, camera.getPosition(), partialTick);
    }

    @Override
    public final @NotNull AABB getRenderBoundingBox(float partialTick) {
        return reach();
    }

    @Override
    public final @NotNull ParticleRenderType getRenderType() {
        return glows() ? Looks.NOW.glow() : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
