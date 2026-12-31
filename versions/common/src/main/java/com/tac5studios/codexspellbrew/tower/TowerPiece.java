package com.tac5studios.codexspellbrew.tower;

import com.tac5studios.codexspellbrew.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jetbrains.annotations.NotNull;

/** The tower itself, or its greenhouse. Only the seed is saved; the blocks are worked out again from it. */
public class TowerPiece extends StructurePiece {
    static final int WILD_OUTER = 24;

    private final long seed;
    private final VillageStyle style;
    private final BlockPos origin;
    private final Rotation turn;
    private final boolean greenhouse;
    private volatile TowerPlan plan;

    TowerPiece(long seed, VillageStyle style, BlockPos origin, Rotation turn, boolean greenhouse) {
        this(seed, style, origin, turn, greenhouse, greenhouse ? TowerPlan.greenhouse(seed, style) : TowerPlan.tower(seed, style));
    }

    private TowerPiece(long seed, VillageStyle style, BlockPos origin, Rotation turn, boolean greenhouse, TowerPlan plan) {
        super(ModStructures.TOWER_PIECE.get(), 0, around(plan, origin, turn));
        this.seed = seed;
        this.style = style;
        this.origin = origin;
        this.turn = turn;
        this.greenhouse = greenhouse;
        this.plan = plan;
    }

    public TowerPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.TOWER_PIECE.get(), tag);
        seed = tag.getLong("seed");
        style = VillageStyle.values()[Math.floorMod(tag.getInt("style"), VillageStyle.values().length)];
        origin = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        turn = Rotation.values()[Math.floorMod(tag.getInt("turn"), Rotation.values().length)];
        greenhouse = tag.getBoolean("greenhouse");
    }

    private static BoundingBox around(TowerPlan plan, BlockPos origin, Rotation turn) {
        int[] size = plan.bounds();
        return BoundingBox.fromCorners(TowerBuilder.at(new BlockPos(size[0], size[1], size[2]), origin, turn), TowerBuilder.at(new BlockPos(size[3], size[4], size[5]), origin, turn));
    }

    @Override
    protected void addAdditionalSaveData(@NotNull StructurePieceSerializationContext context, @NotNull CompoundTag tag) {
        tag.putLong("seed", seed);
        tag.putInt("style", style.ordinal());
        tag.putInt("x", origin.getX());
        tag.putInt("y", origin.getY());
        tag.putInt("z", origin.getZ());
        tag.putInt("turn", turn.ordinal());
        tag.putBoolean("greenhouse", greenhouse);
    }

    boolean greenhouse() {
        return greenhouse;
    }

    BlockPos middle() {
        return origin;
    }

    private TowerPlan plan() {
        TowerPlan ready = plan;
        if (ready == null) {
            ready = greenhouse ? TowerPlan.greenhouse(seed, style) : TowerPlan.tower(seed, style);
            plan = ready;
        }
        return ready;
    }

    @Override
    public void postProcess(@NotNull WorldGenLevel level, @NotNull StructureManager structures, @NotNull ChunkGenerator generator, @NotNull RandomSource random, @NotNull BoundingBox box, @NotNull ChunkPos chunk, @NotNull BlockPos pos) {
        TowerPlan ready = plan();
        TowerBuilder.build(level, ready, style, origin, turn, box, seed);
        if (!greenhouse) {
            TowerBuilder.scatterRuneleaf(level, origin, ready.radius + 5, WILD_OUTER, box, seed);
        }
    }
}
