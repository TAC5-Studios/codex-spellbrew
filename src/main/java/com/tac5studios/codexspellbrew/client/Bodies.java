package com.tac5studios.codexspellbrew.client;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Finds the body an effect belongs to, so the effect can move along with it. */
final class Bodies {
    private static final double HEIGHT_SLACK = 0.6;

    /** The closest living thing of about this height with its feet at the given spot, or null. */
    static LivingEntity at(ClientLevel level, double x, double y, double z, double height) {
        LivingEntity nearest = null;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(new Vec3(x, y + height / 2, z), 3, height + 2, 3))) {
            if (Math.abs(entity.getBbHeight() - height) < HEIGHT_SLACK && (nearest == null || entity.distanceToSqr(x, y, z) < nearest.distanceToSqr(x, y, z))) {
                nearest = entity;
            }
        }
        return nearest;
    }

    /** True when the camera looks out of this body's own eyes. */
    static boolean insideOf(LivingEntity body, Camera camera) {
        return body != null && camera.getEntity() == body && !camera.isDetached();
    }

    private Bodies() {
    }
}
