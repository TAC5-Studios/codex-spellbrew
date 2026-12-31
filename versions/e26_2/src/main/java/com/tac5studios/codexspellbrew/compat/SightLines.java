package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.submit.RenderPhaseKeys;
import org.joml.Vector3f;

import java.util.function.Consumer;

/** Lines in the world that show through everything. */
public final class SightLines {
    private static final float WIDTH = 2.5F;

    public static void draw(SubmitNodeCollector out, Consumer<VertexConsumer> drawing) {
        out.submitSpecial(RenderPhaseKeys.ALWAYS_ON_TOP, new CustomFeatureRenderer.Submit(new PoseStack().last(), Pipes.LINES, (pose, lines) -> drawing.accept(lines)));
    }

    /** The edges of a box. */
    public static void box(PoseStack pose, VertexConsumer lines, AABB box, float red, float green, float blue, float alpha) {
        PoseStack.Pose last = pose.last();
        int color = ARGB.colorFromFloat(alpha, red, green, blue);
        Shapes.create(box).forAllEdges((x, y, z, toX, toY, toZ) -> {
            Vector3f way = new Vector3f((float) (toX - x), (float) (toY - y), (float) (toZ - z)).normalize();
            lines.addVertex(last, (float) x, (float) y, (float) z).setColor(color).setNormal(last, way).setLineWidth(WIDTH);
            lines.addVertex(last, (float) toX, (float) toY, (float) toZ).setColor(color).setNormal(last, way).setLineWidth(WIDTH);
        });
    }

    private SightLines() {
    }
}
