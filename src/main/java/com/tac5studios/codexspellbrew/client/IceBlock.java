package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** Rimefang: ice shoots up around the target, holds for as long as it is frozen and shatters when it thaws or dies. */
final class IceBlock extends TextureSheetParticle {
    private static final float GROW_TICKS = 4;

    private final IceShape shape;
    private final float width;
    private final float height;
    private final LivingEntity target;

    IceBlock(ClientLevel level, SpriteSet sprites, double x, double y, double z, double width, double height, double ticks) {
        super(level, x, y, z);
        this.width = (float) width;
        this.height = (float) height;
        shape = new IceShape(width, height, random.nextLong());
        lifetime = Math.max(6, (int) ticks);
        hasPhysics = false;
        pickSprite(sprites);
        target = Bodies.at(level, x, y, z, height);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        boolean gone = target != null && !target.isAlive();
        if (age++ >= lifetime || gone) {
            shatter();
            remove();
        } else if (target != null) {
            setPos(target.getX(), target.getY(), target.getZ());
        }
    }

    private void shatter() {
        int pieces = Math.min(60, 22 + (int) (width * height * 14));
        for (int i = 0; i < pieces; i++) {
            double dx = (random.nextDouble() - 0.5) * 2;
            double dz = (random.nextDouble() - 0.5) * 2;
            level.addParticle(ModParticles.FROST_SHARD.get(), x + dx * width * 0.55, y + random.nextDouble() * height, z + dz * width * 0.55,
                    dx * 0.16, random.nextDouble() * 0.14, dz * 0.16);
        }
        level.playLocalSound(x, y + height / 2, z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.8F, 1.1F + random.nextFloat() * 0.2F, false);
    }

    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTick) {
        if (Bodies.insideOf(target, camera)) {
            return;
        }
        Vec3 feet = new Vec3(Mth.lerp(partialTick, xo, x), Mth.lerp(partialTick, yo, y), Mth.lerp(partialTick, zo, z)).subtract(camera.getPosition());
        Vec3 eye = feet.scale(-1);
        for (IceShape.Face face : shape.faces(Math.min(1, (age + partialTick) / GROW_TICKS))) {
            if (face.faces(eye)) {
                corner(buffer, feet.add(face.a()), getU0(), getV1(), face);
                corner(buffer, feet.add(face.b()), getU1(), getV1(), face);
                corner(buffer, feet.add(face.c()), getU1(), getV0(), face);
                corner(buffer, feet.add(face.d()), getU0(), getV0(), face);
            }
        }
    }

    private static void corner(VertexConsumer buffer, Vec3 at, float u, float v, IceShape.Face face) {
        buffer.addVertex((float) at.x, (float) at.y, (float) at.z).setUv(u, v).setColor(face.light(), face.light(), face.light(), face.alpha()).setLight(LightTexture.FULL_BRIGHT);
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(float partialTick) {
        return new AABB(x - width, y, z - width, x + width, y + height, z + width).inflate(0.5);
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
