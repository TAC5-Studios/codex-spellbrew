package com.tac5studios.codexspellbrew.tower;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.config.TowerSettings;
import com.tac5studios.codexspellbrew.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/** A Magus tower with its greenhouse behind it: on its own in a biome that suits it, or in a ring around a village with its door toward the houses. */
public class TowerStructure extends Structure {
    public static final MapCodec<TowerStructure> CODEC = simpleCodec(TowerStructure::new);
    private static final int TRIES = 9;
    private static final int[][] SAMPLES = {{0, 0}, {11, 11}, {11, -11}, {-11, 11}, {-11, -11}};
    /** A closer look, out to the edge of the mound. */
    static final int[][] MANY_SAMPLES = {{0, 0}, {11, 0}, {-11, 0}, {0, 11}, {0, -11}, {20, 0}, {-20, 0}, {0, 20}, {0, -20}, {14, 14}, {14, -14}, {-14, 14}, {-14, -14}};
    private static final int STEEPEST = 16;
    private static final int STEEPEST_ALONE = 8;
    /** How far a tower on its own may move from the middle of its chunk to find level ground. */
    static final int[] AROUND_ITSELF = {0, 48};
    /** Chunks between a tower on its own and the middle of any village. */
    private static final int FROM_VILLAGES = 12;

    public TowerStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected @NotNull Optional<GenerationStub> findGenerationPoint(@NotNull GenerationContext context) {
        int vx = context.chunkPos().getMiddleBlockX();
        int vz = context.chunkPos().getMiddleBlockZ();
        Land land = new Land(context.registryAccess(), context.chunkGenerator(), context.randomState(), context.heightAccessor(), context.seed());
        boolean alone = land.onItsOwn(context.chunkPos());
        Optional<VillageStyle> village = alone ? Optional.empty() : land.village(vx, vz);
        if (alone ? land.besideVillage(context.chunkPos()) : village.isEmpty()) {
            return Optional.empty();
        }
        RandomSource random = context.random();
        double first = random.nextDouble() * Math.PI * 2;
        int[] range = alone ? AROUND_ITSELF : TowerSettings.distance;
        int best = Integer.MAX_VALUE;
        BlockPos spot = null;
        VillageStyle chosen = null;
        for (int i = 0; i < TRIES; i++) {
            double angle = first + Math.PI * 2 * i / TRIES;
            int far = Mth.nextInt(random, range[0], range[1]);
            int x = vx + (int) Math.round(Math.cos(angle) * far);
            int z = vz + (int) Math.round(Math.sin(angle) * far);
            Optional<VillageStyle> style = alone ? VillageStyle.of(land.biome(x, z)) : village;
            if (style.isEmpty()) {
                continue;
            }
            int[] lay = land.lay(x, z, SAMPLES);
            if (lay[0] >= context.chunkGenerator().getSeaLevel() && lay[1] - lay[0] < best) {
                best = lay[1] - lay[0];
                spot = new BlockPos(x, lay[2], z);
                chosen = style.get();
            }
        }
        if (spot == null || best > (alone ? STEEPEST_ALONE : STEEPEST)) {
            return Optional.empty();
        }
        BlockPos middle = spot;
        VillageStyle style = chosen;
        long seed = random.nextLong();
        Rotation turn = alone ? facing(seed) : facing(context.chunkPos(), middle);
        return Optional.of(new GenerationStub(middle, builder -> pieces(builder, context, style, middle, turn, seed)));
    }

    /** Any way at all, for a tower with no houses to look at. */
    static Rotation facing(long seed) {
        return Rotation.values()[Math.floorMod(seed >> 8, 4)];
    }

    /** Turns the door, which faces south in a plan, toward the village. */
    static Rotation facing(ChunkPos village, BlockPos tower) {
        int dx = village.getMiddleBlockX() - tower.getX();
        int dz = village.getMiddleBlockZ() - tower.getZ();
        if (Math.abs(dx) > Math.abs(dz)) {
            return dx > 0 ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90;
        }
        return dz > 0 ? Rotation.NONE : Rotation.CLOCKWISE_180;
    }

