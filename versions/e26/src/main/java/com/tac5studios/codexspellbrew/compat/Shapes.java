package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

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

    static void onRender(RenderLevelStageEvent.AfterTranslucentParticles event) {
        if (ALL.isEmpty()) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        Camera camera = game.gameRenderer.getMainCamera();
        Vec3 eye = camera.getPosition();
        Frustum seen = event.getLevelRenderState().cameraRenderState.cullFrustum;
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        float partialTick = game.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (boolean glows : new boolean[]{false, true}) {
            RenderType type = glows ? Pipes.GLOW : Pipes.SHAPE;
            VertexConsumer buffer = buffers.getBuffer(type);
            for (ShapeParticle shape : ALL) {
                if (shape.glows() == glows && seen.isVisible(shape.reach())) {
                    shape.draw(buffer, camera, eye, partialTick);
                }
            }
            buffers.endBatch(type);
        }
    }

    private Shapes() {
    }
}
