package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.compat.WorldEdge;
import com.tac5studios.codexspellbrew.config.WishSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps count of the seven stars. Every time a star hides again it gets a new stamp, and only the item with the
 * newest stamp is real, so copies and forgotten ones fade by themselves.
 */
public final class StarHoard extends SavedData {
    public static final int STARS = 7;
    private static final String FILE = "codex_spellbrew_stars";
    private static final int TRIES = 200;
    private static final long DAY = 24L * 60 * 60 * 1000;

    static final class Star {
        private int stamp;
        boolean hidden;
        int x;
        int z;
        /** Where exactly it lies. Settled when someone first comes near. */
        @Nullable BlockPos spot;
        /** Real time when a player last had it. */
        private long lastCarried;
    }

    private final Star[] stars = new Star[STARS];
    private boolean scattered;
    /** The stars are up in the sky with Aurelios. Still set after a restart if the server stopped in between. */
    private boolean inSky;

    private StarHoard() {
        for (int i = 0; i < STARS; i++) {
            stars[i] = new Star();
        }
    }

    public static StarHoard of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(StarHoard::new, StarHoard::read), FILE);
    }

    private static StarHoard read(CompoundTag tag, HolderLookup.Provider registries) {
        StarHoard hoard = new StarHoard();
        hoard.scattered = tag.getBoolean("scattered");
        hoard.inSky = tag.getBoolean("in_sky");
        ListTag list = tag.getList("stars", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(STARS, list.size()); i++) {
            CompoundTag one = list.getCompound(i);
            Star star = hoard.stars[i];
            star.stamp = one.getInt("stamp");
            star.hidden = one.getBoolean("hidden");
            star.x = one.getInt("x");
            star.z = one.getInt("z");
            star.spot = one.contains("spot") ? BlockPos.of(one.getLong("spot")) : null;
            star.lastCarried = one.getLong("carried");
        }
        return hoard;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        tag.putBoolean("scattered", scattered);
        tag.putBoolean("in_sky", inSky);
        ListTag list = new ListTag();
        for (Star star : stars) {
            CompoundTag one = new CompoundTag();
            one.putInt("stamp", star.stamp);
            one.putBoolean("hidden", star.hidden);
            one.putInt("x", star.x);
            one.putInt("z", star.z);
            if (star.spot != null) {
                one.putLong("spot", star.spot.asLong());
            }
            one.putLong("carried", star.lastCarried);
            list.add(one);
        }
        tag.put("stars", list);
        return tag;
    }

    /** Stars count from 1, like the runes in them. */
    Star star(int number) {
        return stars[number - 1];
    }

    boolean scattered() {
        return scattered;
    }

    boolean inSky() {
        return inSky;
    }

    /** They leave the pocket: every item of them is worthless from now on, and nobody can find one until they scatter. */
    void rise() {
        inSky = true;
        for (Star star : stars) {
            star.stamp++;
            star.hidden = false;
            star.spot = null;
            star.lastCarried = System.currentTimeMillis();
        }
        setDirty();
    }

    int stamp(int number) {
        return star(number).stamp;
    }

    /** Whether an item with this stamp is the one real star. */
    boolean isReal(int number, int stamp) {
        return scattered && !star(number).hidden && star(number).stamp == stamp;
    }

    void taken(int number) {
        Star star = star(number);
        star.hidden = false;
        star.spot = null;
        carried(number);
    }

    void carried(int number) {
        star(number).lastCarried = System.currentTimeMillis();
        setDirty();
    }

    boolean forgotten(int number) {
        int days = WishSettings.lostAfterDays;
        return days > 0 && !star(number).hidden && System.currentTimeMillis() - star(number).lastCarried > days * DAY;
    }

    void settled(int number, BlockPos spot) {
        star(number).spot = spot;
        setDirty();
    }

    public void scatterAll(ServerLevel overworld) {
        scattered = true;
        inSky = false;
        for (int number = 1; number <= STARS; number++) {
            scatter(overworld, number);
        }
    }

    /** Hides one star somewhere on land, without loading anything. Any item of it still around is worthless from now on. */
    void scatter(ServerLevel overworld, int number) {
        Star star = star(number);
        star.stamp++;
        star.hidden = true;
        star.spot = null;
        RandomSource random = overworld.random;
        WorldEdge edge = WorldEdge.of(overworld).orElse(null);
        boolean anywhere = edge != null && WishSettings.withinBorder;
        BlockPos middle = overworld.getSharedSpawnPos();
        int[] range = WishSettings.distance;
        boolean inside = false;
        for (int i = 0; i < TRIES; i++) {
            int x;
            int z;
            if (anywhere) {
                int[] place = edge.anywhere(random);
                x = place[0];
                z = place[1];
            } else {
                double angle = random.nextDouble() * Math.PI * 2;
                int far = Mth.nextInt(random, range[0], range[1]);
                x = middle.getX() + (int) (Math.cos(angle) * far);
                z = middle.getZ() + (int) (Math.sin(angle) * far);
            }
            boolean holds = edge == null || edge.holds(x, z);
            if (inside && !holds) {
                continue;
            }
            star.x = x;
            star.z = z;
            inside = holds;
            Holder<Biome> biome = overworld.getUncachedNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(overworld.getSeaLevel() + 4), QuartPos.fromBlock(z));
            if (holds && !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_RIVER)) {
                break;
            }
        }
        setDirty();
    }

    static boolean isNear(ServerLevel level, Star star) {
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(star.x), SectionPos.blockToSectionCoord(star.z)) != null;
    }
}
