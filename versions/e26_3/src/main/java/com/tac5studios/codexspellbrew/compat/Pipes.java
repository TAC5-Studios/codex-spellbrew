package com.tac5studios.codexspellbrew.compat;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.Optional;

/** Our own ways of drawing: light that adds up, and lines that show through everything. */
@SuppressWarnings("deprecation")
public final class Pipes {
    static final RenderPipeline GLOW_PARTICLE = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET).withLocation(id("pipeline/glow_particle"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)).withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false)).build();
    public static final RenderPipeline RITUAL = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(id("pipeline/ritual"))
            .withCull(false).withDepthStencilState(Optional.empty()).build();
    public static final RenderPipeline RITUAL_GLOW = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(id("pipeline/ritual_glow"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)).withCull(false).withDepthStencilState(Optional.empty()).build();
    private static final RenderPipeline SIGHT = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET).withLocation(id("pipeline/sight"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withDepthStencilState(Optional.empty()).build();

    /** The same light for when the game sorts everything see-through by itself. */
    static final OitPipelineSet GLOW_SORTED = OitPipelineSet.builder(id("glow_particle"), RenderPipeline.builder(RenderPipelines.OIT_PARTICLE_SNIPPET).withShaderDefine("OIT_ADDITIVE")).build();

    public static final RenderType GLOW = RenderType.create("codex_spellbrew_glow",
            RenderSetup.builder(GLOW_PARTICLE).withTexture("Sampler0", TextureAtlas.LOCATION_PARTICLES).useLightmap().setOitPipelines(GLOW_SORTED).createRenderSetup());
    public static final RenderType SHAPE = RenderType.create("codex_spellbrew_shape",
            RenderSetup.builder(RenderPipelines.TRANSLUCENT_PARTICLE).withTexture("Sampler0", TextureAtlas.LOCATION_PARTICLES).useLightmap().setOitPipelines(RenderPipelines.OIT_PARTICLE).createRenderSetup());
    public static final RenderType LINES = RenderType.create("codex_spellbrew_sight", RenderSetup.builder(SIGHT).createRenderSetup());

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, name);
    }

    static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(GLOW_PARTICLE);
        event.registerPipeline(RITUAL);
        event.registerPipeline(RITUAL_GLOW);
        event.registerPipeline(SIGHT);
        event.registerOitPipelineSet(GLOW_SORTED);
    }

    private Pipes() {
    }
}
