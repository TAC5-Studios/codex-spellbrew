package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.warp.WarpPadBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Draws a warp pad or a lectern in whatever it is made of: every face that shows plain stone in the model file gets the material's own texture instead. */
@SuppressWarnings("resource") // sprites are the game's to close
final class PadModel extends BakedModelWrapper<BakedModel> {
    private static final Set<String> MATERIAL_BLOCKS = Set.of("warp_pad", "lectern");
    private static final int FLOATS = 8;
    private static final int U = 4;

    private final Block fixed;
    private final Map<Block, Map<String, List<BakedQuad>>> dressed = new ConcurrentHashMap<>();
    private final Map<Block, PadModel> items = new ConcurrentHashMap<>();

    private PadModel(BakedModel plain, @Nullable Block fixed) {
        super(plain);
        this.fixed = fixed;
    }

    static void wrap(ModelEvent.ModifyBakingResult event) {
        for (Map.Entry<ModelResourceLocation, BakedModel> entry : event.getModels().entrySet()) {
            if (entry.getKey().id().getNamespace().equals(CodexSpellbrew.MOD_ID) && MATERIAL_BLOCKS.contains(entry.getKey().id().getPath())) {
                entry.setValue(new PadModel(entry.getValue(), null));
            }
        }
    }

    private static TextureAtlasSprite face(Block material) {
        BlockState state = material.defaultBlockState();
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        List<BakedQuad> top = model.getQuads(state, Direction.UP, RandomSource.create(0), ModelData.EMPTY, null);
        return top.isEmpty() ? model.getParticleIcon(ModelData.EMPTY) : top.getFirst().getSprite();
    }

    private Block material(ModelData data) {
        Block here = data.get(WarpPadBlockEntity.MATERIAL);
        return fixed != null ? fixed : here != null ? here : Blocks.STONE;
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource random, @NotNull ModelData data, @Nullable RenderType layer) {
        Block material = material(data);
        return dressed.computeIfAbsent(material, m -> new ConcurrentHashMap<>()).computeIfAbsent(side + "/" + layer, key -> {
            TextureAtlasSprite plain = face(Blocks.STONE);
            TextureAtlasSprite wanted = face(material);
            List<BakedQuad> out = new ArrayList<>();
            for (BakedQuad quad : originalModel.getQuads(state, side, random, ModelData.EMPTY, layer)) {
                out.add(quad.getSprite().contents().name().equals(plain.contents().name()) ? swap(quad, wanted) : quad);
            }
            return out;
        });
    }

    private static BakedQuad swap(BakedQuad quad, TextureAtlasSprite to) {
        TextureAtlasSprite from = quad.getSprite();
        int[] points = quad.getVertices().clone();
        for (int i = 0; i + FLOATS <= points.length; i += FLOATS) {
            points[i + U] = Float.floatToRawIntBits(to.getU(from.getUOffset(Float.intBitsToFloat(points[i + U]))));
            points[i + U + 1] = Float.floatToRawIntBits(to.getV(from.getVOffset(Float.intBitsToFloat(points[i + U + 1]))));
        }
        return new BakedQuad(points, quad.getTintIndex(), quad.getDirection(), to, quad.isShade(), quad.hasAmbientOcclusion());
    }

    /** The way items ask for their faces. */
    @Override
    public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource random) {
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon() {
        return getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon(@NotNull ModelData data) {
        return face(material(data));
    }

    @Override
    public @NotNull BakedModel applyTransform(@NotNull net.minecraft.world.item.ItemDisplayContext context, com.mojang.blaze3d.vertex.@NotNull PoseStack pose, boolean leftHand) {
        originalModel.applyTransform(context, pose, leftHand);
        return this;
    }

    @Override
    public @NotNull List<BakedModel> getRenderPasses(@NotNull ItemStack stack, boolean fabulous) {
        return List.of(this);
    }

    @Override
    public @NotNull ItemOverrides getOverrides() {
        return new ItemOverrides() {
            @Override
            public BakedModel resolve(@NotNull BakedModel model, @NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed) {
                return items.computeIfAbsent(stack.getOrDefault(ModComponents.MATERIAL.get(), Blocks.STONE), block -> new PadModel(originalModel, block));
            }
        };
    }
}
