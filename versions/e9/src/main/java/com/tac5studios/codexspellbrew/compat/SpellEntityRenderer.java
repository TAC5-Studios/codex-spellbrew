package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;

/** An entity of ours without a model of its own. */
public abstract class SpellEntityRenderer<T extends Entity> extends EntityRenderer<T, EntityRenderState> {
    protected SpellEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public @NotNull EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @SuppressWarnings("unchecked") // this renderer only ever gets states made from its own entities
    @Override
    public void submit(@NotNull EntityRenderState state, @NotNull PoseStack pose, @NotNull SubmitNodeCollector out, @NotNull CameraRenderState camera) {
        Spool spool = new Spool();
        draw((T) Seen.in(state), ((Seen) state).spellbrew$partialTick(), pose, spool, camera.orientation);
        spool.wind(out);
        super.submit(state, pose, out, camera);
    }

    protected abstract void draw(T entity, float partialTick, PoseStack pose, MultiBufferSource buffers, Quaternionf toCamera);
}
