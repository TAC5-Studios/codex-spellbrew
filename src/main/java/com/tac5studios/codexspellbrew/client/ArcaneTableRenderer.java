package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.table.ArcaneTableBlockEntity;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

/** The spellbook floating over the table half. */
final class ArcaneTableRenderer implements BlockEntityRenderer<ArcaneTableBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "textures/entity/arcane_table_book.png");

    private final BookModel book;

    ArcaneTableRenderer(BlockEntityRendererProvider.Context context) {
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
    }

    @Override
    public void render(ArcaneTableBlockEntity table, float partialTick, PoseStack pose, @NotNull MultiBufferSource buffers, int light, int overlay) {
        float time = table.time(partialTick);
        pose.pushPose();
        pose.translate(0.5F, 1.12F + Mth.sin(time * 0.08F) * 0.035F, 0.5F);
        pose.mulPose(Axis.YP.rotation(-table.turn(partialTick)));
        pose.mulPose(Axis.ZP.rotationDegrees(72F));
        float page = table.page(partialTick);
        book.setupAnim(time, leaf(page + 0.25F), leaf(page + 0.75F), table.open(partialTick));
        // Always a little lit, by its own runes.
        int lit = LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light));
        book.renderToBuffer(pose, buffers.getBuffer(RenderType.entitySolid(TEXTURE)), lit, overlay, -1);
        pose.popPose();
    }

    private static float leaf(float page) {
        return Mth.clamp(Mth.frac(page) * 1.6F - 0.3F, 0F, 1F);
    }

    @Override
    public @NotNull AABB getRenderBoundingBox(ArcaneTableBlockEntity table) {
        return new AABB(table.getBlockPos()).expandTowards(0, 1, 0).inflate(0.2);
    }
}
