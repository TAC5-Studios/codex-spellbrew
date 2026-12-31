package com.tac5studios.codexspellbrew.compat.v3;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import org.jetbrains.annotations.NotNull;

/** Particle sprites that add light instead of covering what is behind them. */
@SuppressWarnings("deprecation")
final class GlowSheet3 implements ParticleRenderType {
    static final ParticleRenderType INSTANCE = new GlowSheet3();

    @Override
    public BufferBuilder begin(@NotNull Tesselator tesselator, @NotNull TextureManager textures) {
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        return tesselator.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    @Override
    public String toString() {
        return "SPELLBREW_GLOW";
    }

    private GlowSheet3() {
    }
}
