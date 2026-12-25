package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.border.WorldBorder;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Optional;

/** The land inside the world's border: the game's own, ChunkyBorder's, or what both have in common. */
public final class WorldEdge {
    /** Past this, the game's border is just the one every world has. */
    private static final double UNSET = 59_000_000;
    private static final int MARGIN = 16;

    private final double west;
    private final double east;
    private final double north;
    private final double south;
    /** ChunkyBorder's shape, which may be round. */
    @Nullable private final Object shape;

    private WorldEdge(double west, double east, double north, double south, @Nullable Object shape) {
        this.west = west;
        this.east = east;
        this.north = north;
        this.south = south;
        this.shape = shape;
    }

    /** Empty when nobody has set a border. */
    public static Optional<WorldEdge> of(ServerLevel level) {
        WorldEdge edge = null;
        WorldBorder own = level.getWorldBorder();
        if (own.getSize() < UNSET) {
            edge = new WorldEdge(own.getMinX(), own.getMaxX(), own.getMinZ(), own.getMaxZ(), null);
        }
        double[] box = new double[4];
        Object shape = Chunky.border(level, box);
        if (shape != null) {
            edge = edge == null ? new WorldEdge(box[0], box[1], box[2], box[3], shape)
                    : new WorldEdge(Math.max(edge.west, box[0]), Math.min(edge.east, box[1]), Math.max(edge.north, box[2]), Math.min(edge.south, box[3]), shape);
        }
        return Optional.ofNullable(edge);
    }

    public boolean holds(double x, double z) {
        return x >= west && x < east && z >= north && z < south && (shape == null || Chunky.inside(shape, x, z));
    }

    /** Anywhere at all inside the box around the border; a round border still has to be asked. */
    public int[] anywhere(RandomSource random) {
        return new int[]{between(random, west, east), between(random, north, south)};
    }

    private static int between(RandomSource random, double from, double to) {
        double margin = Math.min(MARGIN, (to - from) / 4);
        return (int) Math.floor(from + margin + random.nextDouble() * Math.max(0, to - from - 2 * margin));
    }

    private static final class Chunky {
        private static Method provider;
        private static Method borderOf;
        private static Method centerX;
        private static Method centerZ;
        private static Method radiusX;
        private static Method radiusZ;
        private static Method shapeOf;
        private static Method isBounding;

        static {
            if (ModList.get().isLoaded("chunkyborder")) {
                try {
                    Class<?> data = Class.forName("org.popcraft.chunkyborder.BorderData");
                    borderOf = Class.forName("org.popcraft.chunkyborder.ChunkyBorder").getMethod("getBorder", String.class);
                    centerX = data.getMethod("getCenterX");
                    centerZ = data.getMethod("getCenterZ");
                    radiusX = data.getMethod("getRadiusX");
                    radiusZ = data.getMethod("getRadiusZ");
                    shapeOf = data.getMethod("getBorder");
                    isBounding = Class.forName("org.popcraft.chunky.shape.Shape").getMethod("isBounding", double.class, double.class);
                    provider = Class.forName("org.popcraft.chunkyborder.ChunkyBorderProvider").getMethod("get");
                } catch (ReflectiveOperationException e) {
                    CodexSpellbrew.LOGGER.warn("ChunkyBorder is installed but its API was not found: {}", e.toString());
                }
            }
        }

        /** The shape, with its west, east, north and south edges in the box; null without a border. */
        @Nullable
        private static Object border(ServerLevel level, double[] box) {
            if (provider == null) {
                return null;
            }
            try {
                Object data = ((Optional<?>) borderOf.invoke(provider.invoke(null), level.dimension().location().toString())).orElse(null);
                if (data == null) {
                    return null;
                }
                double x = (double) centerX.invoke(data);
                double z = (double) centerZ.invoke(data);
                double wide = (double) radiusX.invoke(data);
                double deep = (double) radiusZ.invoke(data);
                box[0] = x - wide;
                box[1] = x + wide;
                box[2] = z - deep;
                box[3] = z + deep;
                return shapeOf.invoke(data);
            } catch (ReflectiveOperationException e) {
                CodexSpellbrew.LOGGER.warn("ChunkyBorder could not be asked for its border: {}", e.toString());
                return null;
            }
        }

        private static boolean inside(Object shape, double x, double z) {
            try {
                return (boolean) isBounding.invoke(shape, x, z);
            } catch (ReflectiveOperationException e) {
                return true;
            }
        }
    }
}
