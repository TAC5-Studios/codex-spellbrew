package com.tac5studios.codexspellbrew.client;

import net.minecraft.world.entity.LivingEntity;
import com.tac5studios.codexspellbrew.compat.SpellLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Dragon;
import com.tac5studios.codexspellbrew.wish.Dragonling;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

final class DragonlingRenderer extends MobRenderer<Dragonling, DragonlingState, DragonlingModel> {
    private static final float WINGS = 0.34F;

    DragonlingRenderer(EntityRendererProvider.Context context) {
        super(context, new DragonlingModel(context.bakeLayer(DragonlingModel.LAYER)), 0.25F);
        addLayer(new Extras(this));
    }

    private static ResourceLocation texture(Dragon dragon, String part) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/dragonling/" + dragon.id() + part + ".png");
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull DragonlingState small) {
        return texture(small.dragon, "");
    }

    @Override
    public @NotNull DragonlingState createRenderState() {
        return new DragonlingState();
    }

    @Override
    public void extractRenderState(@NotNull Dragonling small, @NotNull DragonlingState state, float partialTick) {
        super.extractRenderState(small, state, partialTick);
        state.dragon = small.dragon();
        state.flies = small.isFlying();
        state.sits = small.isInSittingPose();
    }

    /** All of it, for one that isn't in the world by itself. The model has to be in its pose already. */
    static void draw(PoseStack pose, MultiBufferSource buffers, int light, DragonlingModel model, Dragon dragon, WingArt.Hold hold, boolean flies) {
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutout(texture(dragon, ""))), light, OverlayTexture.NO_OVERLAY, -1);
        extras(pose, buffers, light, model, dragon, hold, flies);
    }

    private static void extras(PoseStack pose, MultiBufferSource buffers, int light, DragonlingModel model, Dragon dragon, WingArt.Hold hold, boolean flies) {
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(texture(dragon, "_glow"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        pose.pushPose();
        model.body.translateAndRotate(pose);
        pose.translate(0, -2.2 / 16, -1.6 / 16);
        // On all fours the wings lie over the back instead of behind it.
        pose.mulPose(Axis.XP.rotationDegrees(flies ? 62 : 70));
        pose.scale(WINGS, -WINGS, WINGS);
        WingRenderer.draw(pose, buffers, light, OverlayTexture.NO_OVERLAY, dragon, hold);
        pose.popPose();
    }

    /** The glowing eyes and markings, and the wings. */
    private static final class Extras extends SpellLayer<DragonlingState, DragonlingModel> {
        Extras(RenderLayerParent<DragonlingState, DragonlingModel> parent) {
            super(parent);
        }

        @Override
        protected void draw(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, @NotNull LivingEntity small, @NotNull DragonlingState state, float partialTick, float headYaw, float headPitch) {
            if (small.isInvisible()) {
                return;
            }
            float age = state.ageInTicks;
            WingArt.Hold hold = state.flies
                    ? new WingArt.Hold(1, 34 * Math.sin(age * 0.45), 0.6 + 0.4 * Math.cos(age * 0.45), 1)
                    : new WingArt.Hold(0.08 + 0.05 * Math.sin(age * 0.08), 0, 0, 1);
            extras(pose, buffers, light, getParentModel(), state.dragon, hold, state.flies);
        }
    }
}
