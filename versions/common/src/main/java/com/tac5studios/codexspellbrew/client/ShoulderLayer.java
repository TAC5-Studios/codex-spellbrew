package com.tac5studios.codexspellbrew.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import com.tac5studios.codexspellbrew.compat.SpellLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.wish.Dragon;
import com.tac5studios.codexspellbrew.wish.Shoulders;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

/** Dragonlings sitting on a player's shoulders. */
final class ShoulderLayer extends SpellLayer<PlayerRenderState, PlayerModel> {
    private static final float SIZE = 0.62F;
    private final DragonlingModel model;

    ShoulderLayer(RenderLayerParent<PlayerRenderState, PlayerModel> parent, EntityModelSet models) {
        super(parent);
        model = new DragonlingModel(models.bakeLayer(DragonlingModel.LAYER));
    }

    @Override
    protected void draw(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, @NotNull LivingEntity entity, @NotNull PlayerRenderState state, float partialTick, float headYaw, float headPitch) {
        float limbSwing = state.walkAnimationPos;
        float limbSwingAmount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        if (entity instanceof AbstractClientPlayer player && !player.isInvisible()) {
            sit(pose, buffers, light, player, true, limbSwing, limbSwingAmount, age, headYaw, headPitch, partialTick);
            sit(pose, buffers, light, player, false, limbSwing, limbSwingAmount, age, headYaw, headPitch, partialTick);
        }
    }

    private void sit(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, boolean left, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float partialTick) {
        Dragon dragon = Shoulders.on(player, left);
        if (dragon == null) {
            return;
        }
        // Each looks around at its own pace, and mostly where its owner looks.
        float time = age + (left ? 0 : 137);
        float about = 26 * Mth.sin(time * 0.021F) * Mth.sin(time * 0.0137F);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        double armor = player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0 : 0.065;
        // A flying player lies in the air. Then they hold on to the back of the shoulder and look ahead.
        double flies = player.isFallFlying() ? DragonArt.ease((player.getFallFlyingTicks() + partialTick) / 10.0) : 0;
        pose.translate(left ? 0.375 : -0.375, Mth.lerp(flies, 0.01 - armor, 0.16), Mth.lerp(flies, 0.02, 0.115 + armor));
        pose.mulPose(Axis.XP.rotationDegrees((float) (-90 * flies)));
        pose.scale(SIZE, SIZE, SIZE);
        pose.translate(0, -1.5, 0);
        model.ride(time, headYaw * 0.6F + about, headPitch * 0.5F, Mth.cos(limbSwing * 0.6662F) * Math.min(1, limbSwingAmount), left ? 1 : -1, player.isFallFlying());
        DragonlingRenderer.draw(pose, buffers, light, model, dragon, new WingArt.Hold(player.isFallFlying() ? 0.35 : 0.04 + 0.03 * Math.sin(time * 0.08), player.isFallFlying() ? 6 * Math.sin(time * 0.9) : 0, 0, 1), false);
        pose.popPose();
    }
}
