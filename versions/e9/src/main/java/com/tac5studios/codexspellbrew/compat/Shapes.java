package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Every {@link ShapeParticle} there is. */
final class Shapes {
    private static final int MOST = 4096;
    private static final List<ShapeParticle> ALL = new ArrayList<>();

    static void add(ShapeParticle shape) {
        if (ALL.size() < MOST) {
            ALL.add(shape);
        }
    }

    static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        ALL.removeIf(shape -> shape.level != level);
        if (level != null && !game.isPaused() && level.tickRateManager().runsNormally()) {
            // One of them may start another.
            List.copyOf(ALL).forEach(ShapeParticle::tick);
            ALL.removeIf(shape -> !shape.isAlive());
        }
    }

    static void onRender(RenderLevelStageEvent.AfterParticles event) {
        if (ALL.isEmpty()) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        Camera camera = game.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        Vector3f ahead = camera.getLookVector();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        float partialTick = game.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (boolean glows : new boolean[]{false, true}) {
            RenderType type = glows ? Pipes.GLOW : Pipes.SHAPE;
            VertexConsumer buffer = buffers.getBuffer(type);
            for (ShapeParticle shape : ALL) {
                if (shape.glows() == glows && inFront(shape.reach(), eye, ahead)) {
                    shape.draw(buffer, camera, eye, partialTick);
                }
            }
            buffers.endBatch(type);
        }
    }

    private static boolean inFront(AABB box, Vec3 eye, Vector3f ahead) {
        return ((ahead.x > 0 ? box.maxX : box.minX) - eye.x) * ahead.x + ((ahead.y > 0 ? box.maxY : box.minY) - eye.y) * ahead.y
                + ((ahead.z > 0 ? box.maxZ : box.minZ) - eye.z) * ahead.z > 0;
    }

    private Shapes() {
    }
}
