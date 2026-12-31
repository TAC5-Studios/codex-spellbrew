package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.Folk;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import com.tac5studios.codexspellbrew.compat.SpellLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import org.jetbrains.annotations.NotNull;

/** What the game's own villager layers can't do for the Magus: the pointed hat, the mask, and everything on him that glows. */
final class MagusLook<S extends LivingEntityRenderState, M extends EntityModel<S> & HeadedModel> extends SpellLayer<S, M> {
    private static final ResourceLocation HAT = texture("hat");
    private static final RenderType HAT_GLOW = RenderType.eyes(texture("hat_glow"));
    private static final RenderType ROBE_GLOW = RenderType.eyes(texture("robe_glow"));

    private final ModelPart hat;
    private final ModelPart head;

    MagusLook(RenderLayerParent<S, M> parent, EntityModelSet models) {
        super(parent);
        hat = models.bakeLayer(MagusHat.LAYER);
        head = hat.getChild(MagusHat.HEAD);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/magus/" + name + ".png");
    }

    @Override
    protected void draw(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, @NotNull LivingEntity magus, @NotNull S state, float partialTick, float yaw, float pitch) {
        if (!(magus instanceof VillagerDataHolder villager) || magus.isInvisible() || magus.isBaby() || !Folk.isMagus(villager.getVillagerData())) {
            return;
        }
        getParentModel().renderToBuffer(pose, buffers.getBuffer(ROBE_GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        head.copyFrom(getParentModel().getHead());
        hat.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(HAT)), light, LivingEntityRenderer.getOverlayCoords(state, 0));
        hat.render(pose, buffers.getBuffer(HAT_GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }
}
