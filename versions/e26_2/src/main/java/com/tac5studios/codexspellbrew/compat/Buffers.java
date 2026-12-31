package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Takes what is drawn, one kind of drawing at a time. */
public interface Buffers {
    VertexConsumer getBuffer(RenderType type);
}
