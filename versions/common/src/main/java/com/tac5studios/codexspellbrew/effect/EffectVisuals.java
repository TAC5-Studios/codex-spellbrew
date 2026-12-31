package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.compat.Era;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What players see and hear when an enchant does something. */
final class EffectVisuals {
    private static final double STORM_RANGE = 96;

    static void drain(ServerLevel level, LivingEntity from, LivingEntity to, float healed) {
        Vec3 start = middle(from);
        Vec3 way = middle(to).subtract(start);
        RandomSource random = level.random;
        int wisps = Math.min(8, 2 + (int) healed);
        for (int i = 0; i < wisps; i++) {
            double x = start.x + (random.nextDouble() - 0.5) * from.getBbWidth();
            double y = start.y + (random.nextDouble() - 0.5) * from.getBbHeight() * 0.6;
            double z = start.z + (random.nextDouble() - 0.5) * from.getBbWidth();
            level.sendParticles(ModParticles.BLOOD_WISP.get(), x, y, z, 0, start.x + way.x - x, start.y + way.y - y, start.z + way.z - z, 1);
        }
    }

    static void spores(ServerLevel level, LivingEntity target) {
        cloud(level, target, ModParticles.NIGHTSHADE_SPORE.get(), 7, 0.02);
    }

    static void freeze(ServerLevel level, LivingEntity target, int ticks) {
        level.sendParticles(ModParticles.ICE_BLOCK.get(), target.getX(), target.getY(), target.getZ(), 0, target.getBbWidth(), target.getBbHeight(), ticks, 1);
        cloud(level, target, ModParticles.FROST_SHARD.get(), 30, 0.14);
        play(level, target, SoundEvents.GLASS_BREAK, 0.7F, 1.6F);
        play(level, target, SoundEvents.PLAYER_HURT_FREEZE, 0.9F, 0.8F);
    }

    static void lightning(ServerLevel level, LivingEntity target, int rgb) {
        RandomSource random = level.random;
        Vec3 at = middle(target);
        ParticleOptions arc = ColorParticleOption.create(ModParticles.STORM_ARC.get(), 0xFF000000 | rgb);
        far(level, arc, at, new Vec3((random.nextDouble() - 0.5) * 5, 14, (random.nextDouble() - 0.5) * 5));
        for (int i = 0; i < 6; i++) {
            Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.6, random.nextGaussian()).normalize().scale(0.8 + random.nextDouble() * 1.4);
            far(level, arc, at, way);
        }
        play(level, target, ModSounds.TEMPEST_EDGE.get(), 1.6F, 0.95F + random.nextFloat() * 0.1F);
    }

    static void secondSkin(ServerLevel level, LivingEntity wearer) {
        level.sendParticles(ModParticles.SECOND_SKIN.get(), wearer.getX(), wearer.getY() + wearer.getBbHeight() / 2, wearer.getZ(),
                0, wearer.getBbWidth(), wearer.getBbHeight(), 0, 1);
        play(level, wearer, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2F, 1.5F);
        play(level, wearer, SoundEvents.SHIELD_BLOCK, 0.5F, 1.4F);
    }

    static void feathers(ServerLevel level, LivingEntity wearer, float distance) {
        int count = Math.min(30, 8 + (int) (distance / 2));
        level.sendParticles(ModParticles.FEATHER.get(), wearer.getX(), wearer.getY() + 0.15, wearer.getZ(), count, 0.45, 0.1, 0.45, 0.11);
        play(level, wearer, SoundEvents.WOOL_FALL, 1F, 0.8F);
        play(level, wearer, SoundEvents.PHANTOM_FLAP, 0.4F, 1.5F);
    }

    private static void cloud(ServerLevel level, LivingEntity target, ParticleOptions particle, int count, double speed) {
        Vec3 at = middle(target);
        level.sendParticles(particle, at.x, at.y, at.z, count, target.getBbWidth() * 0.45, target.getBbHeight() * 0.3, target.getBbWidth() * 0.45, speed);
    }

    // Normal particles stop at 32 blocks; a bolt from the sky should be seen from further off.
    private static void far(ServerLevel level, ParticleOptions particle, Vec3 at, Vec3 way) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < STORM_RANGE * STORM_RANGE) {
                Era.NOW.sendFar(level, player, particle, at.x, at.y, at.z, way.x, way.y, way.z);
            }
        }
    }

    private static void play(ServerLevel level, LivingEntity at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.getX(), at.getY(), at.getZ(), sound, at instanceof ServerPlayer ? SoundSource.PLAYERS : SoundSource.HOSTILE, volume, pitch);
    }

    private static Vec3 middle(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.55, 0);
    }

    private EffectVisuals() {
    }
}
