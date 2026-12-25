package com.tac5studios.codexspellbrew.tower;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.compat.LandClaims;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** A round piece of land that already exists: whether anything was built on it, how level it is, and making it level. */
final class TowerSite {
    /** Land that counts as untouched, besides plants and trees. */
    private static final TagKey<Block> WILD_LAND = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "wild_land"));
    /** Extra land looked at, and sloped, around what will stand here. */
    static final int MARGIN = 7;
    private static final int DEEP = 8;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    private final int x;
    private final int z;
    /** How far the building reaches from its middle. */
    private final int foot;
    private final int reach;
    private final int[] heights;

    final int ground;
    final int spread;

    private TowerSite(ServerLevel level, int x, int z, int foot, int[] heights, int ground, int spread) {
        this.level = level;
        this.x = x;
        this.z = z;
        this.foot = foot;
        this.reach = foot + MARGIN;
        this.heights = heights;
        this.ground = ground;
        this.spread = spread;
    }

    /** All chunks a site touches are loaded. */
    static boolean ready(ServerLevel level, int x, int z, int foot) {
        int reach = foot + MARGIN;
        for (int cx = x - reach >> 4; cx <= x + reach >> 4; cx++) {
            for (int cz = z - reach >> 4; cz <= z + reach >> 4; cz++) {
                if (level.getChunkSource().getChunkNow(cx, cz) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    static void load(ServerLevel level, int x, int z, int foot) {
        int reach = foot + MARGIN;
        for (int cx = x - reach >> 4; cx <= x + reach >> 4; cx++) {
            for (int cz = z - reach >> 4; cz <= z + reach >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
    }

    /** Null when the land is claimed, built on or wet. */
    static TowerSite survey(ServerLevel level, int x, int z, int foot) {
        int reach = foot + MARGIN;
        for (int cx = x - reach >> 4; cx <= x + reach >> 4; cx++) {
            for (int cz = z - reach >> 4; cz <= z + reach >> 4; cz++) {
                if (LandClaims.claimed(level, new ChunkPos(cx, cz))) {
                    return null;
                }
            }
        }
        int side = reach * 2 + 1;
        int[] heights = new int[side * side];
        Arrays.fill(heights, Integer.MIN_VALUE);
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        long sum = 0;
        int columns = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int far = dx * dx + dz * dz;
                if (far > reach * reach) {
                    continue;
                }
                int top = Integer.MIN_VALUE;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x + dx, z + dz) - 1;
                for (; y > level.getMinBuildHeight() && (top == Integer.MIN_VALUE || y > top - DEEP); y--) {
                    BlockState state = level.getBlockState(at.set(x + dx, y, z + dz));
                    if (!wild(state)) {
                        return null;
                    }
                    if (top == Integer.MIN_VALUE) {
                        if (!state.getFluidState().isEmpty()) {
                            return null;
                        }
                        if (earth(level, at, state)) {
                            top = y;
                        }
                    }
                }
                if (top == Integer.MIN_VALUE) {
                    return null;
                }
                heights[(dx + reach) * side + dz + reach] = top;
                if (far <= foot * foot) {
                    low = Math.min(low, top);
                    high = Math.max(high, top);
                    sum += top;
                    columns++;
                }
            }
        }
        return new TowerSite(level, x, z, foot, heights, Math.round(sum / (float) columns), high - low);
    }

    static boolean wild(BlockState state) {
        if (state.isAir()) {
            return true;
        }
        if (state.hasBlockEntity() && !state.is(Blocks.BEE_NEST)) {
            return false;
        }
        if (state.getBlock() instanceof LeavesBlock) {
            // Leaves set by hand never wither.
            return !state.getValue(LeavesBlock.PERSISTENT);
        }
        if (state.is(BlockTags.LOGS)) {
            return !state.is(Tags.Blocks.STRIPPED_LOGS) && !state.is(Tags.Blocks.STRIPPED_WOODS);
        }
        if (state.getBlock() instanceof BushBlock) {
            return !(state.getBlock() instanceof CropBlock) && !(state.getBlock() instanceof StemBlock);
        }
        return state.is(WILD_LAND) || state.is(BlockTags.LEAVES) || state.canBeReplaced();
    }

    /** Ground to stand on, not something growing on it. */
    private static boolean earth(ServerLevel level, BlockPos pos, BlockState state) {
        return state.is(WILD_LAND) && state.isSolidRender(level, pos) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && !state.is(Blocks.SNOW)
                && !state.is(Blocks.CACTUS) && !state.is(Blocks.BAMBOO) && !state.is(Blocks.PUMPKIN) && !state.is(Blocks.MELON)
                && !state.is(Blocks.RED_MUSHROOM_BLOCK) && !state.is(Blocks.BROWN_MUSHROOM_BLOCK) && !state.is(Blocks.MUSHROOM_STEM);
    }

    private int height(int dx, int dz) {
        return heights[(dx + reach) * (reach * 2 + 1) + dz + reach];
    }

    /** Fells what grows here and brings the land to one height, sloping back to its own around the edge. */
    void level() {
        Set<BlockPos> felled = new HashSet<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int own = height(dx, dz);
                if (own == Integer.MIN_VALUE) {
                    continue;
                }
                int slope = Math.max(0, (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) - foot));
                int wanted = Math.clamp(own, ground - slope, ground + slope);
                if (slope > 2 && wanted == own) {
                    continue;
                }
                int top = Math.max(own, level.getHeight(Heightmap.Types.WORLD_SURFACE, x + dx, z + dz) - 1);
                BlockState skin = level.getBlockState(at.set(x + dx, own, z + dz));
                BlockState under = level.getBlockState(at.set(x + dx, own - 1, z + dz));
                for (int y = top; y > Math.min(own, wanted); y--) {
                    at.set(x + dx, y, z + dz);
                    BlockState state = level.getBlockState(at);
                    if (state.is(BlockTags.LOGS)) {
                        fell(at.immutable(), felled);
                    } else if (!state.isAir() && (y > own || y > wanted)) {
                        level.setBlock(at, Blocks.AIR.defaultBlockState(), QUIET);
                    }
                }
                if (wanted != own) {
                    BlockState fill = earth(level, at, under) ? under : skin;
                    for (int y = own; y < wanted; y++) {
                        level.setBlock(at.set(x + dx, y, z + dz), fill, QUIET);
                    }
                    level.setBlock(at.set(x + dx, wanted, z + dz), skin, QUIET);
                }
            }
        }
        wither(felled);
    }

    /** The whole tree, as far as the land was looked at. */
    private void fell(BlockPos first, Set<BlockPos> felled) {
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(first);
        while (!next.isEmpty()) {
            BlockPos log = next.poll();
            int dx = log.getX() - x;
            int dz = log.getZ() - z;
            if (dx * dx + dz * dz > reach * reach || !level.getBlockState(log).is(BlockTags.LOGS)) {
                continue;
            }
            level.setBlock(log, Blocks.AIR.defaultBlockState(), QUIET);
            felled.add(log);
            for (BlockPos beside : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
                next.add(beside.immutable());
            }
        }
    }

    /** Leaves left hanging notice that their tree is gone. */
    private void wither(Set<BlockPos> felled) {
        for (BlockPos log : felled) {
            for (BlockPos near : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
                BlockState state = level.getBlockState(near);
                if (state.getBlock() instanceof LeavesBlock) {
                    level.scheduleTick(near, state.getBlock(), 1);
                }
            }
        }
    }
}
