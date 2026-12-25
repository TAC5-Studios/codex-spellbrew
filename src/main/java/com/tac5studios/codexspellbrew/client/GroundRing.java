package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/** Light lying flat on the ground: a ring that runs outward or closes in, or a circle that turns in place. */
final class GroundRing extends TextureSheetParticle {
    private static final float TURN = 0.018F;

    private final float radius;
    /** 1 outward, -1 inward, 0 stays and turns. */
    private final int way;

    GroundRing(ClientLevel level, SpriteSet sprites, double x, double y, double z, double radius, double ticks, double way) {
        super(level, x, y, z);
        this.radius = (float) radius;
        this.way = (int) Math.signum(way);
        lifetime = Math.max(1, (int) ticks);
        hasPhysics = false;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        if (++age >= lifetime) {
            remove();
        }
    }

    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTick) {
        float time = age + partialTick;
        float k = Mth.clamp(time / lifetime, 0F, 1F);
        float size;
        float light;
        float angle = 0;
        if (way > 0) {
            size = radius * (0.15F + 0.85F * (1 - (1 - k) * (1 - k)));
            light = 1 - k * k;
        } else if (way < 0) {
            size = radius * (1 - 0.78F * k);
            light = 0.15F + 0.75F * k;
        } else {
            size = radius * Math.min(1F, 0.4F + time / 8F);
            light = 0.8F * Math.min(1F, time / 5F) * Math.min(1F, (lifetime - time) / 8F) * (0.85F + 0.15F * Mth.sin(time * 0.25F));
            angle = time * TURN;
        }
        Vec3 eye = camera.getPosition();
        for (int i = 0; i < 4; i++) {
            // Seen from above, then the same corners backwards for whoever looks up from below.
            corner(buffer, eye, size, angle, i, light);
        }
        for (int i = 3; i >= 0; i--) {
            corner(buffer, eye, size, angle, i, light);
        }
    }

    private void corner(VertexConsumer buffer, Vec3 eye, float size, float angle, int i, float light) {
        float cx = i == 0 || i == 1 ? -1 : 1;
        float cz = i == 0 || i == 3 ? -1 : 1;
        float dx = (cx * Mth.cos(angle) - cz * Mth.sin(angle)) * size;
        float dz = (cx * Mth.sin(angle) + cz * Mth.cos(angle)) * size;
        buffer.addVertex((float) (x - eye.x) + dx, (float) (y - eye.y), (float) (z - eye.z) + dz)
                .setUv(cx < 0 ? getU0() : getU1(), cz < 0 ? getV0() : getV1()).setColor(rCol, gCol, bCol, Mth.clamp(light, 0F, 1F)).setLight(LightTexture.FULL_BRIGHT);
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(float partialTick) {
        return new AABB(x - radius, y - 0.5, z - radius, x + radius, y + 0.5, z + radius);
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return GlowSheet.INSTANCE;
    }
}
