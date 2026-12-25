package com.tac5studios.codexspellbrew.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tac5studios.codexspellbrew.grimoire.GrimoireLectern;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Function;

/** The Grimoire and the guide book keep their own covers on a lectern. */
@SuppressWarnings("unused") // called by the game
@Mixin(LecternRenderer.class)
public abstract class LecternRendererMixin {
    @Redirect(method = "render(Lnet/minecraft/world/level/block/entity/LecternBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/Material;buffer(Lnet/minecraft/client/renderer/MultiBufferSource;Ljava/util/function/Function;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer codex_spellbrew$ownCover(Material plain, MultiBufferSource buffers, Function<ResourceLocation, RenderType> type, LecternBlockEntity lectern, float partialTick, PoseStack pose, MultiBufferSource source, int light, int overlay) {
        ResourceLocation cover = GrimoireLectern.cover(lectern.getBook());
        return cover == null ? plain.buffer(buffers, type) : buffers.getBuffer(RenderType.entitySolid(cover));
    }
}
