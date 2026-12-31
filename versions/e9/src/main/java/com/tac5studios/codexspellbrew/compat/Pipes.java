package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.OptionalDouble;

/** Our own ways of drawing: light that adds up, and lines that show through everything. */
@SuppressWarnings("deprecation")
public final class Pipes extends RenderStateShard {
    static final RenderPipeline GLOW_PARTICLE = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET).withLocation(id("pipeline/glow_particle"))
            .withBlend(BlendFunction.LIGHTNING).withDepthWrite(false).build();
    public static final RenderPipeline RITUAL = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(id("pipeline/ritual"))
            .withCull(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();
    public static final RenderPipeline RITUAL_GLOW = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(id("pipeline/ritual_glow"))
            .withBlend(BlendFunction.LIGHTNING).withCull(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();
    private static final RenderPipeline SIGHT = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET).withLocation(id("pipeline/sight"))
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).build();

    /** The game keeps particles apart when it draws everything see-through in layers of its own. */
    private static final OutputStateShard TARGET = new OutputStateShard("codex_spellbrew_particles", () -> {
        RenderTarget particles = Minecraft.getInstance().levelRenderer.getParticlesTarget();
        return particles == null ? Minecraft.getInstance().getMainRenderTarget() : particles;
    });
    public static final RenderType GLOW = RenderType.create("codex_spellbrew_glow", 1536, false, false, GLOW_PARTICLE, RenderType.CompositeState.builder()
            .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_PARTICLES, false)).setOutputState(TARGET).setLightmapState(LIGHTMAP).createCompositeState(false));
    public static final RenderType SHAPE = RenderType.create("codex_spellbrew_shape", 1536, false, false, RenderPipelines.TRANSLUCENT_PARTICLE, RenderType.CompositeState.builder()
            .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_PARTICLES, false)).setOutputState(TARGET).setLightmapState(LIGHTMAP).createCompositeState(false));
    public static final RenderType LINES = RenderType.create("codex_spellbrew_sight", 1536, SIGHT, RenderType.CompositeState.builder()
            .setLineState(new LineStateShard(OptionalDouble.of(2.5))).createCompositeState(false));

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
        super("codex_spellbrew", () -> {
        }, () -> {
        });
    }
}
