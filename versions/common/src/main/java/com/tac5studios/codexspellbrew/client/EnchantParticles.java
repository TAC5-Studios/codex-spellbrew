package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.ShapeParticle;
import com.tac5studios.codexspellbrew.compat.SpriteParticle;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import java.util.List;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** The enchants' small particles. The storm arc, the ice and the Second Skin outline have classes of their own. */
final class EnchantParticles {
    static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.BLOOD_WISP.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new Wisp(level, sprites, x, y, z, dx, dy, dz));
        event.registerSpriteSet(ModParticles.NIGHTSHADE_SPORE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new Spore(level, sprites, x, y, z, dx, dy, dz));
        event.registerSpriteSet(ModParticles.FROST_SHARD.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new Shard(level, sprites, x, y, z, dx, dy, dz));
        event.registerSpriteSet(ModParticles.FEATHER.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new Feather(level, sprites, x, y, z, dx, dy, dz));
        event.registerSpriteSet(ModParticles.SECOND_SKIN.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new SkinOutline(level, sprites, x, y, z, dx, dy).asParticle());
        event.registerSpriteSet(ModParticles.ICE_BLOCK.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new IceBlock(level, sprites, x, y, z, dx, dy, dz).asParticle());
        event.registerSpriteSet(ModParticles.RUNE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(new SpellParticles.Rune(level, sprites, x, y, z, dx, dy, dz), type));
        event.registerSpriteSet(ModParticles.RISING_RUNE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(new SpellParticles.RisingRune(level, sprites, x, y, z, dx, dy, dz), type));
        event.registerSpriteSet(ModParticles.PAGE_RUNE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(SpellParticles.RisingRune.overPage(level, sprites, x, y, z, dx, dy, dz), type));
        event.registerSpriteSet(ModParticles.MOTE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(new SpellParticles.Mote(level, sprites, x, y, z, dx, dy, dz), type));
        event.registerSpriteSet(ModParticles.STREAM.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(new Wisp(level, sprites, x, y, z, dx, dy, dz), type));
        event.registerSpriteSet(ModParticles.POTION_SWIRL.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(new SpellParticles.Swirl(level, sprites, x, y, z, dx, dy, dz), type));
        event.registerSpriteSet(ModParticles.PULSE_RING.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(new GroundRing(level, sprites, x, y, z, dx, dy, dz), type).asParticle());
        event.registerSpriteSet(ModParticles.RUNE_CIRCLE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> tint(new GroundRing(level, sprites, x, y, z, dx, dy, 0), type).asParticle());
        event.registerSpriteSet(ModParticles.GHOST.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new SpellParticles.Ghost(level, sprites, x, y, z, dx, dy, dz));
        event.registerSpriteSet(ModParticles.EMBER.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new SpellParticles.Ember(level, sprites, x, y, z, dx, dy, dz));
        event.registerSpriteSet(ModParticles.PAGE.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new SpellParticles.Page(level, sprites, x, y, z, dx, dy, dz));
        for (var mark : List.of(ModParticles.GRUDGE_MARK, ModParticles.HEX_MARK, ModParticles.OATH_MARK, ModParticles.STUN_MARK)) {
            event.registerSpriteSet(mark.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new SpellParticles.Mark(level, sprites, x, y, z, dx, dy));
        }
        event.registerSpriteSet(ModParticles.STORM_ARC.get(), sprites -> (type, level, x, y, z, dx, dy, dz) -> new StormArc(level, sprites, x, y, z, dx, dy, dz, type).asParticle());
    }

    private static SpriteParticle tint(SpriteParticle particle, ColorParticleOption color) {
        particle.setColor(color.getRed(), color.getGreen(), color.getBlue());
        return particle;
    }

    private static ShapeParticle tint(ShapeParticle particle, ColorParticleOption color) {
        particle.setColor(color.getRed(), color.getGreen(), color.getBlue());
        return particle;
    }

    private EnchantParticles() {
    }

    abstract static class Drifting extends SpriteParticle {
        Drifting(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z, sprites);
            hasPhysics = false;
        }

        /** 0 when new, 1 at the end. */
        float progress() {
            return Mth.clamp(age / (float) lifetime, 0F, 1F);
        }
    }

    /** Peels off the target slowly, then rushes into whoever drained it. */
    private static final class Wisp extends Drifting {
        private final SpriteSet sprites;
        private final double startX;
        private final double startY;
        private final double startZ;
        private final double wayX;
        private final double wayY;
        private final double wayZ;
        private final double side;
        private final double lift;

        Wisp(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, sprites);
            this.sprites = sprites;
            startX = x;
            startY = y;
            startZ = z;
            wayX = dx;
            wayY = dy;
            wayZ = dz;
            side = (random.nextDouble() - 0.5) * 1.3;
            lift = 0.25 + random.nextDouble() * 0.6;
            lifetime = 13 + random.nextInt(8);
            quadSize = 0.11F + random.nextFloat() * 0.06F;
            setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) {
                remove();
                return;
            }
            float k = progress();
            double along = k * k * (3 - 2 * k) * k;
            double arc = Math.sin(k * Math.PI);
            setPos(startX + wayX * along - wayZ * side * arc * 0.35, startY + wayY * along + lift * arc, startZ + wayZ * along + wayX * side * arc * 0.35);
            alpha = k < 0.85F ? 0.95F : (1 - k) / 0.15F;
            setSpriteFromAge(sprites);
        }

        @Override
        protected int getLightColor(float partialTick) {
            return LightTexture.FULL_BRIGHT;
        }
    }

    /** Hangs in the air, wobbling slowly upwards. */
    private static final class Spore extends Drifting {
        private final float phase = random.nextFloat() * Mth.TWO_PI;
        private final float size = 0.07F + random.nextFloat() * 0.06F;

        Spore(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, sprites);
            xd = dx;
            yd = Math.abs(dy) * 0.4 + 0.012;
            zd = dz;
            friction = 0.9F;
            lifetime = 22 + random.nextInt(18);
            roll = random.nextFloat() * Mth.TWO_PI;
            oRoll = roll;
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            yd += 0.0012;
            xd += Mth.sin(phase + age * 0.35F) * 0.0025;
            zd += Mth.cos(phase + age * 0.35F) * 0.0025;
            oRoll = roll;
            roll += 0.04F;
            alpha = Math.min(1F, (1 - progress()) * 2.2F);
        }

        @Override
        public float getQuadSize(float partialTick) {
            return size * (0.75F + 0.25F * Mth.sin(phase + (age + partialTick) * 0.4F)) * Math.min(1F, (age + partialTick) / 4F);
        }
    }

    /** A sliver of ice that spins, falls and glints. */
    private static final class Shard extends Drifting {
        private final float spin = (random.nextFloat() - 0.5F) * 0.5F;

        Shard(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, sprites);
            xd = dx;
            yd = dy + 0.03;
            zd = dz;
            gravity = 0.32F;
            friction = 0.93F;
            hasPhysics = true;
            lifetime = 18 + random.nextInt(16);
            quadSize = 0.10F + random.nextFloat() * 0.11F;
            roll = random.nextFloat() * Mth.TWO_PI;
            oRoll = roll;
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            oRoll = roll;
            if (!onGround) {
                roll += spin;
            }
            alpha = Math.min(1F, (1 - progress()) * 3F);
        }

        @Override
        protected int getLightColor(float partialTick) {
            return LightTexture.FULL_BRIGHT;
        }
    }

    /** Puffs out, then sways down to the ground. */
    private static final class Feather extends Drifting {
        private final float phase = random.nextFloat() * Mth.TWO_PI;

        Feather(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z, sprites);
            xd = dx * 1.6;
            yd = Math.abs(dy) + 0.10 + random.nextDouble() * 0.08;
            zd = dz * 1.6;
            friction = 0.86F;
            hasPhysics = true;
            lifetime = 45 + random.nextInt(35);
            quadSize = 0.13F + random.nextFloat() * 0.07F;
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            oRoll = roll;
            if (!onGround) {
                yd -= 0.007;
                float sway = Mth.sin(phase + age * 0.22F);
                xd += Mth.cos(phase) * sway * 0.006;
                zd += Mth.sin(phase) * sway * 0.006;
                roll = phase * 0.3F + sway * 0.7F;
            }
            alpha = Math.min(1F, (1 - progress()) * 4F);
        }
    }
}
