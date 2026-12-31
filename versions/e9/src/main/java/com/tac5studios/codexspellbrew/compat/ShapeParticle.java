package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** An effect that draws its own shape out of particle sprites. The game's own particles can only be flat squares, so {@link Shapes} keeps these. */
public abstract class ShapeParticle {
    protected final ClientLevel level;
    protected final RandomSource random = RandomSource.create();
    protected double xo;
    protected double yo;
    protected double zo;
    protected double x;
    protected double y;
    protected double z;
    protected float rCol = 1;
    protected float gCol = 1;
    protected float bCol = 1;
    protected int age;
    protected int lifetime;
    private final TextureAtlasSprite sprite;
    private boolean gone;

    protected ShapeParticle(ClientLevel level, double x, double y, double z, @Nullable SpriteSet sprites) {
        this.level = level;
        setPos(x, y, z);
        xo = x;
        yo = y;
        zo = z;
        sprite = sprites == null ? null : sprites.get(random);
    }

    public abstract void tick();

    /** Whether it adds light instead of covering what is behind it. */
    protected boolean glows() {
        return false;
    }

    /** How far it is seen. */
    protected abstract AABB reach();

    protected abstract void draw(VertexConsumer buffer, Camera camera, Vec3 eye, float partialTick);

    public void setPos(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void setColor(float red, float green, float blue) {
        rCol = red;
        gCol = green;
        bCol = blue;
    }

    public void remove() {
        gone = true;
    }

    public boolean isAlive() {
        return !gone;
    }

    protected float getU0() {
        return sprite.getU0();
    }

    protected float getU1() {
        return sprite.getU1();
    }

    protected float getV0() {
        return sprite.getV0();
    }

    protected float getV1() {
        return sprite.getV1();
    }

    /** As what a particle type makes: nothing the game would have to keep. */
    public @Nullable Particle asParticle() {
        show();
        return null;
    }

    public void show() {
        Shapes.add(this);
    }
}
