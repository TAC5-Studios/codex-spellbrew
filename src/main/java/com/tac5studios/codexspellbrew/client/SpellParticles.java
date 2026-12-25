package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.client.EnchantParticles.Drifting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** The small particles of the enchants after the starter set. */
final class SpellParticles {
    private SpellParticles() {
    }

    private abstract static class Glowing extends Drifting {
        Glowing(ClientLevel level, double x, double y, double z) {
            super(level, x, y, z);
        }

        @Override
        protected int getLightColor(float partialTick) {
            return LightTexture.FULL_BRIGHT;
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return GlowSheet.INSTANCE;
        }
    }

    /** Drifts up slowly, fading in and out. */
    static final class RisingRune extends Glowing {
        private float size = 0.17F + random.nextFloat() * 0.08F;

        /** The small kind over an open book. */
        static RisingRune overPage(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            RisingRune rune = new RisingRune(level, sprites, x, y, z, dx, dy, dz);
            rune.size *= 0.32F;
            rune.lifetime = 40 + rune.random.nextInt(25);
            return rune;
        }

        RisingRune(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z);
            xd = dx;
            yd = dy;
            zd = dz;
            friction = 1;
            lifetime = 80 + random.nextInt(60);
            alpha = 0;
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            alpha = 0.7F * (float) Math.sin(Math.PI * progress());
        }

        @Override
        public float getQuadSize(float partialTick) {
            return size;
        }
    }

    static final class Rune extends Glowing {
        private final float size = 0.13F + random.nextFloat() * 0.05F;

        Rune(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z);
            xd = dx;
            yd = dy;
            zd = dz;
            friction = 0.88F;
            lifetime = 22 + random.nextInt(10);
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            float k = progress();
            alpha = k < 0.55F ? 1 : (1 - k) / 0.45F;
        }

        @Override
        public float getQuadSize(float partialTick) {
            float time = age + partialTick;
            return size * Math.min(1F, time / 3F) * (1 + 0.35F * Math.max(0, 1 - time / 7F));
        }
    }

    /** A small point of light that hangs and fades. */
    static final class Mote extends Glowing {
        private final float size = 0.05F + random.nextFloat() * 0.05F;
        private final float phase = random.nextFloat() * Mth.TWO_PI;

        Mote(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z);
            xd = dx;
            yd = dy + 0.006;
            zd = dz;
            friction = 0.9F;
            lifetime = 14 + random.nextInt(14);
            pickSprite(sprites);
        }

        @Override
        public float getQuadSize(float partialTick) {
            return size * (1 - progress()) * (1.1F + 0.3F * Mth.sin(phase + age + partialTick));
        }
    }

    /** Winds up around a body and thins out at the top. */
    static final class Swirl extends Glowing {
        private final double middleX;
        private final double middleY;
        private final double middleZ;
        private final double radius;
        private final double height;
        private final double start;

        Swirl(ClientLevel level, SpriteSet sprites, double x, double y, double z, double radius, double height, double start) {
            super(level, x, y, z);
            middleX = x;
            middleY = y;
            middleZ = z;
            this.radius = radius;
            this.height = height;
            this.start = start;
            lifetime = 24 + random.nextInt(10);
            quadSize = 0.10F + random.nextFloat() * 0.05F;
            pickSprite(sprites);
            place();
            xo = this.x;
            yo = this.y;
            zo = this.z;
        }

        private void place() {
            double k = progress();
            double angle = start + k * Math.PI * 2.6;
            double wide = radius * (1 - 0.35 * k);
            setPos(middleX + Math.cos(angle) * wide, middleY + height * k, middleZ + Math.sin(angle) * wide);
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
            place();
            oRoll = roll;
            roll += 0.2F;
            alpha = Math.min(1F, (1 - progress()) * 2F);
        }
    }

    /** A pale wisp left behind by a ghost. */
    static final class Ghost extends Drifting {
        private final SpriteSet sprites;

        Ghost(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z);
            this.sprites = sprites;
            xd = dx;
            yd = dy + 0.012;
            zd = dz;
            friction = 0.92F;
            lifetime = 20 + random.nextInt(12);
            quadSize = 0.22F + random.nextFloat() * 0.14F;
            alpha = 0.6F;
            setSpriteFromAge(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            setSpriteFromAge(sprites);
            alpha = 0.6F * (1 - progress());
        }

        @Override
        protected int getLightColor(float partialTick) {
            return LightTexture.FULL_BRIGHT;
        }
    }

    /** A warm spark that stays low on the ground. */
    static final class Ember extends Glowing {
        private final float phase = random.nextFloat() * Mth.TWO_PI;

        Ember(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z);
            xd = dx * 0.4;
            yd = 0.008 + random.nextDouble() * 0.012;
            zd = dz * 0.4;
            friction = 0.95F;
            lifetime = 30 + random.nextInt(24);
            quadSize = 0.05F + random.nextFloat() * 0.04F;
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            alpha = (1 - progress()) * (0.75F + 0.25F * Mth.sin(phase + age * 0.6F));
        }
    }

    /** Bursts out and flutters down like a torn page. */
    static final class Page extends Drifting {
        private final float phase = random.nextFloat() * Mth.TWO_PI;

        Page(ClientLevel level, SpriteSet sprites, double x, double y, double z, double dx, double dy, double dz) {
            super(level, x, y, z);
            xd = dx * 1.4;
            yd = Math.abs(dy) + 0.12;
            zd = dz * 1.4;
            friction = 0.9F;
            hasPhysics = true;
            lifetime = 40 + random.nextInt(30);
            quadSize = 0.12F + random.nextFloat() * 0.05F;
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            super.tick();
            oRoll = roll;
            if (!onGround) {
                yd -= 0.010;
                float sway = Mth.sin(phase + age * 0.28F);
                xd += Mth.cos(phase) * sway * 0.007;
                zd += Mth.sin(phase) * sway * 0.007;
                roll = sway * 0.9F;
            }
            alpha = Math.min(1F, (1 - progress()) * 4F);
        }
    }

    /** A sign that floats over a head and moves along with it. */
    static final class Mark extends Glowing {
        private static final float SIZE = 0.26F;

        private final LivingEntity body;
        private final double height;

        Mark(ClientLevel level, SpriteSet sprites, double x, double y, double z, double height, double ticks) {
            super(level, x, y + height + 0.55, z);
            this.height = height;
            body = Bodies.at(level, x, y, z, height);
            lifetime = Math.max(1, (int) ticks);
            pickSprite(sprites);
        }

        @Override
        public void tick() {
            xo = x;
            yo = y;
            zo = z;
            if (++age >= lifetime || body != null && !body.isAlive()) {
                remove();
            } else if (body != null) {
                setPos(body.getX(), body.getY() + height + 0.55 + Mth.sin(age * 0.15F) * 0.04, body.getZ());
            }
            alpha = Math.min(1F, Math.min((age + 1) / 4F, (lifetime - age) / 5F));
        }

        @Override
        public float getQuadSize(float partialTick) {
            return SIZE * (1 + 0.5F * Math.max(0, 1 - (age + partialTick) / 5F));
        }
    }
}
