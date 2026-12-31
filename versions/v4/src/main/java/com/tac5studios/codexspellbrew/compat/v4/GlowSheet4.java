package com.tac5studios.codexspellbrew.compat.v4;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.util.TriState;

/** Particle sprites that add light instead of covering what is behind them. */
@SuppressWarnings("deprecation")
final class GlowSheet4 extends RenderStateShard {
    static final ParticleRenderType TYPE = new ParticleRenderType("SPELLBREW_GLOW", RenderType.create("codex_spellbrew_glow", DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(PARTICLE_SHADER)
                    .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_PARTICLES, TriState.FALSE, false))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setOutputState(PARTICLES_TARGET)
                    .setLightmapState(LIGHTMAP)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    private GlowSheet4() {
        super("codex_spellbrew", () -> {
        }, () -> {
        });
    }
}
