package com.tac5studios.codexspellbrew.tower;

import com.mojang.datafixers.util.Pair;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.TowerSettings;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Towers for land that was generated before the mod was there, in the same places as in new land. One is raised as a
 * player comes near, or when /locate asks for it, and kept as a real structure of the chunk it was meant for.
 */
public final class OldLand {
    private static final int LOOK_EVERY = 40;
    /** In chunks, well past what a player can see. */
    private static final int LOOK_FAR = 24;
    /** Chunks around the starting one that hold every spot a tower may stand on. */
    private static final int AROUND = 8;
    /** The same for a village, whose towers stand farther out. */
    private static final int AROUND_VILLAGE = 11;
    /** Blocks from a village for a second round, when its own paths and houses are in the way closer in. */
    private static final int[] FARTHER = {96, 112};
    private static final int SPOTS = 24;
    private static final int LEVEL_ENOUGH = 5;
    private static final int STEEPEST = 9;
    private static final int NO_GREENHOUSE = 20;
    private static final int WIDEST = 24;
    /** Half the width of the land a tower's blocks lie in, and how wide a strip of them goes up at once. */
    private static final int SPAN = 32;
    private static final int STRIP = 6;
    private static final int OUT_OF_SIGHT = 64;
    private static final int UNDERFOOT = 32;
    private static final int LATER = 2400;
    private static final int PATIENCE = 1200;
    /** Most towers one /locate may try to raise. */
    private static final int AT_ONCE = 3;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("codex_spellbrew_tower", Comparator.comparingLong(ChunkPos::toLong), PATIENCE);

    private static final Map<ResourceKey<Level>, OldLand> LEVELS = new HashMap<>();

    private final Long2LongOpenHashMap notBefore = new Long2LongOpenHashMap();
    private Job job;

    /** Starting chunks that need no more looking at: a tower stands there, or there is no room for one. */
    private static final class Judged extends SavedData {
        private static final Factory<Judged> FACTORY = new Factory<>(Judged::new, Judged::load);
        private final LongSet places = new LongOpenHashSet();

        private static Judged load(CompoundTag tag, HolderLookup.Provider registries) {
            Judged out = new Judged();
            for (long place : tag.getLongArray("places")) {
                out.places.add(place);
            }
            return out;
        }

        @Override
        public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
            tag.putLongArray("places", places.toLongArray());
            return tag;
        }

        private void add(ChunkPos place) {
            places.add(place.toLong());
            setDirty();
        }

