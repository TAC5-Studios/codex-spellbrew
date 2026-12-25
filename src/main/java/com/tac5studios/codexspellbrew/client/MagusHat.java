package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** The Magus's pointed hat, bent at the tip, and the mask over his nose and mouth. Both follow the head. */
final class MagusHat {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "magus"), "hat");
    static final String HEAD = "head";

    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition head = mesh.getRoot().addOrReplaceChild(HEAD, CubeListBuilder.create()
                .texOffs(0, 36).addBox(-4, -3, -4, 8, 3, 8, new CubeDeformation(0.35F, 0.1F, 0.35F))
                .texOffs(32, 36).addBox(-1, -3, -6, 2, 4, 2, new CubeDeformation(0.4F, 0.15F, 0.4F)), PartPose.ZERO);
        PartDefinition brim = head.addOrReplaceChild("brim", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -1, -7, 14, 1, 14)
                .texOffs(0, 15).addBox(-4.5F, -4, -4.5F, 9, 3, 9), PartPose.offsetAndRotation(0, -6.9F, 0.2F, -0.07F, 0, 0));
        PartDefinition low = brim.addOrReplaceChild("low", CubeListBuilder.create()
                .texOffs(36, 15).addBox(-3.5F, -4, -3.5F, 7, 4, 7), PartPose.offsetAndRotation(0, -3.9F, 0.4F, -0.13F, 0, 0.03F));
        PartDefinition middle = low.addOrReplaceChild("middle", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-2.5F, -4, -2.5F, 5, 4, 5), PartPose.offsetAndRotation(0, -3.8F, 0.5F, -0.24F, 0, 0.06F));
        PartDefinition high = middle.addOrReplaceChild("high", CubeListBuilder.create()
                .texOffs(20, 27).addBox(-1.5F, -3, -1.5F, 3, 3, 3), PartPose.offsetAndRotation(0, -3.7F, 0.5F, -0.42F, 0, 0.10F));
        high.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(32, 27).addBox(-0.5F, -3, -0.5F, 1, 3, 1, new CubeDeformation(0.15F)), PartPose.offsetAndRotation(0, -2.8F, 0.4F, -0.75F, 0, 0.12F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private MagusHat() {
    }
}
