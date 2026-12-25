package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.DragonArt.Layer;
import com.tac5studios.codexspellbrew.network.Vision;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Puts the God enchants' visuals into the world. Each is a pair of particles: one for its solid parts, one for its light. */
@SuppressWarnings("deprecation")
public final class DragonVisions {
    private static final double BLAST_ENDS_SUN = 12;
    private static final double WIDEST = 40;
    private static final List<Actor> ACTORS = new ArrayList<>();
    private static Map<String, TextureAtlasSprite> sprites = Map.of();
    private static Object spritesFrom;

    public static void show(Vision vision) {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        if (level == null) {
            return;
        }
        ACTORS.removeIf(actor -> !actor.isAlive());
        // The charge ends when it is thrown or let go, the sun when it hits something.
        if (vision.kind() == Vision.Kind.SUN_CHARGE) {
            ACTORS.stream().filter(a -> a.vision.kind() == Vision.Kind.SUN_CHARGE && a.vision.body() == vision.body()).forEach(Particle::remove);
        } else if (vision.kind() == Vision.Kind.BLAST) {
            ACTORS.stream().filter(a -> a.vision.kind() == Vision.Kind.SUN && a.now().distanceTo(vision.at()) < BLAST_ENDS_SUN).forEach(Particle::remove);
        }
        if (vision.ticks() <= 0) {
            return;
        }
        Entity body = vision.body() < 0 ? null : level.getEntity(vision.body());
        for (Layer layer : Layer.values()) {
            Actor actor = new Actor(level, vision, body, layer);
            ACTORS.add(actor);
            game.particleEngine.add(actor);
        }
    }

    private static TextureAtlasSprite sprite(String name) {
        TextureAtlas atlas = (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        // A resource reload puts every sprite somewhere else.
        TextureAtlasSprite probe = atlas.getSprite(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "dragon_glow"));
        if (probe != spritesFrom) {
            spritesFrom = probe;
            sprites = new HashMap<>();
        }
        return sprites.computeIfAbsent(name, n -> atlas.getSprite(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, n.startsWith("rune") ? n : "dragon_" + n)));
    }

    /** Puts shapes into the game's particle buffer, moved to where they belong. */
    static DragonArt.Brush brush(VertexConsumer buffer, Vec3 origin) {
        return new DragonArt.Brush() {
            @Override
            public Vec3 eye() {
                return origin.scale(-1);
            }

            @Override
            public void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, String name, int rgb, double alpha) {
                TextureAtlasSprite s = sprite(name);
                float light = (float) Mth.clamp(alpha, 0, 1);
                // Both sides, since these are seen from anywhere.
                corner(a, s.getU0(), s.getV1(), rgb, light);
                corner(b, s.getU1(), s.getV1(), rgb, light);
                corner(c, s.getU1(), s.getV0(), rgb, light);
                corner(d, s.getU0(), s.getV0(), rgb, light);
                corner(d, s.getU0(), s.getV0(), rgb, light);
                corner(c, s.getU1(), s.getV0(), rgb, light);
                corner(b, s.getU1(), s.getV1(), rgb, light);
                corner(a, s.getU0(), s.getV1(), rgb, light);
            }

            private void corner(Vec3 v, float u, float w, int rgb, float light) {
                buffer.addVertex((float) (origin.x + v.x), (float) (origin.y + v.y), (float) (origin.z + v.z)).setUv(u, w)
                        .setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, light).setLight(LightTexture.FULL_BRIGHT);
            }
        };
    }

    private DragonVisions() {
    }

    private static final class Actor extends Particle {
        private final Vision vision;
        private final Entity body;
        private final Layer layer;
        private double width = 0.6;
        private double height = 1.8;
        /** Where the other bodies are, or were last seen. */
        private final Vec3[] seen;
        private final double[] tall;

        Actor(ClientLevel level, Vision vision, Entity body, Layer layer) {
            super(level, vision.at().x, vision.at().y, vision.at().z);
            this.vision = vision;
            this.body = body;
            this.layer = layer;
            lifetime = vision.ticks();
            hasPhysics = false;
            seen = new Vec3[vision.others().size()];
            tall = new double[seen.length];
            if (body != null) {
                width = body.getBbWidth();
                height = body.getBbHeight();
            }
        }

        Vec3 now() {
            return vision.kind() == Vision.Kind.SUN ? vision.at().add(vision.detail().scale(age)) : new Vec3(x, y, z);
        }

        @Override
        public void tick() {
            // A body that is gone leaves its visual where it stood.
            if (++age >= lifetime || vision.kind() == Vision.Kind.EYES && (body == null || body.isRemoved())) {
                remove();
            }
        }

        @Override
        public void render(@NotNull VertexConsumer buffer, @NotNull Camera camera, float partialTick) {
            Vec3 at = vision.at();
            double yaw = 0;
            double pitch = 0;
            if (body != null && !body.isRemoved()) {
                at = body.getPosition(partialTick);
                x = at.x;
                y = at.y;
                z = at.z;
                boolean headed = vision.kind() == Vision.Kind.EYES || vision.kind() == Vision.Kind.SUN_CHARGE;
                yaw = body instanceof LivingEntity living ? Mth.rotLerp(partialTick, headed ? living.yHeadRotO : living.yBodyRotO, headed ? living.yHeadRot : living.yBodyRot) : body.getViewYRot(partialTick);
                pitch = body.getViewXRot(partialTick);
            } else if (body != null) {
                at = new Vec3(x, y, z);
            }
            Vec3 origin = at.subtract(camera.getPosition());
            List<DragonArt.Mark> marks = marks(at, partialTick);
            boolean inside = body != null && camera.getEntity() == body && !camera.isDetached();
            DragonArt.draw(new DragonArt.Scene(vision.kind(), age + partialTick, lifetime, vision.detail(), width, height, yaw, pitch, inside, marks), layer, brush(buffer, origin));
        }

        private List<DragonArt.Mark> marks(Vec3 from, float partialTick) {
            List<DragonArt.Mark> out = new ArrayList<>();
            for (int i = 0; i < seen.length; i++) {
                Entity other = level.getEntity(vision.others().get(i));
                if (other != null && !other.isRemoved()) {
                    seen[i] = other.getPosition(partialTick);
                    tall[i] = other.getBbHeight();
                }
                out.add(seen[i] == null ? null : new DragonArt.Mark(seen[i].subtract(from), tall[i]));
            }
            return out;
        }

        @Override
        public @NotNull AABB getRenderBoundingBox(float partialTick) {
            return AABB.ofSize(now(), WIDEST * 2, WIDEST * 2, WIDEST * 2);
        }

        @Override
        public @NotNull ParticleRenderType getRenderType() {
            return layer == Layer.GLOW ? GlowSheet.INSTANCE : ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
        }
    }
}
