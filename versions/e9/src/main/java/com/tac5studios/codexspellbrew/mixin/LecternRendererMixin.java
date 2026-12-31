package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.compat.Covered;
import com.tac5studios.codexspellbrew.grimoire.GrimoireLectern;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.client.renderer.blockentity.state.LecternRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Grimoire and the guide book keep their own covers on a lectern. */
@SuppressWarnings("unused") // called by the game
@Mixin(LecternRenderer.class)
public abstract class LecternRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/level/block/entity/LecternBlockEntity;Lnet/minecraft/client/renderer/blockentity/state/LecternRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V", at = @At("TAIL"))
    private void codex_spellbrew$look(LecternBlockEntity lectern, LecternRenderState state, float partialTick, Vec3 eye, ModelFeatureRenderer.CrumblingOverlay cracks, CallbackInfo ci) {
        ((Covered) state).spellbrew$cover(GrimoireLectern.cover(lectern.getBook()));
    }

    @Redirect(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/LecternRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private <S> void codex_spellbrew$ownCover(SubmitNodeCollector out, Model<? super S> book, S pages, PoseStack pose, RenderType plain, int light, int overlay, int color, TextureAtlasSprite sprite, int outline,
                                              ModelFeatureRenderer.CrumblingOverlay cracks, LecternRenderState state, PoseStack whole, SubmitNodeCollector same, CameraRenderState camera) {
        ResourceLocation cover = ((Covered) state).spellbrew$cover();
        out.submitModel(book, pages, pose, cover == null ? plain : RenderType.entitySolid(cover), light, overlay, color, cover == null ? sprite : null, outline, cracks);
    }
}
