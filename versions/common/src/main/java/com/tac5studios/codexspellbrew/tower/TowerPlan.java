package com.tac5studios.codexspellbrew.tower;

import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.herb.HerbBlock;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import com.tac5studios.codexspellbrew.table.ArcaneTableBlock;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.levelgen.RandomSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Works out one tower, block by block, from its seed and the village it stands by. No two seeds give the same tower.
 * The middle of the bottom floor is 0 0 0 and the entrance faces south; everything is the same on both sides of it.
 */
public final class TowerPlan {
    /** Something that needs more than a block state. */
    public record Extra(BlockPos pos, Kind kind, String detail) {
    }

    public enum Kind { CHEST, SHELF, LECTERN, WARP_PAD, ATTUNED, MAGUS, HEART }

    private enum Bottom { ARCHIVE, RELIQUARY, SCRIPTORIUM, HEARTH_ROOM }

    private enum Middle { BEDCHAMBER, STUDY }

    private enum Top { RITUAL_HALL, OBSERVATORY, BALCONY_HALL }

    private static final int TURRET = 3;
    private static final int TOP_HEIGHT = 7;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final Direction[] SIDES = {Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.NORTH};

    public final Long2ObjectLinkedOpenHashMap<BlockState> blocks = new Long2ObjectLinkedOpenHashMap<>();
    public final List<Extra> extras = new ArrayList<>();

    private final VillageStyle style;
    private final RandomSource random;
    /** Half the width of the main tower. */
    public final int radius;
    /** How high the mound lifts the bottom floor above the ground. */
    public final int mound;
    private final int middleFloor;
    private final int topFloor;
    private final int roofFloor;
    private final int roofHeight;
    private final int turrets;
    private final int[] turretRows;
    private final int turretRoof;
    private final boolean sideBays;
    private final Bottom bottom;
    private final Middle middle;
    private final Top top;

    private TowerPlan(long seed, VillageStyle style) {
        this.style = style;
        random = RandomSource.create(RandomSupport.mixStafford13(seed));
        radius = 6 + random.nextInt(2);
        mound = 4 + random.nextInt(3);
        middleFloor = 8 + random.nextInt(3);
        topFloor = middleFloor + 9 + random.nextInt(3);
        roofFloor = topFloor + TOP_HEIGHT;
        roofHeight = (int) Math.round((19 + random.nextInt(6)) * style.steep);
        turrets = 1 + random.nextInt(3);
        int sides = 4 + random.nextInt(2);
        turretRows = new int[]{sides, 4 + random.nextInt(2)};
        turretRoof = (int) Math.round((9 + random.nextInt(4)) * style.steep);
        sideBays = random.nextInt(3) > 0;
        bottom = Bottom.values()[random.nextInt(Bottom.values().length)];
        middle = Middle.values()[random.nextInt(Middle.values().length)];
        top = Top.values()[random.nextInt(Top.values().length)];
    }

    public static TowerPlan tower(long seed, VillageStyle style) {
        TowerPlan plan = new TowerPlan(seed, style);
        plan.build();
        return plan;
    }

    /** The glasshouse beside it: its own small plan, on its own ground. */
    public static TowerPlan greenhouse(long seed, VillageStyle style) {
        TowerPlan plan = new TowerPlan(seed, style);
        plan.glasshouse();
        return plan;
    }

    /** How high the tip of the main roof reaches above the bottom floor. */
    public int height() {
        return roofFloor + roofHeight + 2;
    }

    /** Farthest block from the middle, sideways. */
    public int reach() {
        return radius + 14;
    }

    /** The bottom layer, which gets carried down to solid ground. */
    int lowest() {
        return blocks.keySet().longStream().mapToInt(BlockPos::getY).min().orElse(0);
    }

    /** Smallest x, y and z, then the largest. */
    int[] bounds() {
        int[] out = {0, 0, 0, 0, 0, 0};
        for (long key : blocks.keySet()) {
            int[] at = {BlockPos.getX(key), BlockPos.getY(key), BlockPos.getZ(key)};
            for (int i = 0; i < 3; i++) {
                out[i] = Math.min(out[i], at[i]);
                out[i + 3] = Math.max(out[i + 3], at[i]);
            }
        }
        return out;
    }

    public String describe() {
        return "%s, %s, %s, %s; radius %d, floors %d/%d/%d, roof %d, turrets %d, bays %s, mound %d".formatted(style.getSerializedName(), bottom, middle, top, radius, middleFloor, topFloor, roofFloor, roofHeight, turrets, sideBays, mound);
    }

    // Shapes

    /** Inside an octagon this wide. */
    private static boolean in(int r, int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        return Math.max(ax, az) <= r && ax + az <= r + flat(r);
    }

    /** Half the length of an octagon's straight sides. */
    private static int flat(int r) {
        return (int) Math.round(r * 0.42 + 0.3);
    }

    private static boolean edge(int r, int x, int z) {
        return in(r, x, z) && !(in(r, x + 1, z) && in(r, x - 1, z) && in(r, x, z + 1) && in(r, x, z - 1));
    }

    private static boolean corner(int r, int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        return ax == r && az == flat(r) || az == r && ax == flat(r);
    }

    private static double octagon(double x, double z) {
        double ax = Math.abs(x);
        double az = Math.abs(z);
        return Math.max(Math.max(ax, az), (ax + az) * 0.7071);
    }

    private void set(int x, int y, int z, BlockState state) {
        blocks.put(BlockPos.asLong(x, y, z), state);
    }

    private void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    private BlockState get(int x, int y, int z) {
        return blocks.get(BlockPos.asLong(x, y, z));
    }

