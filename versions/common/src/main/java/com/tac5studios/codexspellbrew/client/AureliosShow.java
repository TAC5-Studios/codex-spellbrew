package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.ShapeParticle;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.client.DragonArt.Layer;
import com.tac5studios.codexspellbrew.network.DragonInSky;
import com.tac5studios.codexspellbrew.wish.Summoning;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Aurelios as this player sees him: the dragon himself, and the night that comes with him. */
public final class AureliosShow {
    private static final int DAY = 24000;
    private static final int MIDNIGHT = 18000;
    private static final int DARKENS = 90;
    private static final int CLEARS = 80;
    private static final double REACH = 160;

    private static DragonInSky dragon;
    private static ClientLevel where;
    /** Ticks since the stars rose. Not called age: every particle has one of those. */
    private static int risen;
    private static int leaving;
    /** How much of the night has come, 0 to 1, for this frame. Outside of drawing it is always 0, so nothing but the picture changes. */
    private static float night;

    public static void show(DragonInSky news) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        boolean known = dragon != null && where == level && dragon.at().equals(news.at());
        dragon = news;
        where = level;
        // Small differences would only make him jump.
        if (!known || Math.abs(risen - news.age()) > 10) {
            risen = news.age();
        }
        if (!known || leaving < 0 != news.leaving() < 0 || Math.abs(leaving - news.leaving()) > 10) {
            leaving = news.leaving();
        }
        if (!known) {
            for (Layer layer : Layer.values()) {
                new Actor(level, news, layer).show();
            }
        }
    }

    @SuppressWarnings("unused") // called by the event bus
    @SubscribeEvent
    public void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (dragon == null || game.isPaused()) {
            return;
        }
        risen++;
        if (leaving >= 0) {
            leaving++;
        }
        if (game.level != where || leaving > Summoning.GONE + CLEARS) {
            dragon = null;
            where = null;
        }
    }

    @SuppressWarnings("unused") // called by the event bus
    @SubscribeEvent
    public void onFrame(RenderFrameEvent.Pre event) {
        darken(event.getPartialTick().getGameTimeDeltaPartialTick(true));
    }

    /** Before anything of the frame looks at the sky. */
    public static void darken(double partial) {
        Minecraft game = Minecraft.getInstance();
        if (dragon == null || game.level != where || ClientSettings.wishSky <= 0) {
            night = 0;
            return;
        }
        double dark = DragonArt.ease((risen + partial) / DARKENS);
        if (leaving >= 0) {
            dark *= 1 - DragonArt.ease((leaving + partial - Summoning.SCATTER) / (Summoning.GONE + CLEARS - Summoning.SCATTER));
        }
        double far = Math.sqrt(game.gameRenderer.getMainCamera().getPosition().distanceToSqr(dragon.at()));
        dark *= 1 - DragonArt.ease((far - dragon.seenFrom() * 0.6) / (dragon.seenFrom() * 0.4));
        night = (float) dark;
    }

    @SuppressWarnings("unused") // called by the event bus
    @SubscribeEvent
    public void afterFrame(RenderFrameEvent.Post event) {
        night = 0;
    }

    /** The time the sky shows: the real one, moved towards midnight the short way round. */
    public static long skyTime(long real) {
        if (night <= 0) {
            return real;
        }
        long day = Math.floorMod(real, (long) DAY);
        long way = MIDNIGHT - day;
        if (way > DAY / 2) {
            way -= DAY;
        }
        // The dark hours are dark enough.
        if (Math.abs(way) < 4000) {
            return real;
        }
        return real + Math.round((way - Math.signum(way) * 4000) * night);
    }

    /** No rain falls while he is there. */
    public static float rain(float real) {
        return real * (1 - night);
    }

    /** Clouds would cover the aurora. */
    public static boolean hidesClouds() {
        return night > 0.5F;
    }

    AureliosShow() {
    }

    private static final class Actor extends ShapeParticle {
        private final Vec3 at;
        private final float yaw;
        private final Layer layer;

        Actor(ClientLevel level, DragonInSky from, Layer layer) {
            super(level, from.at().x, from.at().y, from.at().z, null);
            at = from.at();
            yaw = from.yaw();
            this.layer = layer;
            lifetime = Integer.MAX_VALUE;
        }

        @Override
        public void tick() {
            if (dragon == null || !dragon.at().equals(at) || leaving > Summoning.GONE) {
                remove();
            }
        }

        @Override
        protected void draw(VertexConsumer buffer, Camera camera, Vec3 eye, float partialTick) {
            if (dragon != null) {
                AureliosArt.draw(new AureliosArt.Moment(risen + partialTick, leaving < 0 ? -1 : leaving + partialTick, yaw, ClientSettings.wishEffects), layer,
                        DragonVisions.brush(buffer, at.subtract(eye)));
            }
        }

        @Override
        protected AABB reach() {
            return AABB.ofSize(at, REACH * 2, REACH * 2, REACH * 2);
        }

        @Override
        protected boolean glows() {
            return layer == Layer.GLOW;
        }
    }
}
