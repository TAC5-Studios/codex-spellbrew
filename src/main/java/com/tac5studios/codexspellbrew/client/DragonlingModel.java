package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Dragonling;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/** A dragon hatchling: big head, round belly, stubby legs and a long tail. The wings are drawn on their own. */
final class DragonlingModel extends HierarchicalModel<Dragonling> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "dragonling"), "main");
    private static final float RAD = Mth.DEG_TO_RAD;

    private final ModelPart root;
    final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailEnd;
    private final ModelPart[] legs;

    DragonlingModel(ModelPart root) {
        // The fins have no thickness, so only the side that faces the camera may be drawn.
        super(RenderType::entityCutout);
        this.root = root;
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        tailMiddle = tail.getChild("middle");
        tailEnd = tailMiddle.getChild("end");
        legs = new ModelPart[] {body.getChild("front_left"), body.getChild("front_right"), body.getChild("back_left"), body.getChild("back_right")};
    }

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -2.5F, -4, 5, 5, 8)
                .texOffs(44, 0).addBox(0, -4.5F, -4, 0, 2, 8), PartPose.offset(0, 18.5F, 0));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 13).addBox(-1.5F, -4, -1.5F, 3, 5, 3), PartPose.offset(0, -1.2F, -3.2F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-2.5F, -4, -3.5F, 5, 4, 5)
                .texOffs(26, 9).addBox(-1.5F, -2, -6.5F, 3, 2, 3), PartPose.offset(0, -3, 0));
        head.addOrReplaceChild("horn_left", CubeListBuilder.create().texOffs(0, 21).addBox(-0.5F, -0.5F, 0, 1, 1, 4), PartPose.offsetAndRotation(1.6F, -3.6F, 0.8F, 32 * RAD, 14 * RAD, 0));
        head.addOrReplaceChild("horn_right", CubeListBuilder.create().texOffs(0, 21).mirror().addBox(-0.5F, -0.5F, 0, 1, 1, 4), PartPose.offsetAndRotation(-1.6F, -3.6F, 0.8F, 32 * RAD, -14 * RAD, 0));
        head.addOrReplaceChild("ear_left", CubeListBuilder.create().texOffs(10, 21).addBox(0, -1.5F, 0, 0, 3, 4), PartPose.offsetAndRotation(2.5F, -2, 0.4F, 0, 42 * RAD, 0));
        head.addOrReplaceChild("ear_right", CubeListBuilder.create().texOffs(10, 21).addBox(0, -1.5F, 0, 0, 3, 4), PartPose.offsetAndRotation(-2.5F, -2, 0.4F, 0, -42 * RAD, 0));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(12, 13).addBox(-1.5F, -1.5F, 0, 3, 3, 5, new CubeDeformation(-0.05F)), PartPose.offset(0, -0.6F, 3.4F));
        PartDefinition middle = tail.addOrReplaceChild("middle", CubeListBuilder.create().texOffs(28, 14).addBox(-1, -1, 0, 2, 2, 5), PartPose.offset(0, 0, 4.6F));
        middle.addOrReplaceChild("end", CubeListBuilder.create()
                .texOffs(42, 14).addBox(-0.5F, -0.5F, 0, 1, 1, 4)
                .texOffs(18, 21).addBox(-2, 0, 2.5F, 4, 0, 5), PartPose.offset(0, 0, 4.6F));
        leg(body, "front_left", 1.6F, -2.6F);
        leg(body, "front_right", -1.6F, -2.6F);
        leg(body, "back_left", 1.6F, 2.6F);
        leg(body, "back_right", -1.6F, 2.6F);
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void leg(PartDefinition body, String name, float x, float z) {
        body.addOrReplaceChild(name, CubeListBuilder.create().texOffs(40, 21).addBox(-1, -0.5F, -1, 2, 4, 2), PartPose.offset(x, 2, z));
    }

    @Override
    public @NotNull ModelPart root() {
        return root;
    }

    /** Like a cat: the back low, the front up. */
    private void sit(float sway) {
        body.xRot = -34 * RAD;
        body.y += 1.1F;
        neck.xRot = 40 * RAD;
        legs[0].xRot = 34 * RAD;
        legs[1].xRot = 34 * RAD;
        legs[2].xRot = -50 * RAD;
        legs[3].xRot = -50 * RAD;
        tail.xRot = 34 * RAD;
        tail.yRot = 0.45F + sway * 0.05F;
        tailMiddle.yRot = 0.75F;
        tailEnd.yRot = 0.7F + sway * 0.12F;
    }

    /**
     * On a shoulder.
     *
     * @param step   the owner's stride, from -1 to 1
     * @param side   1 on the left, -1 on the right
     * @param ducked flat against the wind when its owner flies
     */
    void ride(float age, float headYaw, float headPitch, float step, int side, boolean ducked) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float sway = Mth.sin(age * 0.09F);
        sit(sway);
        if (ducked) {
            body.xRot = 0;
            body.y += 1.4F;
            neck.xRot = 62 * RAD;
            head.xRot = -58 * RAD;
            for (ModelPart leg : legs) {
                leg.xRot = 70 * RAD;
            }
            tail.xRot = 0;
            tail.yRot = sway * 0.1F;
            tailMiddle.yRot = sway * 0.15F;
            tailEnd.yRot = sway * 0.2F;
            return;
        }
        head.yRot = headYaw * RAD * 0.7F;
        neck.yRot = headYaw * RAD * 0.3F;
        head.xRot = headPitch * RAD;
        // It balances with its tail, which hangs down over the owner's back.
        body.zRot = step * 0.07F;
        tail.xRot = 4 * RAD;
        tail.yRot = side * 0.12F - step * 0.12F;
        tailMiddle.xRot = -34 * RAD;
        tailMiddle.yRot = sway * 0.08F;
        tailEnd.xRot = -30 * RAD;
        tailEnd.yRot = sway * 0.2F;
    }

    @Override
    public void setupAnim(@NotNull Dragonling small, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean flies = small.isFlying();
        boolean sits = small.isInSittingPose();
        float sway = Mth.sin(age * 0.09F);
        head.yRot = headYaw * RAD * 0.7F;
        neck.yRot = headYaw * RAD * 0.3F;
        head.xRot = headPitch * RAD;
        neck.xRot = 18 * RAD;
        tail.yRot = sway * 0.16F;
        tailMiddle.yRot = Mth.sin(age * 0.09F - 0.7F) * 0.24F;
        tailEnd.yRot = Mth.sin(age * 0.09F - 1.4F) * 0.32F;
        tail.xRot = -10 * RAD;
        if (sits) {
            sit(sway);
        } else if (flies) {
            body.y += -2 + Mth.sin(age * 0.45F) * 0.7F;
            body.xRot = Math.min(0.35F, limbSwingAmount * 0.5F);
            neck.xRot = 26 * RAD - body.xRot;
            for (ModelPart leg : legs) {
                leg.xRot = 48 * RAD + sway * 0.08F;
            }
            tail.xRot = -4 * RAD + Mth.sin(age * 0.45F - 1) * 0.08F;
            tailMiddle.xRot = Mth.sin(age * 0.45F - 2) * 0.12F;
        } else {
            for (int i = 0; i < legs.length; i++) {
                legs[i].xRot = Mth.cos(limbSwing * 1.3F + (i == 0 || i == 3 ? 0 : Mth.PI)) * 1.1F * limbSwingAmount;
            }
        }
    }
}
