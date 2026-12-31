package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.compat.Era;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The building blocks every enchant's look is put together from. */
public final class SpellVisuals {
    static ParticleOptions tinted(ParticleType<ColorParticleOption> type, int rgb) {
        return ColorParticleOption.create(type, 0xFF000000 | rgb);
    }

    public static Vec3 middle(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.55, 0);
    }

    /** Glowing runes flying off in every direction. */
    public static void runes(ServerLevel level, Vec3 at, int rgb, int count, double speed) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6 + 0.25, random.nextGaussian()).normalize().scale(speed * (0.6 + random.nextDouble() * 0.7));
            one(level, tinted(ModParticles.RUNE.get(), rgb), at.add(way.scale(3)), way);
        }
    }

    /** Runes standing evenly on a circle around a spot. */
    public static void ringOfRunes(ServerLevel level, Vec3 at, double radius, int rgb, int count, int lit, double turn) {
        for (int i = 0; i < lit; i++) {
            double angle = turn + Math.PI * 2 * i / count;
            one(level, tinted(ModParticles.RUNE.get(), rgb), at.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), Vec3.ZERO);
        }
    }

    /** A ring of light on the ground running outward. */
    public static void pulse(ServerLevel level, Vec3 at, double radius, int ticks, int rgb) {
        one(level, tinted(ModParticles.PULSE_RING.get(), rgb), at.add(0, 0.06, 0), new Vec3(radius, ticks, 1));
    }

    /** A turning circle of runes lying on the ground. */
    static void circle(ServerLevel level, Vec3 at, double radius, int ticks, int rgb) {
        one(level, tinted(ModParticles.RUNE_CIRCLE.get(), rgb), at.add(0, 0.05, 0), new Vec3(radius, ticks, 0));
    }

    static void motes(ServerLevel level, Vec3 at, int rgb, int count, double spread, double speed) {
        level.sendParticles(tinted(ModParticles.MOTE.get(), rgb), at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** Light streaming from one place into another. */
    public static void stream(ServerLevel level, Vec3 from, Vec3 to, int rgb, int count, double spread) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 start = from.add((random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread, (random.nextDouble() - 0.5) * spread);
            one(level, tinted(ModParticles.STREAM.get(), rgb), start, to.subtract(start));
        }
    }

    static void swirl(ServerLevel level, LivingEntity around, int rgb, int count) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            one(level, tinted(ModParticles.POTION_SWIRL.get(), rgb), around.position().add(0, random.nextDouble() * 0.4, 0),
                    new Vec3(around.getBbWidth() * 0.9 + 0.15, around.getBbHeight() + 0.3, Math.PI * 2 * i / count));
        }
    }

    /** A sign floating over someone's head. Null player = everyone sees it. */
    static void mark(ServerLevel level, ServerPlayer viewer, SimpleParticleType mark, LivingEntity over, int ticks) {
        if (viewer == null) {
            level.sendParticles(mark, over.getX(), over.getY(), over.getZ(), 0, over.getBbHeight(), ticks, 0, 1);
        } else {
            Era.NOW.sendFar(level, viewer, mark, over.getX(), over.getY(), over.getZ(), over.getBbHeight(), ticks, 0);
        }
    }

    static void one(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 way) {
        level.sendParticles(particle, at.x, at.y, at.z, 0, way.x, way.y, way.z, 1);
    }

    static void sound(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        SoundEvent sound = ModSounds.ENCHANTS.get(name).get();
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch * (0.96F + level.random.nextFloat() * 0.08F));
    }

    private SpellVisuals() {
    }
}
