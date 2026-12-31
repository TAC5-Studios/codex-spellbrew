package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/** Something of ours on a body. */
public abstract class SpellLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    protected SpellLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @Override
    public void submit(@NotNull PoseStack pose, @NotNull SubmitNodeCollector out, int light, @NotNull S state, float headYaw, float headPitch) {
        if (Seen.in(state) instanceof LivingEntity entity) {
            Spool spool = new Spool();
            draw(pose, spool, light, entity, state, ((Seen) state).spellbrew$partialTick(), headYaw, headPitch);
            spool.wind(out);
        }
    }

    protected abstract void draw(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, S state, float partialTick, float headYaw, float headPitch);
}