        private static Judged of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(FACTORY, "codex_spellbrew_towers");
        }
    }

    /** The tower's own entry in this level's world generation. */
    private record Rules(ChunkGeneratorStructureState state, NearVillagePlacement placement, Holder<Structure> tower, List<NearVillagePlacement.Grid> grids) {
        private static Rules of(ServerLevel level) {
            ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
            for (Holder<StructureSet> set : state.possibleStructureSets()) {
                if (set.value().placement() instanceof NearVillagePlacement near && !set.value().structures().isEmpty()) {
                    return new Rules(state, near, set.value().structures().getFirst().structure(), near.grids(state));
                }
            }
            return null;
        }

        private boolean wanted(ChunkPos place) {
            return placement.isStructureChunk(state, place.x, place.z);
        }
    }

    /** One place being looked at, a spot each tick. */
    private static final class Job {
        private final ChunkPos place;
        private final long until;
        private final CompletableFuture<Boolean> generated;
        /** Worked out beside the main thread: asking the terrain for its shape takes long. Null in it means no tower belongs here. */
        private CompletableFuture<Search> opening;
        private Search search;
        private boolean loading;

        private Job(ChunkPos place, long until, CompletableFuture<Boolean> generated) {
            this.place = place;
            this.until = until;
            this.generated = generated;
        }
    }

    private enum Verdict {MORE, RAISED, NO_ROOM, PLAYERS_NEAR}

    /** What would stand there, and how far each building touches the ground around its middle. */
    private record Design(VillageStyle style, TowerPlan plan, TowerPlan glass, int foot, int glassFoot) {
        private static Design of(long seed, VillageStyle style) {
            TowerPlan plan = TowerPlan.tower(seed, style);
            TowerPlan glass = TowerPlan.greenhouse(seed, style);
            return new Design(style, plan, glass, reach(plan), reach(glass));
        }

        private static int reach(TowerPlan plan) {
            int most = 0;
            for (long key : plan.blocks.keySet()) {
                if (BlockPos.getY(key) <= 0) {
                    most = Math.max(most, Mth.ceil(Math.sqrt(Mth.square(BlockPos.getX(key)) + Mth.square(BlockPos.getZ(key)))));
                }
            }
            return most;
        }
    }

    /** Goes through the spots around a starting chunk and keeps the best. */
    private static final class Search {
        private final ServerLevel level;
        private final Holder<Structure> tower;
        private final ChunkPos place;
        /** The village's, or null for a tower on its own: then each spot's biome decides. */
        private final VillageStyle ofVillage;
        private final long seed;
        private final Map<BlockPos, Design> designs = new HashMap<>();
        private final int apart;
        private final List<BlockPos> spots = new ArrayList<>();
        private final TowerStructure.Land land;
        private boolean playersNear;
        /** Spots outside every tower's biome cost nothing, so they do not count as looking. */
        private boolean looked;
        private int next;
        private int best = Integer.MAX_VALUE;
        private TowerSite site;
        private TowerSite glassSite;
        private BlockPos middle;
        private Design design;
        /** Which part of raising it comes next, or -1 while still looking. */
        private int stage = -1;
        private int strip;

        private Search(ServerLevel level, Holder<Structure> tower, ChunkPos place, VillageStyle style, int apart, boolean hurry) {
            this.level = level;
            this.tower = tower;
            this.place = place;
            ofVillage = style;
            this.apart = apart;
            land = landOf(level);
            RandomSource random = RandomSource.create(level.getSeed() ^ place.toLong() * 0x9E3779B97F4A7C15L);
            seed = random.nextLong();
            if (style == null) {
                ring(random, TowerStructure.AROUND_ITSELF);
            } else {
                ring(random, TowerSettings.distance);
                ring(random, FARTHER);
            }
            rank(hurry);
        }

        private void ring(RandomSource random, int[] range) {
            double first = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < SPOTS; i++) {
                double angle = first + Math.PI * 2 * i / SPOTS;
                int far = Mth.nextInt(random, range[0], range[1]);
                spots.add(new BlockPos(place.getMiddleBlockX() + (int) Math.round(Math.cos(angle) * far), 0, place.getMiddleBlockZ() + (int) Math.round(Math.sin(angle) * far)));
            }
        }

        private record Slope(BlockPos spot, VillageStyle style, int steep) {
        }

        /** Null where no tower could stand. */
        private Slope slope(BlockPos spot) {
            VillageStyle style = ofVillage != null ? ofVillage : VillageStyle.of(land.biome(spot.getX(), spot.getZ())).orElse(null);
            if (style == null) {
                return null;
            }
            int[] lay = land.lay(spot.getX(), spot.getZ(), TowerStructure.MANY_SAMPLES);
            return lay[0] < level.getSeaLevel() || lay[1] - lay[0] > STEEPEST ? null : new Slope(spot, style, lay[1] - lay[0]);
        }

        /** The flattest first, going by the shape of the land alone: that needs no chunks. Hopeless ones are dropped. */
        private void rank(boolean hurry) {
            List<Slope> slopes = new ArrayList<>();
            if (hurry) {
                // Somebody is waiting for the answer on the main thread, so every core helps.
                List<CompletableFuture<Slope>> asked = spots.stream().map(spot -> CompletableFuture.supplyAsync(() -> slope(spot), Util.backgroundExecutor())).toList();
                asked.forEach(one -> slopes.add(one.join()));
            } else {
                spots.forEach(spot -> slopes.add(slope(spot)));
            }
            slopes.removeIf(Objects::isNull);
            slopes.sort(Comparator.comparingInt(Slope::steep));
            spots.clear();
            Map<VillageStyle, Design> made = new EnumMap<>(VillageStyle.class);
            for (Slope slope : slopes) {
                spots.add(slope.spot);
                designs.put(slope.spot, made.computeIfAbsent(slope.style, style -> Design.of(seed, style)));
            }
        }

        private BlockPos glassAt(BlockPos spot) {
            return TowerStructure.greenhouseAt(seed).rotate(turn(spot)).offset(spot);
        }

        private Rotation turn(BlockPos spot) {
            return ofVillage == null ? TowerStructure.facing(seed) : TowerStructure.facing(place, spot);
        }

        private boolean ready() {
            if (next >= spots.size() || stage >= 0) {
                return true;
            }
            BlockPos spot = spots.get(next);
            BlockPos beside = glassAt(spot);
            return TowerSite.ready(level, spot.getX(), spot.getZ(), WIDEST) && TowerSite.ready(level, beside.getX(), beside.getZ(), WIDEST);
        }

        /** For searches that cannot wait for the land to come in by itself. */
        private void load() {
            if (next < spots.size() && stage < 0) {
                BlockPos spot = spots.get(next);
                BlockPos beside = glassAt(spot);
                TowerSite.load(level, spot.getX(), spot.getZ(), WIDEST);
                TowerSite.load(level, beside.getX(), beside.getZ(), WIDEST);
            }
        }

        private Verdict step(int enough) {
            if (stage >= 0) {
                return raise();
            }
            if (next < spots.size()) {
                look(spots.get(next++));
                if (best > enough && next < spots.size()) {
                    return Verdict.MORE;
                }
            }
            if (site == null) {
                return playersNear ? Verdict.PLAYERS_NEAR : Verdict.NO_ROOM;
            }
            if (crowded(middle)) {
                return Verdict.PLAYERS_NEAR;
            }
            stage = 0;
            return Verdict.MORE;
        }

        private boolean crowded(BlockPos spot) {
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && Mth.square(player.getX() - spot.getX()) + Mth.square(player.getZ() - spot.getZ()) < apart * apart) {
                    return true;
                }
            }
            return false;
        }

        private void look(BlockPos spot) {
            if (crowded(spot)) {
                playersNear = true;
                return;
            }
            if (!level.getWorldBorder().isWithinBounds(spot)) {
                return;
            }
            Design here = designs.get(spot);
            looked = true;
            TowerSite land = TowerSite.survey(level, spot.getX(), spot.getZ(), here.foot);
            if (land == null || land.spread > STEEPEST || land.ground < level.getSeaLevel() - 1) {
                return;
            }
            BlockPos beside = glassAt(spot);
            TowerSite glassLand = TowerSite.survey(level, beside.getX(), beside.getZ(), here.glassFoot);
            if (glassLand != null && (glassLand.spread > STEEPEST || Math.abs(glassLand.ground - land.ground) > STEEPEST)) {
                glassLand = null;
            }
            int score = land.spread + (glassLand == null ? NO_GREENHOUSE : glassLand.spread / 3);
            if (score < best) {
                best = score;
                site = land;
                design = here;
                glassSite = glassLand;
                middle = new BlockPos(spot.getX(), land.ground, spot.getZ());
            }
        }

        /** A part each time, so that no single tick carries all of it. */
        private Verdict raise() {
            Rotation turn = turn(middle);
            BlockPos origin = middle.above(design.plan.mound);
            BlockPos beside = glassSite == null ? null : glassAt(middle).atY(glassSite.ground);
            switch (stage++) {
                case 0 -> {
                    // The greenhouse first: its slope must not eat into the tower's mound.
                    if (glassSite != null) {
                        glassSite.level();
                    }
                }
                case 1 -> site.level();
                case 2 -> {
                    if (beside != null) {
                        TowerBuilder.build(level, design.glass, design.style, beside, turn, BoundingBox.infinite(), seed);
                        TowerBuilder.settle(level, design.glass, beside, turn);
                    }
                }
                case 3 -> {
                    // One strip of it a tick.
                    int west = origin.getX() - SPAN + strip * STRIP;
                    TowerBuilder.blocks(level, design.plan, design.style, origin, turn, new BoundingBox(west, level.getMinBuildHeight(), origin.getZ() - SPAN, west + STRIP - 1, level.getMaxBuildHeight(), origin.getZ() + SPAN));
                    if (++strip * STRIP <= SPAN * 2) {
                        stage = 3;
                    }
                }
                default -> {
                    TowerBuilder.furnish(level, design.plan, design.style, origin, turn, BoundingBox.infinite(), seed);
                    TowerBuilder.settle(level, design.plan, origin, turn);
                    TowerBuilder.scatterRuneleaf(level, origin, design.plan.radius + 5, TowerPiece.WILD_OUTER, BoundingBox.infinite(), seed);
                    StructurePiecesBuilder pieces = new StructurePiecesBuilder();
                    if (beside != null) {
                        pieces.addPiece(new TowerPiece(seed, design.style, beside, turn, true));
                    }
                    pieces.addPiece(new TowerPiece(seed, design.style, origin, turn, false));
                    enter(new StructureStart(tower.value(), place, 0, pieces.build()));
                    return Verdict.RAISED;
                }
            }
            return Verdict.MORE;
        }

        /** Into the world's own books, as if it had been generated. */
        private void enter(StructureStart start) {
            ChunkAccess home = level.getChunk(place.x, place.z);
            home.setStartForStructure(tower.value(), start);
            level.onStructureStartsAvailable(home);
            BoundingBox box = start.getBoundingBox();
            for (int cx = SectionPos.blockToSectionCoord(box.minX()); cx <= SectionPos.blockToSectionCoord(box.maxX()); cx++) {
                for (int cz = SectionPos.blockToSectionCoord(box.minZ()); cz <= SectionPos.blockToSectionCoord(box.maxZ()); cz++) {
                    level.getChunk(cx, cz).addReferenceForStructure(tower.value(), place.toLong());
                }
            }
        }
    }

    /** Opens the search around a starting chunk, or nothing if no tower belongs there. In a hurry it is finished when this returns. */
    private static CompletableFuture<Search> open(ServerLevel level, Rules rules, ChunkPos chunk, int apart, boolean hurry) {
        if (rules.placement.onItsOwn(level.getSeed(), chunk.x, chunk.z)) {
            Supplier<Search> search = () -> landOf(level).besideVillage(chunk) ? null : new Search(level, rules.tower, chunk, null, apart, hurry);
            return hurry ? CompletableFuture.completedFuture(search.get()) : CompletableFuture.supplyAsync(search, Util.backgroundExecutor());
        }
        for (Map.Entry<Structure, StructureStart> entry : level.getChunk(chunk.x, chunk.z).getAllStarts().entrySet()) {
            Optional<Holder.Reference<Structure>> kind = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getResourceKey(entry.getKey())
                    .flatMap(key -> level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key));
            if (entry.getValue().isValid() && kind.isPresent() && kind.get().is(StructureTags.VILLAGE)) {
                VillageStyle style = TowerStructure.style(kind.get().key().location().getPath(), level.getBiome(chunk.getMiddleBlockPosition(level.getSeaLevel())));
                Supplier<Search> search = () -> new Search(level, rules.tower, chunk, style, apart, hurry);
                return hurry ? CompletableFuture.completedFuture(search.get()) : CompletableFuture.supplyAsync(search, Util.backgroundExecutor());
            }
        }
        return CompletableFuture.completedFuture(null);
    }

    private static boolean standing(ChunkAccess home, Rules rules) {
        StructureStart start = home.getStartForStructure(rules.tower.value());
        return start != null && start.isValid();
    }

    private static TowerStructure.Land landOf(ServerLevel level) {
        return new TowerStructure.Land(level.registryAccess(), level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), level, level.getSeed());
    }

    /** Whether the land there was generated to the end, without generating it. */
    private static CompletableFuture<Boolean> generated(ServerLevel level, ChunkPos chunk) {
        if (level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null) {
            return CompletableFuture.completedFuture(true);
        }
        return level.getChunkSource().chunkMap.read(chunk)
                .thenApply(tag -> tag.isPresent() && ChunkStatus.byName(tag.get().getString("Status")) == ChunkStatus.FULL)
                .exceptionally(e -> false);
    }

    @SubscribeEvent
    public void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !TowerSettings.towers || !TowerSettings.oldLand) {
            return;
        }
        OldLand here = LEVELS.computeIfAbsent(level.dimension(), key -> new OldLand());
        if (here.job != null) {
            here.work(level);
        } else if (level.getGameTime() % LOOK_EVERY == 0 && !level.players().isEmpty()) {
            here.look(level);
        }
    }

    @SuppressWarnings("unused") // called by the event bus
    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        LEVELS.clear();
    }

    /** The next place near a player that has not been looked at. */
    private void look(ServerLevel level) {
        Rules rules = Rules.of(level);
        if (rules == null) {
            return;
        }
        LongSet judged = Judged.of(level).places;
        long now = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            ChunkPos at = player.chunkPosition();
            for (NearVillagePlacement.Grid grid : rules.grids) {
                int spacing = grid.spacing();
                for (int gx = Math.floorDiv(at.x - LOOK_FAR, spacing); gx <= Math.floorDiv(at.x + LOOK_FAR, spacing); gx++) {
                    for (int gz = Math.floorDiv(at.z - LOOK_FAR, spacing); gz <= Math.floorDiv(at.z + LOOK_FAR, spacing); gz++) {
                        ChunkPos place = grid.pick().in(gx, gz);
                        long key = place.toLong();
                        if (place.getChessboardDistance(at) <= LOOK_FAR && !judged.contains(key) && notBefore.get(key) <= now && rules.wanted(place)) {
                            notBefore.put(key, now + LATER);
                            job = new Job(place, now + PATIENCE, generated(level, place));
                            return;
                        }
                    }
                }
            }
        }
    }

    private void work(ServerLevel level) {
        Job now = job;
        if (level.getGameTime() > now.until && (now.search == null || now.search.stage < 0)) {
            finish(level);
            return;
        }
        if (!now.generated.isDone()) {
            return;
        }
        if (!now.generated.join()) {
            finish(level);
            return;
        }
        if (!now.loading) {
            now.loading = true;
            level.getChunkSource().addRegionTicket(TICKET, now.place, around(), now.place);
            return;
        }
        if (now.search == null) {
            LevelChunk home = level.getChunkSource().getChunkNow(now.place.x, now.place.z);
            if (home == null) {
                return;
            }
            if (now.opening == null) {
                Rules rules = Rules.of(level);
                now.opening = rules == null || standing(home, rules) ? CompletableFuture.completedFuture(null) : open(level, rules, now.place, OUT_OF_SIGHT, false);
            }
            if (!now.opening.isDone()) {
                return;
            }
            if (now.opening.isCompletedExceptionally()) {
                CodexSpellbrew.LOGGER.warn("Could not look for a tower's place around {}", now.place);
                finish(level);
                return;
            }
            now.search = now.opening.join();
            if (now.search == null) {
                Judged.of(level).add(now.place);
                finish(level);
            }
            return;
        }
        if (!now.search.ready()) {
            return;
        }
        Verdict verdict = now.search.step(LEVEL_ENOUGH);
        if (verdict == Verdict.MORE) {
            return;
        }
        if (verdict != Verdict.PLAYERS_NEAR) {
            Judged.of(level).add(now.place);
        }
        if (verdict == Verdict.RAISED) {
            CodexSpellbrew.LOGGER.debug("Raised a Magus tower at {}", now.search.middle);
        }
        finish(level);
    }

    private static int around() {
        return TowerSettings.nearVillages ? AROUND_VILLAGE : AROUND;
    }

    private void finish(ServerLevel level) {
        if (job.loading) {
            level.getChunkSource().removeRegionTicket(TICKET, job.place, around(), job.place);
        }
        job = null;
    }

    /** What /locate, maps and other searches get: vanilla only knows how to look for its own kinds of placement. */
    public static Pair<BlockPos, Holder<Structure>> nearest(ServerLevel level, HolderSet<Structure> wanted, BlockPos from, int radius, boolean skipKnown, Pair<BlockPos, Holder<Structure>> found) {
        if (!TowerSettings.towers || !level.getServer().isSameThread()) {
            return found;
        }
        Rules rules = Rules.of(level);
        if (rules == null || !wanted.contains(rules.tower)) {
            return found;
        }
        int[] tries = {AT_ONCE};
        BlockPos best = null;
        for (NearVillagePlacement.Grid grid : rules.grids) {
            int spacing = grid.spacing();
            int gx = Math.floorDiv(SectionPos.blockToSectionCoord(from.getX()), spacing);
            int gz = Math.floorDiv(SectionPos.blockToSectionCoord(from.getZ()), spacing);
            for (int ring = 0; ring <= radius; ring++) {
                BlockPos here = inRing(level, rules, grid, gx, gz, ring, from, skipKnown, tries);
                if (here != null) {
                    // The next ring can still hold a closer one, just over the edge of its square.
                    BlockPos beyond = inRing(level, rules, grid, gx, gz, ring + 1, from, skipKnown, new int[1]);
                    here = beyond != null && flat(beyond, from) < flat(here, from) ? beyond : here;
                    best = best == null || flat(here, from) < flat(best, from) ? here : best;
                    break;
                }
            }
        }
        return best == null || found != null && flat(found.getFirst(), from) <= flat(best, from) ? found : Pair.of(best, rules.tower);
    }

    private static double flat(BlockPos a, BlockPos b) {
        return Mth.square((double) a.getX() - b.getX()) + Mth.square((double) a.getZ() - b.getZ());
    }

    private static BlockPos inRing(ServerLevel level, Rules rules, NearVillagePlacement.Grid grid, int gx, int gz, int ring, BlockPos from, boolean skipKnown, int[] tries) {
        List<ChunkPos> here = new ArrayList<>();
        for (int dx = -ring; dx <= ring; dx++) {
            int step = Math.abs(dx) == ring ? 1 : ring * 2;
            for (int dz = -ring; dz <= ring; dz += Math.max(1, step)) {
                ChunkPos place = grid.pick().in(gx + dx, gz + dz);
                if (rules.wanted(place)) {
                    here.add(place);
                }
            }
        }
        here.sort(Comparator.comparingDouble(place -> flat(place.getMiddleBlockPosition(0), from)));
        for (ChunkPos place : here) {
            BlockPos tower = towerOf(level, rules, place, skipKnown, tries);
            if (tower != null) {
                return tower;
            }
        }
        return null;
    }

    private static BlockPos towerOf(ServerLevel level, Rules rules, ChunkPos place, boolean skipKnown, int[] tries) {
        if (level.structureManager().checkStructurePresence(place, rules.tower.value(), rules.placement, skipKnown) == StructureCheckResult.START_NOT_PRESENT) {
            Judged judged = Judged.of(level);
            if (!TowerSettings.oldLand || tries[0] <= 0 || judged.places.contains(place.toLong()) || !generated(level, place).join()) {
                return null;
            }
            Search search = open(level, rules, place, UNDERFOOT, true).join();
            if (search == null) {
                judged.add(place);
                return null;
            }
            Verdict verdict;
            do {
                search.load();
                verdict = search.step(STEEPEST + STEEPEST / 3);
            } while (verdict == Verdict.MORE);
            if (search.looked) {
                tries[0]--;
            }
            if (verdict != Verdict.PLAYERS_NEAR) {
                judged.add(place);
            }
            if (verdict != Verdict.RAISED) {
                return null;
            }
        }
        StructureStart start = level.getChunk(place.x, place.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(rules.tower.value());
        if (start == null || !start.isValid() || skipKnown && !start.canBeReferenced()) {
            return null;
        }
        if (skipKnown) {
            level.structureManager().addReference(start);
        }
        return start.getPieces().stream().filter(piece -> piece instanceof TowerPiece tower && !tower.greenhouse()).findFirst()
                .map(piece -> ((TowerPiece) piece).middle()).orElse(null);
    }
}
