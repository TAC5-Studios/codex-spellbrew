package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.world.phys.AABB;

import java.util.function.Consumer;

/** Lines in the world that show through everything. */
public final class SightLines {
    public static void draw(Consumer<VertexConsumer> drawing) {
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        drawing.accept(buffers.getBuffer(Pipes.LINES));
        buffers.endBatch(Pipes.LINES);
    }

    /** The edges of a box. */
    public static void box(PoseStack pose, VertexConsumer lines, AABB box, float red, float green, float blue, float alpha) {
        ShapeRenderer.renderLineBox(pose, lines, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, red, green, blue, alpha);
    }

    private SightLines() {
    }
}
