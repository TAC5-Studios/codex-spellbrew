package com.tac5studios.codexspellbrew.tower;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.config.TowerSettings;
import com.tac5studios.codexspellbrew.registry.ModStructures;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Where towers start: on a loose grid of their own, near one in so many villages, or both, as tower.toml says. */
public class NearVillagePlacement extends StructurePlacement {
    public static final MapCodec<NearVillagePlacement> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.intRange(0, Integer.MAX_VALUE).fieldOf("salt").forGetter(NearVillagePlacement::salt)).apply(inst, NearVillagePlacement::new));

    /** Squares of land with one possible place in each. */
    record Grid(int spacing, Pick pick) {
        interface Pick {
            ChunkPos in(int cellX, int cellZ);
        }
    }

    public NearVillagePlacement(int salt) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, salt, Optional.empty());
    }

    static boolean isVillages(Holder<StructureSet> set) {
        return set.value().structures().stream().anyMatch(entry -> entry.structure().is(StructureTags.VILLAGE));
    }

    /** The tower's own place in a square of its grid. */
    private ChunkPos ownIn(long seed, int cellX, int cellZ) {
        int spacing = TowerSettings.spacing;
        int room = Math.max(1, spacing - TowerSettings.separation);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
        random.setLargeFeatureWithSalt(seed, cellX, cellZ, salt());
        return new ChunkPos(cellX * spacing + random.nextInt(room), cellZ * spacing + random.nextInt(room));
    }

    /** This chunk is a place for a tower that stands on its own, not one that belongs to a village. */
    boolean onItsOwn(long seed, int x, int z) {
        if (!TowerSettings.randomPlacement) {
            return false;
        }
        ChunkPos own = ownIn(seed, Math.floorDiv(x, TowerSettings.spacing), Math.floorDiv(z, TowerSettings.spacing));
        return own.x == x && own.z == z;
    }

    private boolean byVillage(ChunkGeneratorStructureState state, int x, int z) {
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (set.value().placement() != this && isVillages(set) && set.value().placement().isStructureChunk(state, x, z)) {
                RandomSource roll = RandomSource.create(state.getLevelSeed() ^ salt() ^ x * 341873128712L ^ z * 132897987541L);
                int[] many = TowerSettings.villagesPerTower;
                return roll.nextInt(many[0] + roll.nextInt(many[1] - many[0] + 1)) == 0;
            }
        }
        return false;
    }

    /** Every grid that can hold a place for a tower right now, for searches. */
    List<Grid> grids(ChunkGeneratorStructureState state) {
        long seed = state.getLevelSeed();
        List<Grid> out = new ArrayList<>();
        if (TowerSettings.randomPlacement) {
            out.add(new Grid(TowerSettings.spacing, (x, z) -> ownIn(seed, x, z)));
        }
        if (TowerSettings.nearVillages) {
            for (Holder<StructureSet> set : state.possibleStructureSets()) {
                if (isVillages(set) && set.value().placement() instanceof RandomSpreadStructurePlacement spread) {
                    out.add(new Grid(spread.spacing(), (x, z) -> spread.getPotentialStructureChunk(seed, x * spread.spacing(), z * spread.spacing())));
                }
            }
        }
        return out;
    }

    @Override
    protected boolean isPlacementChunk(@NotNull ChunkGeneratorStructureState state, int x, int z) {
        return TowerSettings.towers && (onItsOwn(state.getLevelSeed(), x, z) || TowerSettings.nearVillages && byVillage(state, x, z));
    }

    @Override
    public @NotNull StructurePlacementType<?> type() {
        return ModStructures.NEAR_VILLAGE.get();
    }
}
