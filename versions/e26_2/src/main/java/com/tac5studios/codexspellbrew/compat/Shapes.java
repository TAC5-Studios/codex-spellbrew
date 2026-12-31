package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.submit.RenderPhaseKeys;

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

    static void onRender(SubmitCustomGeometryEvent event) {
        Minecraft game = Minecraft.getInstance();
        Camera camera = game.gameRenderer.mainCamera();
        Vec3 eye = camera.position();
        Frustum seen = event.getLevelRenderState().cameraRenderState.cullFrustum;
        float partialTick = game.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (boolean glows : new boolean[]{false, true}) {
            List<ShapeParticle> shown = ALL.stream().filter(shape -> shape.glows() == glows && seen.isVisible(shape.reach())).toList();
            if (!shown.isEmpty()) {
                event.getSubmitNodeCollector().submitSpecial(RenderPhaseKeys.AFTER_TERRAIN, new CustomFeatureRenderer.Submit(new PoseStack().last(), glows ? Pipes.GLOW : Pipes.SHAPE,
                        (pose, buffer) -> shown.forEach(shape -> shape.draw(buffer, camera, eye, partialTick))));
            }
        }
    }

    private Shapes() {
    }
}
