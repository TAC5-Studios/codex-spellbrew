package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.warp.WarpPadBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.TriState;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.tac5studios.codexspellbrew.registry.ModBlocks.LECTERN;
import static com.tac5studios.codexspellbrew.registry.ModBlocks.WARP_PAD;

/** Draws a warp pad or a lectern in whatever it is made of: every face that shows plain stone in the model file gets the material's own texture instead. */
@SuppressWarnings({"resource", "deprecation"}) // sprites are the game's to close
final class PadModel5 extends DelegateBlockStateModel {

    private PadModel5(BlockStateModel plain) {
        super(plain);
    }

    static void wrap(ModelEvent.ModifyBakingResult event) {
        for (Map.Entry<BlockState, BlockStateModel> entry : event.getBakingResult().blockStateModels().entrySet()) {
            if (entry.getKey().is(WARP_PAD.get()) || entry.getKey().is(LECTERN.get())) {
                entry.setValue(new PadModel5(entry.getValue()));
            }
        }
    }

    private static TextureAtlasSprite face(Block material) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(material.defaultBlockState());
        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(0), parts);
        for (BlockStateModelPart part : parts) {
            if (!part.getQuads(Direction.UP).isEmpty()) {
                return part.getQuads(Direction.UP).getFirst().materialInfo().sprite();
            }
        }
        return model.particleMaterial().sprite();
    }

    private static Block material(BlockAndTintGetter level, BlockPos pos) {
        Block here = level.getModelData(pos).get(WarpPadBlockEntity.MATERIAL);
        return here == null ? Blocks.STONE : here;
    }

    static List<BakedQuad> dress(List<BakedQuad> quads, Block material) {
        TextureAtlasSprite plain = face(Blocks.STONE);
        TextureAtlasSprite wanted = face(material);
        List<BakedQuad> out = new ArrayList<>();
        for (BakedQuad quad : quads) {
            out.add(quad.materialInfo().sprite().contents().name().equals(plain.contents().name()) ? swap(quad, wanted) : quad);
        }
        return out;
    }

    private static BakedQuad swap(BakedQuad quad, TextureAtlasSprite to) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                move(quad, quad.packedUV0(), to), move(quad, quad.packedUV1(), to), move(quad, quad.packedUV2(), to), move(quad, quad.packedUV3(), to),
                quad.direction(), new BakedQuad.MaterialInfo(to, info.layer(), info.itemRenderType(), info.tintIndex(), info.shade(), info.lightEmission(), info.ambientOcclusion()), quad.bakedNormals(), quad.bakedColors());
    }

    private static long move(BakedQuad quad, long spot, TextureAtlasSprite to) {
        TextureAtlasSprite from = quad.materialInfo().sprite();
        return UVPair.pack(to.getU((UVPair.unpackU(spot) - from.getU0()) / (from.getU1() - from.getU0())), to.getV((UVPair.unpackV(spot) - from.getV0()) / (from.getV1() - from.getV0())));
    }

    @Override
    public void collectParts(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull RandomSource random, @NotNull List<BlockStateModelPart> parts) {
        Block material = material(level, pos);
        List<BlockStateModelPart> plain = new ArrayList<>();
        delegate.collectParts(level, pos, state, random, plain);
        for (BlockStateModelPart part : plain) {
            parts.add(new Part(part, material, new ConcurrentHashMap<>()));
        }
    }

    @Override
    public Material.@NotNull Baked particleMaterial(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return new Material.Baked(face(material(level, pos)), false);
    }

    private record Part(BlockStateModelPart plain, Block material, Map<String, List<BakedQuad>> dressed) implements BlockStateModelPart {
        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable Direction side) {
            return dressed.computeIfAbsent(String.valueOf(side), key -> dress(plain.getQuads(side), material));
        }

        @Override
        public boolean useAmbientOcclusion() {
            return plain.useAmbientOcclusion();
        }

        @Override
        public @NotNull TriState ambientOcclusion() {
            return plain.ambientOcclusion();
        }

        @Override
        public Material.@NotNull Baked particleMaterial() {
            return new Material.Baked(face(material), false);
        }

        @Override
        @BakedQuad.MaterialFlags
        public int materialFlags() {
            return plain.materialFlags();
        }
    }
}
