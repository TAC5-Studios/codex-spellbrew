package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/** Our own ways of drawing: light that adds up, and lines that show through everything. */
@SuppressWarnings("deprecation")
public final class Pipes {
    static final RenderPipeline GLOW_PARTICLE = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET).withLocation(id("pipeline/glow_particle"))
            .withBlend(BlendFunction.LIGHTNING).withDepthWrite(false).build();
    public static final RenderPipeline RITUAL = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(id("pipeline/ritual"))
            .withCull(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();
    public static final RenderPipeline RITUAL_GLOW = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(id("pipeline/ritual_glow"))
            .withBlend(BlendFunction.LIGHTNING).withCull(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();
    private static final RenderPipeline SIGHT = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET).withLocation(id("pipeline/sight"))
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();

    /** The game keeps particles apart when it draws everything see-through in layers of its own. */
    private static final OutputTarget TARGET = new OutputTarget("codex_spellbrew_particles", () -> Minecraft.getInstance().levelRenderer.getParticlesTarget());
    public static final RenderType GLOW = RenderType.create("codex_spellbrew_glow",
            RenderSetup.builder(GLOW_PARTICLE).withTexture("Sampler0", TextureAtlas.LOCATION_PARTICLES).useLightmap().setOutputTarget(TARGET).createRenderSetup());
    public static final RenderType SHAPE = RenderType.create("codex_spellbrew_shape",
            RenderSetup.builder(RenderPipelines.TRANSLUCENT_PARTICLE).withTexture("Sampler0", TextureAtlas.LOCATION_PARTICLES).useLightmap().setOutputTarget(TARGET).createRenderSetup());
    public static final RenderType LINES = RenderType.create("codex_spellbrew_sight", RenderSetup.builder(SIGHT).createRenderSetup());

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, name);
    }

    static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(GLOW_PARTICLE);
        event.registerPipeline(RITUAL);
        event.registerPipeline(RITUAL_GLOW);
        event.registerPipeline(SIGHT);
    }

    private Pipes() {
    }
}