    /** The same on both sides of the entrance. */
    private void pair(int x, int y, int z, BlockState right) {
        set(x, y, z, right);
        if (x != 0) {
            set(-x, y, z, right.mirror(Mirror.FRONT_BACK));
        }
    }

    private void pair(int x, int y, int z, Block block) {
        pair(x, y, z, block.defaultBlockState());
    }

    private void extra(int x, int y, int z, Kind kind, String detail) {
        extras.add(new Extra(new BlockPos(x, y, z), kind, detail));
    }

    private void disc(int y, int r, Block block) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (in(r, x, z)) {
                    set(x, y, z, block);
                }
            }
        }
    }

    private static BlockState stairs(Block block, Direction uphill, Half half) {
        return block.defaultBlockState().setValue(StairBlock.FACING, uphill).setValue(StairBlock.HALF, half);
    }

    /** Stairs climbing toward the middle of a round thing, turned at its slanted sides. */
    private static BlockState inward(Block block, int x, int z, Half half) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (Math.abs(ax - az) <= Math.max(ax, az) * 0.42 && ax > 0 && az > 0) {
            Direction way = z > 0 ? Direction.NORTH : Direction.SOUTH;
            boolean left = z > 0 == x > 0;
            return stairs(block, way, half).setValue(StairBlock.SHAPE, left ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT);
        }
        return stairs(block, ax > az ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH, half);
    }

    private BlockState rune() {
        return ModBlocks.RUNED_OBSIDIAN.get().defaultBlockState().setValue(RunedObsidianBlock.RUNE, random.nextInt(RunedObsidianBlock.RUNES));
    }

    private static BlockState upright(Block log) {
        return log.defaultBlockState();
    }

    private static BlockState along(Block log, Direction.Axis axis) {
        return log.defaultBlockState().hasProperty(RotatedPillarBlock.AXIS) ? log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis) : log.defaultBlockState();
    }

    private static BlockState lantern(boolean hanging) {
        return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging);
    }

    // The tower

    private void build() {
        mound();
        storey(0, middleFloor, radius, style.lowerWall);
        storey(middleFloor, topFloor, radius, style.upperWall);
        plinth();
        flare();
        storey(topFloor, roofFloor, radius + 1, style.upperWall);
        balcony();
        roof(0, roofFloor, 0, radius + 4, roofHeight, top == Top.OBSERVATORY);
        crown();
        entrance();
        for (Direction side : SIDES) {
            if (hasTurret(side)) {
                turret(side);
            } else if (side == Direction.SOUTH || sideBays) {
                bay(side);
            }
        }
        switch (bottom) {
            case ARCHIVE -> archive();
            case RELIQUARY -> reliquary();
            case SCRIPTORIUM -> scriptorium();
            case HEARTH_ROOM -> hearthRoom();
        }
        switch (middle) {
            case BEDCHAMBER -> bedchamber();
            case STUDY -> study();
        }
        top();
        lights();
    }

    private boolean hasTurret(Direction side) {
        return side == Direction.NORTH ? turrets != 2 : side != Direction.SOUTH && turrets > 1;
    }

    /** Rock under the tower, with a path winding down both sides from the entrance. */
    private void mound() {
        double[] bumps = new double[8];
        for (int i = 0; i < bumps.length; i++) {
            bumps[i] = random.nextDouble() * 2.4 - 0.6;
        }
        int terrace = radius + 3;
        double pathEnd = 1.12;
        for (int x = -reach(); x <= reach(); x++) {
            for (int z = -reach(); z <= reach(); z++) {
                double far = Math.sqrt(x * x + z * z);
                // Measured from the entrance, the same to the left and the right.
                double turn = Math.abs(Math.atan2(x, z));
                double slot = turn / Math.PI * (bumps.length - 1);
                int i = Math.min((int) slot, bumps.length - 2);
                double bump = bumps[i] + (bumps[i + 1] - bumps[i]) * (slot - i);
                double drop = in(terrace, x, z) ? 0 : (far - terrace + 0.4) * 0.9 - bump * Math.min(1, (far - terrace) / 3);
                boolean path = turn <= pathEnd && far > radius + 2.4 && far <= radius + 5.7 && !(in(radius + 1, x, z));
                if (path) {
                    drop = Math.max(0, turn - 0.2) / (pathEnd - 0.2) * mound;
                } else if (turn <= pathEnd + 0.25 && far > radius + 5.7) {
                    drop = Math.max(drop, Math.max(0, turn - 0.2) / (pathEnd - 0.2) * mound);
                }
                if (drop > mound + 0.4) {
                    continue;
                }
                double level = -Math.max(0, drop);
                int y = (int) Math.floor(level);
                boolean half = level - y >= 0.5;
                if (path) {
                    y = (int) Math.floor(level + 0.25);
                    half = level + 0.25 - y >= 0.5;
                }
                for (int down = -mound - 2; down <= y; down++) {
                    set(x, down, z, down == y ? path || in(terrace, x, z) ? style.stone : y == 0 || random.nextInt(3) > 0 ? style.turf : style.rock : random.nextInt(4) == 0 ? style.stone : style.rock);
                }
                for (int up = y + 1; up <= Math.min(y + 5, 5); up++) {
                    set(x, up, z, AIR);
                }
                if (half && path) {
                    set(x, y + 1, z, style.stoneSlab);
                }
            }
        }
        // Lanterns where the path starts down.
        for (int side : new int[]{-1, 1}) {
            int x = side * (int) Math.round(Math.sin(0.62) * (radius + 6.6));
            int z = (int) Math.round(Math.cos(0.62) * (radius + 6.6));
            int y = -(int) Math.round((0.62 - 0.2) / (pathEnd - 0.2) * mound);
            for (int down = -mound - 2; down <= y; down++) {
                set(x, down, z, style.stone);
            }
            set(x, y + 1, z, rune());
            set(x, y + 2, z, style.fence);
            set(x, y + 3, z, lantern(false));
        }
    }

    /** One floor with its walls, up to the floor above it. */
    private void storey(int floor, int ceiling, int r, Block wall) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!in(r, x, z)) {
                    continue;
                }
                boolean edge = edge(r, x, z);
                boolean corner = corner(r, x, z);
                int ax = Math.abs(x);
                int az = Math.abs(z);
                int along = Math.min(ax, az);
                boolean face = Math.max(ax, az) == r;
                set(x, floor, z, edge ? corner || along == 0 ? rune() : along(style.timber, ax > az ? Direction.Axis.Z : Direction.Axis.X) : style.planks.defaultBlockState());
                for (int y = floor + 1; y < ceiling; y++) {
                    int row = y - floor;
                    BlockState state;
                    if (!edge) {
                        state = AIR;
                    } else if (corner) {
                        state = upright(style.timber);
                    } else if (row == ceiling - floor - 1) {
                        state = along(style.timber, ax > az ? Direction.Axis.Z : Direction.Axis.X);
                    } else if (face && along <= 1 && row >= 2 && row <= (along == 0 ? 5 : 4) && row < ceiling - floor - 1) {
                        state = (row == (along == 0 ? 5 : 4) ? Blocks.PURPLE_STAINED_GLASS_PANE : Blocks.GLASS_PANE).defaultBlockState();
                    } else if (face && along == 0 && ceiling - floor > 9 && row == ceiling - floor - 2) {
                        state = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
                    } else if (face && along == 2 && flat(r) > 2 && row <= 4) {
                        state = upright(style.timber);
                    } else {
                        state = (row == 1 ? style.stone : wall).defaultBlockState();
                    }
                    set(x, y, z, state);
                }
            }
        }
        disc(ceiling, r, style.planks);
    }

    /** The foot of the tower stands a little wider. */
    private void plinth() {
        int r = radius + 1;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (in(r, x, z) && !in(radius, x, z)) {
                    set(x, 0, z, style.stone);
                    set(x, 1, z, style.stone);
                    set(x, 2, z, inward(style.stoneStairs, x, z, Half.BOTTOM));
                }
            }
        }
    }

    /** The walls lean out under the top floor. */
    private void flare() {
        for (int step = 1; step <= 3; step++) {
            int r = radius + 4 - step;
            int y = topFloor - step;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (!in(r, x, z) || in(radius, x, z)) {
                        continue;
                    }
                    boolean arm = corner(r, x, z) || Math.min(Math.abs(x), Math.abs(z)) == 0;
                    if (!edge(r, x, z)) {
                        set(x, y, z, arm ? style.stone : style.lowerWall);
                    } else {
                        set(x, y, z, inward(arm ? style.stoneStairs : style.stairs, x, z, Half.TOP));
                    }
                }
            }
        }
    }

    private void balcony() {
        int r = radius + 4;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!in(r, x, z) || in(radius + 1, x, z)) {
                    continue;
                }
                boolean edge = edge(r, x, z);
                boolean corner = corner(r, x, z);
                set(x, topFloor, z, corner ? rune() : (edge ? style.stone : style.planks).defaultBlockState());
                for (int y = topFloor + 1; y < roofFloor; y++) {
                    set(x, y, z, AIR);
                }
                if (corner) {
                    for (int y = topFloor + 1; y < roofFloor; y++) {
                        set(x, y, z, y == topFloor + 1 ? style.timber : style.fence);
                    }
                } else if (edge) {
                    set(x, topFloor + 1, z, style.fence);
                }
            }
        }
    }

    /** A pointed roof that sweeps out at the eaves. */
    private void roof(int cx, int floor, int cz, int r, int tall, boolean glass) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!in(r, x, z)) {
                    continue;
                }
                int height = rise(x, z, r, tall);
                // Down to the lowest neighbour, so the shell has no gaps.
                int low = height;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int nx = x + side.getStepX();
                    int nz = z + side.getStepZ();
                    low = Math.min(low, in(r, nx, nz) ? rise(nx, nz, r, tall) + 1 : 0);
                }
                int ax = Math.abs(x);
                int az = Math.abs(z);
                boolean rib = r > 6 && (Math.abs(ax - az * 0.42) < 0.55 || Math.abs(az - ax * 0.42) < 0.55 || ax + az <= 1);
                boolean pane = glass && !rib && Math.max(ax, az) < r - 2;
                for (int y = Math.max(0, low); y <= height; y++) {
                    BlockState state;
                    if (pane) {
                        state = (y % 4 == 3 ? Blocks.PURPLE_STAINED_GLASS : Blocks.GLASS).defaultBlockState();
                    } else if (rib) {
                        state = upright(style.rib);
                    } else {
                        state = y == height ? inward(style.roofStairs, x, z, Half.BOTTOM) : style.roof.defaultBlockState();
                    }
                    set(cx + x, floor + y, cz + z, state);
                }
                if (corner(r, x, z)) {
                    set(cx + x, floor + height, cz + z, Blocks.CRYING_OBSIDIAN);
                }
            }
        }
    }

    private int rise(int x, int z, int r, int tall) {
        double out = Math.min(1, octagon(x, z) / (r + 0.5));
        return (int) Math.floor(tall * Math.pow(1 - out, style.sweep));
    }

    /** The Rune Heart on the tip: it sends up the runes around the tower. */
    private void crown() {
        int tip = roofFloor + rise(0, 0, radius + 4, roofHeight);
        set(0, tip, 0, Blocks.CRYING_OBSIDIAN);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            set(side.getStepX(), tip, side.getStepZ(), stairs(style.stoneStairs, side.getOpposite(), Half.TOP));
        }
        set(0, tip + 1, 0, ModBlocks.RUNE_HEART.get());
        extra(0, tip + 1, 0, Kind.HEART, (radius + 1) + " " + (tip + 1 + mound));
        set(0, tip + 2, 0, Blocks.END_ROD);
    }

    private void door(int z) {
        BlockState door = style.door.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
        set(0, 1, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(0, 2, z, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private void entrance() {
        int z = radius;
        for (int y = 1; y <= 4; y++) {
            for (int x = 0; x <= 2; x++) {
                pair(x, y, z, x == 2 || y == 4 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : upright(style.timber));
                if (x < 2) {
                    pair(x, y, z + 1, AIR);
                }
            }
        }
        set(0, 3, z, rune());
        set(0, 4, z, rune());
        pair(1, 1, z, style.stone);
        door(z);
        pair(2, 1, z + 1, style.stone);
        pair(2, 2, z + 1, upright(style.timber));
        pair(2, 3, z + 1, upright(style.timber));
        // A small roof over the step.
        for (int x = 0; x <= 3; x++) {
            pair(x, 4, z + 1, x == 3 ? stairs(style.roofStairs, Direction.WEST, Half.BOTTOM) : style.roof.defaultBlockState());
            pair(x, 4, z + 2, stairs(style.roofStairs, Direction.NORTH, Half.BOTTOM));
        }
        pair(1, 3, z + 1, lantern(true));
    }

    /** Turns a spot on the south side to another side. */
    private static BlockPos turned(Direction side, int across, int y, int out) {
        return switch (side) {
            case NORTH -> new BlockPos(-across, y, -out);
            case EAST -> new BlockPos(out, y, -across);
            case WEST -> new BlockPos(-out, y, across);
            default -> new BlockPos(across, y, out);
        };
    }

    private void put(Direction side, int across, int y, int out, BlockState state) {
        BlockPos at = turned(side, across, y, out);
        blocks.put(at.asLong(), state);
    }

    private void put(Direction side, int across, int y, int out, Block block) {
        put(side, across, y, out, block.defaultBlockState());
    }

    private void turret(Direction side) {
        int far = radius + 9;
        int rows = turretRows[side == Direction.NORTH ? 1 : 0];
        BlockPos middle = turned(side, 0, 0, far);
        int cx = middle.getX();
        int cz = middle.getZ();
        int floor = middleFloor;
        int ceiling = floor + rows + 1;
        for (int x = -TURRET; x <= TURRET; x++) {
            for (int z = -TURRET; z <= TURRET; z++) {
                if (!in(TURRET, x, z)) {
                    continue;
                }
                boolean edge = edge(TURRET, x, z);
                boolean corner = corner(TURRET, x, z);
                int along = Math.min(Math.abs(x), Math.abs(z));
                for (int y = -mound - 2; y <= floor; y++) {
                    Block fill = !edge ? style.stone : corner ? style.timber : y <= -mound + 2 ? style.stone : y > floor - 4 ? style.upperWall : style.lowerWall;
                    set(cx + x, y, cz + z, y == floor ? edge ? along == 0 ? rune() : along(style.timber, Math.abs(x) > Math.abs(z) ? Direction.Axis.Z : Direction.Axis.X) : style.planks.defaultBlockState() : fill.defaultBlockState());
                }
                // A slit of light on the way up.
                if (edge && along == 0 && floor > 6) {
                    set(cx + x, floor / 2, cz + z, Blocks.PURPLE_STAINED_GLASS);
                    set(cx + x, floor / 2 + 1, cz + z, Blocks.PURPLE_STAINED_GLASS);
                }
                for (int y = floor + 1; y < ceiling; y++) {
                    int row = y - floor;
                    set(cx + x, y, cz + z, !edge ? AIR : corner ? upright(style.timber)
                            : along == 0 && row >= 2 && row <= 3 ? Blocks.GLASS_PANE.defaultBlockState() : (row == 1 ? style.stone : style.upperWall).defaultBlockState());
                }
                set(cx + x, ceiling, cz + z, edge ? style.timber : style.planks);
            }
        }
        // It widens a little under its floor.
        int wide = TURRET + 1;
        for (int x = -wide; x <= wide; x++) {
            for (int z = -wide; z <= wide; z++) {
                if (in(wide, x, z) && !in(TURRET, x, z)) {
                    set(cx + x, floor, cz + z, inward(style.stoneStairs, x, z, Half.TOP));
                }
            }
        }
        roof(cx, ceiling, cz, TURRET + 1, turretRoof, false);
        int tip = ceiling + rise(0, 0, TURRET + 1, turretRoof);
        set(cx, tip + 1, cz, rune());
        set(cx, tip + 2, cz, Blocks.END_ROD);
        bridge(side, far - TURRET);
        // Stores for the Magus.
        Direction back = side.getOpposite();
        put(side, 0, floor + 1, far + 2, facing(Blocks.CHEST, back));
        extras.add(new Extra(turned(side, 0, floor + 1, far + 2), Kind.CHEST, "turret"));
        for (int across : new int[]{-1, 1}) {
            put(side, across, floor + 1, far + 2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            put(side, across, floor + 2, far + 2, Blocks.POTTED_FERN);
            put(side, across * 2, floor + 1, far, Blocks.BOOKSHELF);
            put(side, across * 2, floor + 2, far, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3).setValue(CandleBlock.LIT, true));
            put(side, across * 2, floor + 1, far + 1, Blocks.BOOKSHELF);
        }
        put(side, 0, ceiling - 1, far, lantern(true));
        set(cx, floor + 1, cz, style.carpet);
    }

    /** From the middle floor over to a turret, on an arch. */
    private void bridge(Direction side, int end) {
        int start = radius + 1;
        int floor = middleFloor;
        Direction.Axis across = side.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        for (int out = start; out < end; out++) {
            int fromEnd = Math.min(out - start, end - 1 - out);
            for (int a = -2; a <= 2; a++) {
                put(side, a, floor, out, Math.abs(a) == 2 ? style.stone : style.planks);
                for (int up = 1; up <= 4; up++) {
                    put(side, a, floor + up, out, AIR);
                }
                if (Math.abs(a) == 2) {
                    put(side, a, floor + 1, out, style.fence);
                }
                int depth = fromEnd == 0 ? 3 : fromEnd == 1 ? 1 : 0;
                for (int down = 1; down <= depth; down++) {
                    put(side, a, floor - down, out, style.stone);
                }
                if (fromEnd == 1) {
                    put(side, a, floor - 2, out, stairs(style.stoneStairs, out - start < end - 1 - out ? side.getOpposite() : side, Half.TOP));
                } else if (fromEnd > 1) {
                    put(side, a, floor - 1, out, style.stoneSlab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                }
            }
        }
        int half = (start + end - 1) / 2;
        for (int a : new int[]{-2, 2}) {
            put(side, a, floor, half, rune());
            put(side, a, floor + 2, half, lantern(false));
        }
        for (int out : new int[]{radius, end}) {
            for (int a = -1; a <= 1; a++) {
                for (int up = 1; up <= 4; up++) {
                    put(side, a, floor + up, out, up == 4 ? along(style.timber, across) : a == 0 ? AIR : upright(style.timber));
                }
            }
            put(side, 0, floor + 3, out, rune());
            BlockState door = style.door.defaultBlockState().setValue(DoorBlock.FACING, out == radius ? side : side.getOpposite());
            put(side, 0, floor + 1, out, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            put(side, 0, floor + 2, out, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
        // The flare would hang into the turret's roof: it doesn't, the bridge keeps them apart.
    }

    /** A small room jutting out of the middle floor. */
    private void bay(Direction side) {
        int floor = middleFloor;
        int front = radius + 3;
        Direction in = side.getOpposite();
        Direction.Axis across = side.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        for (int out = radius; out <= front; out++) {
            for (int a = -2; a <= 2; a++) {
                boolean side2 = Math.abs(a) == 2;
                boolean wall = out == front || side2;
                boolean post = side2 && (out == front);
                put(side, a, floor, out, wall && out > radius ? along(style.timber, out == front ? across : side.getAxis()) : style.planks.defaultBlockState());
                for (int up = 1; up <= 4; up++) {
                    BlockState state;
                    if (out == radius) {
                        state = side2 || up == 4 ? upright(style.timber) : AIR;
                    } else if (post) {
                        state = upright(style.timber);
                    } else if (wall) {
                        state = (up == 1 ? style.stone : up == 4 ? style.timber : Blocks.GLASS_PANE).defaultBlockState();
                        state = up == 4 ? along(style.timber, out == front ? across : side.getAxis()) : state;
                    } else {
                        state = AIR;
                    }
                    put(side, a, floor + up, out, state);
                }
                // Its own little roof, leaning on the wall.
                if (out > radius) {
                    int lift = front - out;
                    put(side, a, floor + 5 + lift, out, stairs(style.roofStairs, in, Half.BOTTOM));
                    for (int fill = 0; fill < lift; fill++) {
                        put(side, a, floor + 5 + fill, out, style.roof);
                    }
                }
            }
            // Eaves.
            if (out > radius) {
                for (int a : new int[]{-3, 3}) {
                    put(side, a, floor + 5 + front - out, out, stairs(style.roofStairs, in, Half.BOTTOM));
                }
            }
        }
        for (int a = -3; a <= 3; a++) {
            put(side, a, floor + 4, front + 1, stairs(style.roofStairs, in, Half.BOTTOM));
        }
        // Corbels.
        for (int step = 1; step <= 3; step++) {
            for (int a = -2; a <= 2; a++) {
                for (int out = radius + 1; out <= front + 1 - step; out++) {
                    if (side == Direction.SOUTH && floor - step <= 5) {
                        continue;
                    }
                    boolean tip = out == front + 1 - step;
                    if (Math.abs(a) == 2 || step == 1) {
                        put(side, a, floor - step, out, tip ? stairs(style.stoneStairs, in, Half.TOP) : style.stone.defaultBlockState());
                    }
                }
            }
        }
        put(side, 0, floor, front, rune());
        put(side, 0, floor + 4, front - 1, lantern(true));
    }

    // Rooms

    private static BlockState facing(Block block, Direction way) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, way);
    }

    private void chest(int x, int z, Direction way, String loot) {
        pair(x, 1, z, facing(Blocks.CHEST, way));
        extra(x, 1, z, Kind.CHEST, loot);
        if (x != 0) {
            extra(-x, 1, z, Kind.CHEST, loot);
        }
    }

    private void shelf(int x, int y, int z, Direction way) {
        pair(x, y, z, facing(Blocks.CHISELED_BOOKSHELF, way));
        extra(x, y, z, Kind.SHELF, "");
        if (x != 0) {
            extra(-x, y, z, Kind.SHELF, "");
        }
    }

    private void pad(int y, int z, String name) {
        set(0, y, z, ModBlocks.WARP_PAD.get());
        extra(0, y, z, Kind.WARP_PAD, name);
    }

    private static BlockState candles(int count) {
        return Blocks.PURPLE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, count).setValue(CandleBlock.LIT, true);
    }

    /** The spots along the slanted walls, from the side of a room to its front or back. */
    private static List<int[]> slant(int inner) {
        List<int[]> spots = new ArrayList<>();
        int sum = inner + 1 + flat(inner + 1) - 1;
        for (int x = inner; x > 0; x--) {
            int z = sum - x;
            if (z <= inner && z > 0) {
                spots.add(new int[]{x, z});
            }
        }
        return spots;
    }

    private void rug(int y, int halfX) {
        for (int x = 0; x <= halfX; x++) {
            for (int z = -3; z <= 3; z++) {
                if (AIR.equals(get(x, y, z))) {
                    pair(x, y, z, style.carpet);
                }
            }
        }
    }

    private void archive() {
        int wall = radius - 1;
        for (int z = -2; z <= 2; z++) {
            for (int y = 1; y <= 2; y++) {
                shelf(3, y, z, Direction.WEST);
            }
            pair(3, 3, z, style.slab);
            shelf(wall, 1, z, Direction.WEST);
        }
        chest(3, 3, Direction.SOUTH, "tower");
        chest(3, -3, Direction.NORTH, "tower");
        set(0, 1, 0, facing(Blocks.LECTERN, Direction.SOUTH));
        extra(0, 1, 0, Kind.LECTERN, "");
        rug(1, 1);
        pad(1, -wall, "archive");
    }

    private void reliquary() {
        int wall = radius - 1;
        List<int[]> spots = slant(wall);
        int half = spots.size() / 2;
        for (int sign : new int[]{-1, 1}) {
            for (int i = 0; i < spots.size(); i++) {
                int[] at = spots.get(i);
                // A chest in the niche, runes glowing on both sides of it.
                boolean niche = i == half || spots.size() % 2 == 0 && i == half - 1;
                if (niche) {
                    chest(at[0], sign * at[1], sign > 0 ? Direction.NORTH : Direction.SOUTH, "tower");
                    pair(at[0], 3, sign * at[1], stairs(style.stoneStairs, sign > 0 ? Direction.SOUTH : Direction.NORTH, Half.TOP));
                } else {
                    pair(at[0], 1, sign * at[1], Blocks.CRYING_OBSIDIAN);
                    pair(at[0], 2, sign * at[1], rune());
                    pair(at[0], 3, sign * at[1], Blocks.CRYING_OBSIDIAN);
                }
            }
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                set(x, 1, z, inward(style.stoneStairs, x, z, Half.BOTTOM));
            }
        }
        set(0, 1, 0, Blocks.CRYING_OBSIDIAN);
        set(0, 2, 0, rune());
        set(0, 3, 0, Blocks.AMETHYST_CLUSTER);
        for (int x : new int[]{-wall, wall}) {
            for (int z = -1; z <= 1; z++) {
                set(x, 1, z, z == 0 ? style.planks.defaultBlockState() : Blocks.DECORATED_POT.defaultBlockState());
            }
            set(x, 2, 0, candles(4));
        }
        pad(1, -wall, "reliquary");
    }

    private void scriptorium() {
        int wall = radius - 1;
        for (int z = -2; z <= 2; z++) {
            shelf(wall, 1, z, Direction.WEST);
        }
        for (int[] at : slant(wall)) {
            for (int sign : new int[]{-1, 1}) {
                shelf(at[0], 1, sign * at[1], sign > 0 ? Direction.NORTH : Direction.SOUTH);
                shelf(at[0], 2, sign * at[1], sign > 0 ? Direction.NORTH : Direction.SOUTH);
            }
        }
        // Two long desks with a chest in the middle of each, seats on the inside.
        for (int z = -2; z <= 2; z++) {
            pair(3, 1, z, Math.abs(z) == 2 ? style.planks.defaultBlockState() : style.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        chest(3, 0, Direction.WEST, "tower");
        pair(3, 2, 2, candles(3));
        pair(3, 2, -2, candles(3));
        pair(2, 1, 1, stairs(style.stairs, Direction.WEST, Half.BOTTOM));
        pair(2, 1, -1, stairs(style.stairs, Direction.WEST, Half.BOTTOM));
        rug(1, 1);
        pad(1, -wall, "scriptorium");
    }

    private void hearthRoom() {
        int wall = radius - 1;
        // A fireplace on each side.
        for (int y = 1; y <= 3; y++) {
            for (int z = -1; z <= 1; z++) {
                pair(wall, y, z, y == 3 ? stairs(style.stoneStairs, Direction.EAST, Half.TOP) : style.stone.defaultBlockState());
            }
        }
        pair(wall, 1, 0, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, Direction.WEST));
        pair(wall, 2, 0, AIR);
        pair(wall - 1, 0, 0, style.stone);
        pair(wall - 1, 0, 1, style.stone);
        pair(wall - 1, 0, -1, style.stone);
        // The table, set for the evening.
        for (int z = -1; z <= 1; z++) {
            for (int x = 0; x <= 1; x++) {
                pair(x, 1, z, style.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            }
            pair(2, 1, z, stairs(style.stairs, Direction.EAST, Half.BOTTOM));
        }
        set(0, 2, 0, candles(4));
        set(0, 2, 1, Blocks.CAKE);
        set(0, 2, -1, Blocks.POTTED_AZALEA);
        // The pantry.
        List<int[]> spots = slant(wall);
        for (int sign : new int[]{-1, 1}) {
            for (int i = 0; i < spots.size(); i++) {
                int[] at = spots.get(i);
                if (i == 0) {
                    chest(at[0], sign * at[1], sign > 0 ? Direction.NORTH : Direction.SOUTH, "pantry");
                } else {
                    pair(at[0], 1, sign * at[1], i % 2 == 1 ? Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP) : Blocks.HAY_BLOCK.defaultBlockState());
                    if (i % 2 == 1) {
                        pair(at[0], 2, sign * at[1], sign > 0 ? Blocks.MELON : Blocks.PUMPKIN);
                    }
                }
            }
        }
        pad(1, -wall, "hearth_room");
    }

    private void bedchamber() {
        int floor = middleFloor;
        int wall = radius - 1;
        // The bed stands in the front bay.
        BlockState bed = facing(style.bed, Direction.SOUTH);
        set(0, floor + 1, radius + 1, bed.setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        set(0, floor + 1, radius + 2, bed.setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        pair(1, floor + 1, radius + 2, style.planks);
        pair(1, floor + 2, radius + 2, candles(2));
        List<int[]> spots = slant(wall);
        for (int i = 0; i < spots.size(); i++) {
            int[] at = spots.get(i);
            // Wardrobes at the back, desks at the front.
            for (int y = 1; y <= 2; y++) {
                pair(at[0], floor + y, -at[1], style.planks);
                pair(at[0], floor + y, -at[1] + 1, style.trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, Direction.SOUTH).setValue(TrapDoorBlock.OPEN, true));
            }
            pair(at[0], floor + 3, -at[1], style.slab);
            pair(at[0], floor + 1, at[1], i == 0 ? Blocks.BOOKSHELF.defaultBlockState() : style.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        int[] desk = spots.get(spots.size() / 2);
        pair(desk[0], floor + 2, desk[1], candles(3));
        pair(desk[0] - 1, floor + 1, desk[1] - 1, stairs(style.stairs, Direction.NORTH, Half.BOTTOM));
        rug(floor + 1, 3);
        pad(floor + 1, 0, "bedchamber");
    }

    private void study() {
        int floor = middleFloor;
        int wall = radius - 1;
        List<int[]> spots = slant(wall);
        for (int i = 0; i < spots.size(); i++) {
            int[] at = spots.get(i);
            for (int y = 1; y <= 3; y++) {
                shelf(at[0], floor + y, -at[1], Direction.SOUTH);
            }
            // Shelves for ingredients.
            pair(at[0], floor + 1, at[1], Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
            pair(at[0], floor + 2, at[1], i % 2 == 0 ? Blocks.POTTED_ALLIUM : Blocks.POTTED_WARPED_FUNGUS);
            pair(at[0], floor + 3, at[1], style.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        }
        // The reading nook in the bay, with the work table beside the seat.
        set(0, floor + 1, radius + 2, stairs(style.stairs, Direction.SOUTH, Half.BOTTOM));
        pair(1, floor + 1, radius + 2, Blocks.BOOKSHELF);
        pair(1, floor + 2, radius + 2, candles(3));
        set(0, floor + 1, radius + 1, style.carpet);
        rug(floor + 1, 3);
        pad(floor + 1, 0, "study");
    }

    private void top() {
        int floor = topFloor;
        int wall = radius;
        // The circle the three blocks stand in.
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                double far = Math.sqrt(x * x + z * z);
                if (far >= 3.5 && far < 4.5) {
                    boolean mark = x == 0 || z == 0 || Math.abs(x) == Math.abs(z);
                    set(x, floor, z, mark ? rune() : Blocks.CRYING_OBSIDIAN.defaultBlockState());
                } else if (far < 3.5) {
                    set(x, floor, z, top == Top.OBSERVATORY ? stars(x, z) : style.stone.defaultBlockState());
                }
            }
        }
        set(0, floor + 1, 0, ModBlocks.ARCANE_TABLE.get().defaultBlockState().setValue(ArcaneTableBlock.JOB_SITE, true));
        set(0, floor + 1, -1, ModBlocks.ARCANE_CAULDRON.get());
        set(1, floor + 1, 0, facing(ModBlocks.ARCANE_ANVIL.get(), Direction.NORTH));
        extra(0, floor + 1, 0, Kind.ATTUNED, "");
        extra(0, floor + 1, -1, Kind.ATTUNED, "");
        extra(1, floor + 1, 0, Kind.ATTUNED, "");
        extra(1, floor + 1, -1, Kind.MAGUS, style.getSerializedName());
        List<int[]> spots = slant(wall);
        for (int sign : new int[]{-1, 1}) {
            for (int i = 0; i < spots.size(); i++) {
                int[] at = spots.get(i);
                switch (top) {
                    case RITUAL_HALL -> {
                        if (i % 2 == 0) {
                            pair(at[0], floor + 1, sign * at[1], rune());
                            pair(at[0], floor + 2, sign * at[1], candles(4));
                        }
                    }
                    case OBSERVATORY -> {
                        shelf(at[0], floor + 1, sign * at[1], sign > 0 ? Direction.NORTH : Direction.SOUTH);
                        pair(at[0], floor + 2, sign * at[1], i % 2 == 0 ? Blocks.AMETHYST_CLUSTER.defaultBlockState() : candles(2));
                    }
                    case BALCONY_HALL -> pair(at[0], floor + 1, sign * at[1], i % 2 == 0 ? Blocks.POTTED_FERN.defaultBlockState() : Blocks.BOOKSHELF.defaultBlockState());
                }
            }
        }
        if (top == Top.OBSERVATORY) {
            // Nothing between the room and the glass above it.
            for (int x = -wall; x <= wall; x++) {
                for (int z = -wall; z <= wall; z++) {
                    if (in(wall, x, z)) {
                        set(x, roofFloor, z, AIR);
                    }
                }
            }
        }
        for (Direction side : SIDES) {
            if (top == Top.BALCONY_HALL) {
                for (int a = -1; a <= 1; a++) {
                    for (int up = 1; up <= 4; up++) {
                        put(side, a, floor + up, radius + 1, AIR);
                    }
                }
                Direction across = side.getClockWise();
                for (int a : new int[]{-1, 1}) {
                    // The arch.
                    BlockPos right = turned(side, a, 0, 0);
                    Direction toPost = Direction.getNearest(right.getX(), 0, right.getZ(), Direction.NORTH);
                    put(side, a, floor + 4, radius + 1, stairs(style.stoneStairs, toPost, Half.TOP));
                }
                put(side, 0, floor + 5, radius + 1, rune());
                put(side, 1, floor + 5, radius + 1, along(style.timber, across.getAxis()));
                put(side, -1, floor + 5, radius + 1, along(style.timber, across.getAxis()));
            } else if (side.getAxis() == Direction.Axis.X) {
                BlockState door = style.door.defaultBlockState().setValue(DoorBlock.FACING, side);
                put(side, 0, floor + 1, radius + 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
                put(side, 0, floor + 2, radius + 1, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
                put(side, 0, floor + 3, radius + 1, rune());
                for (int a : new int[]{-1, 1}) {
                    for (int up = 1; up <= 3; up++) {
                        put(side, a, floor + up, radius + 1, upright(style.timber));
                    }
                }
            }
        }
        pad(floor + 1, -(wall - (wall > 6 ? 1 : 0)), top.name().toLowerCase(Locale.ROOT));
    }

    private BlockState stars(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        boolean star = ax == 2 && az == 2 || ax == 3 && az == 0 || ax == 0 && az == 3;
        return (star ? Blocks.SEA_LANTERN : (ax + az) % 2 == 0 ? Blocks.BLUE_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState();
    }

    /** Lanterns under every ceiling. */
    private void lights() {
        int[][] floors = {{middleFloor, radius}, {topFloor, radius}, {roofFloor, radius + 1}};
        for (int i = 0; i < floors.length; i++) {
            if (i == 2 && top == Top.OBSERVATORY) {
                continue;
            }
            int ceiling = floors[i][0];
            int out = floors[i][1] - 3;
            for (int x : new int[]{-out + 1, out - 1}) {
                for (int z : new int[]{-out + 1, out - 1}) {
                    set(x, ceiling - 1, z, Blocks.CHAIN);
                    set(x, ceiling - 2, z, lantern(true));
                }
            }
        }
        // And hanging from the eaves over the balcony.
        for (Direction side : SIDES) {
            put(side, 0, roofFloor - 1, radius + 3, lantern(true));
            if (get(turned(side, 0, roofFloor, radius + 3).getX(), roofFloor, turned(side, 0, roofFloor, radius + 3).getZ()) == null) {
                put(side, 0, roofFloor, radius + 3, style.planks);
            }
        }
    }

    // The greenhouse

    private static final int BEDS = 5;

    private void glasshouse() {
        for (int x = 0; x <= 4; x++) {
            for (int z = -BEDS - 1; z <= BEDS + 1; z++) {
                boolean side = x == 4;
                boolean end = Math.abs(z) == BEDS + 1;
                boolean post = side && z % 3 == 0;
                pair(x, 0, z, side || end ? style.stone : x < 2 ? style.planks : style.rock);
                for (int y = 1; y <= 3; y++) {
                    BlockState state;
                    if (post) {
                        state = upright(style.timber);
                    } else if (side || end) {
                        state = y == 1 ? style.stone.defaultBlockState() : x == 2 ? upright(style.timber) : Blocks.GLASS.defaultBlockState();
                    } else {
                        state = AIR;
                    }
                    pair(x, y, z, state);
                }
                // The roof climbs one block a step, timber every third row.
                int up = 4 + 4 - x;
                boolean beam = z % 3 == 0;
                for (int y = 4; y < up; y++) {
                    pair(x, y, z, end ? Blocks.GLASS.defaultBlockState() : AIR);
                }
                pair(x, up, z, x == 0 ? along(style.timber, Direction.Axis.Z) : beam ? style.planks.defaultBlockState() : Blocks.GLASS.defaultBlockState());
            }
        }
        for (int z = -BEDS - 1; z <= BEDS + 1; z++) {
            pair(5, 3, z, stairs(style.roofStairs, Direction.WEST, Half.BOTTOM));
        }
        // Whoever plants here waters it well.
        List<Herb> herbs = new ArrayList<>(List.of(Herb.IRONROOT, Herb.FERROBLOOM, Herb.HUSHPETAL, Herb.FROSTFERN, Herb.GALEFERN, Herb.HEARTHCLOVER));
        for (int z = -BEDS; z <= BEDS; z++) {
            if (z % 3 == 0) {
                for (int x = 2; x <= 3; x++) {
                    pair(x, 0, z, Blocks.WATER);
                    pair(x, 1, z, z == 0 ? style.trapdoor.defaultBlockState() : style.slab.defaultBlockState());
                }
                continue;
            }
            Herb herb = z == 1 || z == -1 ? Herb.RUNELEAF : herbs.remove(random.nextInt(herbs.size()));
            for (int x = 2; x <= 3; x++) {
                pair(x, 0, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
                pair(x, 1, z, ModBlocks.HERBS.get(herb).get().defaultBlockState().setValue(HerbBlock.AGE, HerbBlock.RIPE));
            }
        }
        for (int z : new int[]{-3, 3}) {
            set(0, 7, z, lantern(true));
        }
        set(0, 1, -BEDS, Blocks.COMPOSTER);
        pair(1, 1, -BEDS, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        int front = BEDS + 1;
        door(front);
        set(0, 3, front, rune());
        for (int y = 1; y <= 3; y++) {
            pair(1, y, front, upright(style.timber));
        }
        pair(2, 3, front + 1, lantern(false));
        pair(2, 1, front + 1, style.fence);
        pair(2, 2, front + 1, style.fence);
        for (int x = 0; x <= 2; x++) {
            pair(x, 0, front + 1, style.stone);
        }
    }
}
