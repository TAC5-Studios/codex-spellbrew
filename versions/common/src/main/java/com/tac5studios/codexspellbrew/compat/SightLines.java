package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.CoreShaders;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.function.Consumer;

/** Lines in the world that show through everything. */
public final class SightLines {
    @SuppressWarnings("resource") // the shader is the game's to close
    public static void draw(Consumer<VertexConsumer> drawing) {
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(CoreShaders.RENDERTYPE_LINES);
        RenderSystem.lineWidth(2.5F);
        BufferBuilder lines = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        drawing.accept(lines);
        MeshData mesh = lines.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.lineWidth(1);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    /** Which way the camera looks. 1.21.3 and 1.21.4 hand the event the wrong matrix, so it is taken from the camera. */
    public static Matrix4f view(RenderLevelStageEvent event) {
        return new Matrix4f().rotation(event.getCamera().rotation().conjugate(new Quaternionf()));
    }

    /** The edges of a box. */
    public static void box(PoseStack pose, VertexConsumer lines, AABB box, float red, float green, float blue, float alpha) {
        ShapeRenderer.renderLineBox(pose, lines, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, red, green, blue, alpha);
    }

    private SightLines() {
    }
}