    private static int ground(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    private static void pieces(StructurePiecesBuilder builder, GenerationContext context, VillageStyle style, BlockPos ground, Rotation turn, long seed) {
        TowerPlan plan = TowerPlan.tower(seed, style);
        builder.addPiece(new TowerPiece(seed, style, ground.above(plan.mound), turn, false));
        BlockPos beside = greenhouseAt(seed).rotate(turn).offset(ground.getX(), 0, ground.getZ());
        int y = ground(context, beside.getX(), beside.getZ());
        if (y >= context.chunkGenerator().getSeaLevel() && Math.abs(y - ground.getY()) < STEEPEST) {
            builder.addPiece(new TowerPiece(seed, style, new BlockPos(beside.getX(), y, beside.getZ()), turn, true));
        }
    }

    /** Behind the tower, to one side. */
    static BlockPos greenhouseAt(long seed) {
        return new BlockPos((seed & 1) == 0 ? 20 : -20, 0, -16);
    }

    /** What the world would generate somewhere, without generating it. */
    record Land(RegistryAccess registries, ChunkGenerator generator, RandomState noise, LevelHeightAccessor heights, long seed) {
        Holder<Biome> biome(int x, int z) {
            int y = generator.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, noise);
            return generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), noise.sampler());
        }

        /** Lowest and highest ground where a tower would stand, and the average, as the world was shaped before anything grew on it. */
        int[] lay(int x, int z, int[][] samples) {
            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            int sum = 0;
            for (int[] at : samples) {
                int y = generator.getFirstOccupiedHeight(x + at[0], z + at[1], Heightmap.Types.OCEAN_FLOOR_WG, heights, noise);
                low = Math.min(low, y);
                high = Math.max(high, y);
                sum += y;
            }
            return new int[]{low, high, Math.round(sum / (float) samples.length)};
        }

        boolean onItsOwn(ChunkPos chunk) {
            return registries.lookupOrThrow(Registries.STRUCTURE_SET).stream()
                    .anyMatch(set -> set.placement() instanceof NearVillagePlacement towers && towers.onItsOwn(seed, chunk.x, chunk.z));
        }

        /** The village that belongs to this chunk, if its biome lets one stand here. */
        Optional<VillageStyle> village(int x, int z) {
            Holder<Biome> biome = biome(x, z);
            for (Holder<StructureSet> set : registries.lookupOrThrow(Registries.STRUCTURE_SET).listElements().toList()) {
                for (StructureSet.StructureSelectionEntry entry : set.value().structures()) {
                    if (entry.structure().is(StructureTags.VILLAGE) && entry.structure().value().biomes().contains(biome)) {
                        String name = entry.structure().unwrapKey().map(key -> key.location().getPath()).orElse("");
                        return Optional.of(style(name, biome));
                    }
                }
            }
            return Optional.empty();
        }

        /** A village stands, or will stand, too close for a tower that is meant to be alone. */
        boolean besideVillage(ChunkPos chunk) {
            for (Holder<StructureSet> set : registries.lookupOrThrow(Registries.STRUCTURE_SET).listElements().toList()) {
                if (!(set.value().placement() instanceof RandomSpreadStructurePlacement spread) || !NearVillagePlacement.isVillages(set)) {
                    continue;
                }
                int wide = spread.spacing();
                for (int cx = Math.floorDiv(chunk.x - FROM_VILLAGES, wide); cx <= Math.floorDiv(chunk.x + FROM_VILLAGES, wide); cx++) {
                    for (int cz = Math.floorDiv(chunk.z - FROM_VILLAGES, wide); cz <= Math.floorDiv(chunk.z + FROM_VILLAGES, wide); cz++) {
                        ChunkPos village = spread.getPotentialStructureChunk(seed, cx * wide, cz * wide);
                        if (village.getChessboardDistance(chunk) <= FROM_VILLAGES && village(village.getMiddleBlockX(), village.getMiddleBlockZ()).isPresent()) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }
    }

    static VillageStyle style(String village, Holder<Biome> biome) {
        for (VillageStyle style : VillageStyle.values()) {
            if (village.contains(style.getSerializedName())) {
                return style;
            }
        }
        // Another mod's village: go by the land it stands on.
        if (biome.is(Tags.Biomes.IS_SNOWY)) {
            return VillageStyle.SNOWY;
        }
        if (biome.is(BiomeTags.IS_TAIGA)) {
            return VillageStyle.TAIGA;
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return VillageStyle.SAVANNA;
        }
        return biome.is(Tags.Biomes.IS_DESERT) || biome.is(BiomeTags.IS_BADLANDS) ? VillageStyle.DESERT : VillageStyle.PLAINS;
    }

    /** Raises a tower right here, greenhouse included. Returns what was built. */
    public static String raise(ServerLevel level, BlockPos ground, VillageStyle style, long seed) {
        TowerPlan plan = TowerPlan.tower(seed, style);
        BlockPos middle = ground.above(plan.mound);
        TowerBuilder.build(level, plan, style, middle, Rotation.NONE, BoundingBox.infinite(), seed);
        TowerBuilder.settle(level, plan, middle, Rotation.NONE);
        TowerPlan glass = TowerPlan.greenhouse(seed, style);
        BlockPos beside = greenhouseAt(seed).offset(ground);
        TowerBuilder.build(level, glass, style, beside, Rotation.NONE, BoundingBox.infinite(), seed);
        TowerBuilder.settle(level, glass, beside, Rotation.NONE);
        TowerBuilder.scatterRuneleaf(level, middle, plan.radius + 5, 24, BoundingBox.infinite(), seed);
        return plan.describe();
    }

    @Override
    public @NotNull StructureType<?> type() {
        return ModStructures.MAGUS_TOWER.get();
    }
}
