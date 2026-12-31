package com.tac5studios.codexspellbrew.mixin;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import com.tac5studios.codexspellbrew.compat.Seen;
import com.tac5studios.codexspellbrew.item.ArcanePotionItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Raises the bottle to the mouth while drinking an Arcane Cauldron potion. The game only animates drinking in first person. */
@SuppressWarnings("unused") // called by the game
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow
    @Final
    public ModelPart head;
    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void spellbrew$drink(HumanoidRenderState state, CallbackInfo ci) {
        if (!(Seen.in(state) instanceof LivingEntity entity) || !entity.isUsingItem() || !(entity.getUseItem().getItem() instanceof ArcanePotionItem)) {
            return;
        }
        boolean right = entity.getUsedItemHand() == InteractionHand.MAIN_HAND == (entity.getMainArm() == HumanoidArm.RIGHT);
        ModelPart arm = right ? rightArm : leftArm;
        float raised = Mth.clamp(entity.getTicksUsingItem() / 5F, 0F, 1F);
        float sip = raised * 0.06F * Mth.sin(state.ageInTicks * 1.1F);
        arm.xRot = Mth.lerp(raised, arm.xRot, Mth.clamp(head.xRot, -0.9F, 0.9F) * 0.8F - 1.55F + sip);
        arm.yRot = Mth.lerp(raised, arm.yRot, head.yRot + (right ? -0.55F : 0.55F));
        arm.zRot = Mth.lerp(raised, arm.zRot, 0F);
    }
}
