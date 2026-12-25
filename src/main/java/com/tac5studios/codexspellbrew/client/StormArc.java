package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A whole lightning arc in one particle: a jagged path with side branches that jumps to a new shape as it flickers out. */
final class StormArc extends TextureSheetParticle {
    private static final int RESHAPE_TICKS = 2;

    private record Segment(Vec3 from, Vec3 to, float width) {
    }

    private final Vec3 way;
    private final float width;
    private final List<Segment> segments = new ArrayList<>();

    StormArc(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz, ColorParticleOption color) {
        super(level, x, y, z);
        way = new Vec3(dx, dy, dz);
        boolean bolt = way.length() > 5;
        width = bolt ? 0.085F : 0.022F;
        lifetime = bolt ? 9 : 5 + random.nextInt(6);
        hasPhysics = false;
        setColor(color.getRed(), color.getGreen(), color.getBlue());
        pickSprite(sprites);
        shape();
    }

    @Override
    public void tick() {
        if (++age >= lifetime) {
            remove();
        } else if (age % RESHAPE_TICKS == 0) {
            shape();
        }
    }

    private void shape() {
        segments.clear();
        Random jitter = new Random(random.nextLong());
        path(Vec3.ZERO, way, width, 3, jitter);
    }

    private void path(Vec3 from, Vec3 to, float thickness, int branches, Random jitter) {
        Vec3 line = to.subtract(from);
        double length = line.length();
        int steps = Math.max(4, Math.min(18, (int) (length * 1.4)));
        double bend = length / steps * 0.55;
        Vec3 at = from;
        for (int i = 1; i <= steps; i++) {
            double k = i / (double) steps;
            Vec3 next = from.add(line.scale(k));
            if (i < steps) {
                next = next.add((jitter.nextDouble() - 0.5) * 2 * bend, (jitter.nextDouble() - 0.5) * bend, (jitter.nextDouble() - 0.5) * 2 * bend);
            }
            segments.add(new Segment(at, next, thickness));
            if (branches > 0 && length > 5 && i > 2 && i < steps && jitter.nextInt(4) == 0) {
                branches--;
                // The arc is drawn from the target up, so branches point back down.
                Vec3 out = new Vec3(jitter.nextGaussian(), -0.4 - jitter.nextDouble(), jitter.nextGaussian()).normalize().scale(1.2 + jitter.nextDouble() * 2.2);
                path(next, next.add(out), thickness * 0.5F, 0, jitter);
            }
            at = next;
        }
    }

    @Override
    public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTick) {
        float life = Math.min(1F, (age + partialTick) / lifetime);
        float light = (1 - life * life) * (0.75F + 0.25F * (float) Math.cos((age + partialTick) * 2.6F));
        Vec3 origin = new Vec3(x, y, z).subtract(camera.getPosition());
        for (Segment segment : segments) {
            Vec3 from = origin.add(segment.from());
            Vec3 to = origin.add(segment.to());
            strip(buffer, from, to, segment.width() * 6F, rCol, gCol, bCol, light * 0.30F);
            strip(buffer, from, to, segment.width() * 2.2F, rCol, gCol, bCol, light * 0.85F);
            strip(buffer, from, to, segment.width(), 1F, 1F, 1F, light);
        }
    }

    /** A flat strip along the segment, turned to face the camera. */
    private void strip(VertexConsumer buffer, Vec3 from, Vec3 to, float half, float r, float g, float b, float a) {
        Vec3 along = to.subtract(from);
        Vec3 side = along.cross(from.add(to).scale(0.5)).normalize().scale(half);
        Vec3 over = along.normalize().scale(half * 0.35);
        vertex(buffer, from.subtract(over).add(side), getU0(), getV1(), r, g, b, a);
        vertex(buffer, from.subtract(over).subtract(side), getU0(), getV0(), r, g, b, a);
        vertex(buffer, to.add(over).subtract(side), getU1(), getV0(), r, g, b, a);
        vertex(buffer, to.add(over).add(side), getU1(), getV1(), r, g, b, a);
    }

    private static void vertex(VertexConsumer buffer, Vec3 at, float u, float v, float r, float g, float b, float a) {
        buffer.addVertex((float) at.x, (float) at.y, (float) at.z).setUv(u, v).setColor(r, g, b, a).setLight(LightTexture.FULL_BRIGHT);
    }

    // Covers the whole arc, so a tall bolt stays visible when its foot is off screen.
    @Override
    public @NotNull AABB getRenderBoundingBox(float partialTick) {
        return new AABB(x, y, z, x + way.x, y + way.y, z + way.z).inflate(3);
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return GlowSheet.INSTANCE;
    }
}
