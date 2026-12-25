package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tac5studios.codexspellbrew.grimoire.GrimoireLectern;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternBlock;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternBlockEntity;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/** The book lying open on a material lectern, a little lit by its own runes. */
final class MaterialLecternRenderer implements BlockEntityRenderer<MaterialLecternBlockEntity> {
    private static final int OWN_LIGHT = 11;

    private final BookModel book;

    MaterialLecternRenderer(BlockEntityRendererProvider.Context context) {
        book = new BookModel(context.bakeLayer(ModelLayers.BOOK));
    }

    @Override
    public void render(MaterialLecternBlockEntity lectern, float partialTick, @NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, int overlay) {
        if (lectern.book().isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 1.0625F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-lectern.getBlockState().getValue(MaterialLecternBlock.FACING).getClockWise().toYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(67.5F));
        pose.translate(0, -0.125F, 0);
        float open = lectern.open(partialTick);
        book.setupAnim(0, 0.1F * open, 1 - 0.1F * open, 1.2F * open);
        ResourceLocation cover = GrimoireLectern.cover(lectern.book());
        VertexConsumer ink = cover == null ? EnchantTableRenderer.BOOK_LOCATION.buffer(buffers, RenderType::entitySolid) : buffers.getBuffer(RenderType.entitySolid(cover));
        book.renderToBuffer(pose, ink, LightTexture.pack(Math.max(OWN_LIGHT, LightTexture.block(light)), LightTexture.sky(light)), overlay, -1);
        pose.popPose();
    }
}
