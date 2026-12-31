package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;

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
        ShapeRenderer.renderShape(pose, lines, Shapes.create(box), 0, 0, 0, ARGB.colorFromFloat(alpha, red, green, blue), 2.5F);
    }

    private SightLines() {
    }
}
