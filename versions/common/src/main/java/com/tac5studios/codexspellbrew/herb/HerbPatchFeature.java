package com.tac5studios.codexspellbrew.herb;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.config.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.Optional;

/** A small wild patch of one herb. With a structure set, it only grows inside that structure. */
public class HerbPatchFeature extends Feature<HerbPatchFeature.Config> {
    /**
     * @param count      most plants in a patch
     * @param spread     how far they stand from the middle
     * @param drop       how far down to look for ground
     * @param structure  only inside this structure
     * @param onePerCity percent of these structures that get a single plant, 0 for normal patches
     */
    public record Config(Block herb, int count, int spread, int drop, Optional<ResourceKey<Structure>> structure, int onePerCity) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("herb").forGetter(Config::herb),
                Codec.intRange(1, 64).fieldOf("count").forGetter(Config::count),
                Codec.intRange(0, 7).fieldOf("spread").forGetter(Config::spread),
                Codec.intRange(1, 64).fieldOf("drop").forGetter(Config::drop),
                ResourceKey.codec(Registries.STRUCTURE).optionalFieldOf("structure").forGetter(Config::structure),
                Codec.intRange(0, 100).optionalFieldOf("one_per_structure_chance", 0).forGetter(Config::onePerCity)
        ).apply(inst, Config::new));
    }

    private static final int TRIES_PER_PLANT = 4;
    private static final int SINGLE_TRIES = 400;

    public HerbPatchFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        Config config = context.config();
        if (!Features.wildHerbs || !(config.herb instanceof HerbBlock herb)) {
            return false;
        }
        return config.structure.map(structure -> placeInStructure(context, herb, structure))
                .orElseGet(() -> patch(context.level(), context.random(), context.origin(), herb, config, null) > 0);
    }

    private static int patch(WorldGenLevel level, RandomSource random, BlockPos middle, HerbBlock herb, Config config, BoundingBox inside) {
        int wanted = 1 + random.nextInt(config.count);
        int planted = 0;
        for (int i = 0; i < wanted * TRIES_PER_PLANT && planted < wanted; i++) {
            BlockPos at = middle.offset(random.nextInt(2 * config.spread + 1) - config.spread, 0, random.nextInt(2 * config.spread + 1) - config.spread);
            if (plant(level, at, herb, config.drop, inside, false)) {
                planted++;
            }
        }
        return planted;
    }

    /** Looks for ground from a little above the spot downwards. */
    private static boolean plant(WorldGenLevel level, BlockPos from, HerbBlock herb, int drop, BoundingBox inside, boolean bringSculk) {
        BlockState plant = herb.wild();
        BlockPos.MutableBlockPos at = from.mutable().move(0, 3, 0);
        for (int i = 0; i < drop + 3; i++) {
            at.move(0, -1, 0);
            if (level.isOutsideBuildHeight(at.getY() - 1)) {
                return false;
            }
            if (level.isEmptyBlock(at) && !level.isEmptyBlock(at.below())) {
                if (inside != null && !inside.isInside(at)) {
                    continue;
                }
                if (bringSculk && level.getBlockState(at.below()).is(BlockTags.SCULK_REPLACEABLE)) {
                    level.setBlock(at.below(), Blocks.SCULK.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                if (plant.canSurvive(level, at)) {
                    level.setBlock(at, plant, Block.UPDATE_CLIENTS);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean placeInStructure(FeaturePlaceContext<Config> context, HerbBlock herb, ResourceKey<Structure> key) {
        Config config = context.config();
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(key);
        if (structure == null) {
            return false;
        }
        StructureManager structures = level.getLevel().structureManager();
        if (level instanceof WorldGenRegion region) {
            structures = structures.forWorldGenRegion(region);
        }
        ChunkPos chunk = new ChunkPos(context.origin());
        for (StructureStart start : structures.startsForStructure(chunk, structure::equals)) {
            BoundingBox box = start.getBoundingBox();
            if (config.onePerCity > 0) {
                // Rolled from the structure's own place, so every chunk of it agrees on the answer.
                RandomSource roll = RandomSource.create(level.getSeed() ^ start.getChunkPos().toLong() * 0x9E3779B97F4A7C15L);
                ChunkPos lucky = new ChunkPos(start.getChunkPos().x + roll.nextInt(3) - 1, start.getChunkPos().z + roll.nextInt(3) - 1);
                if (roll.nextInt(100) >= config.onePerCity || !lucky.equals(chunk)) {
                    continue;
                }
                for (int i = 0; i < SINGLE_TRIES; i++) {
                    // No sculk found in the first half: it grows a patch of its own on the bare floor.
                    if (plant(level, somewhere(chunk, box, random), herb, config.drop, box, i >= SINGLE_TRIES / 2)) {
                        return true;
                    }
                }
            } else if (patch(level, random, somewhere(chunk, box, random), herb, config, box) > 0) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos somewhere(ChunkPos chunk, BoundingBox box, RandomSource random) {
        return new BlockPos(chunk.getMinBlockX() + random.nextInt(16), box.minY() + random.nextInt(Math.max(1, box.getYSpan())), chunk.getMinBlockZ() + random.nextInt(16));
    }
}
