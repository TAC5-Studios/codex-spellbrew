package com.tac5studios.codexspellbrew.herb;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.compat.LandClaims;
import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.registry.ModAttachments;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Wild herbs for chunks that were generated before the mod was there, once each. */
public final class WildSowing {
    private static final int LOOKS_PER_TICK = 16;
    private static final int SOWN_PER_TICK = 2;
    private static final int CELLAR = 8;

    private final Map<ResourceKey<Level>, LongLinkedOpenHashSet> waiting = new HashMap<>();

    @SubscribeEvent
    public void onLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk) || !Features.wildHerbs) {
            return;
        }
        if (event.isNewChunk()) {
            chunk.setData(ModAttachments.HERBS_SOWN, true);
        } else if (Features.herbsInOldLand && !chunk.hasData(ModAttachments.HERBS_SOWN)) {
            waiting.computeIfAbsent(level.dimension(), key -> new LongLinkedOpenHashSet()).add(chunk.getPos().toLong());
        }
    }

    @SubscribeEvent
    public void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        LongLinkedOpenHashSet chunks = waiting.get(level.dimension());
        if (chunks == null || chunks.isEmpty()) {
            return;
        }
        int sown = 0;
        for (int i = Math.min(LOOKS_PER_TICK, chunks.size()); i > 0 && sown < SOWN_PER_TICK; i--) {
            long key = chunks.removeFirstLong();
            ChunkPos pos = new ChunkPos(key);
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null) {
                continue;
            }
            if (!surrounded(level, pos)) {
                chunks.add(key);
                continue;
            }
            sow(level, chunk);
            sown++;
        }
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        waiting.clear();
    }

    private static boolean surrounded(ServerLevel level, ChunkPos pos) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.getChunkSource().getChunkNow(pos.x + dx, pos.z + dz) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void sow(ServerLevel level, LevelChunk chunk) {
        ChunkPos pos = chunk.getPos();
        chunk.setData(ModAttachments.HERBS_SOWN, true);
        if (livedIn(level, chunk) || LandClaims.claimed(level, pos)) {
            return;
        }
        RandomSource random = RandomSource.create(level.getSeed() ^ pos.toLong() * 0x9E3779B97F4A7C15L);
        List<Holder.Reference<PlacedFeature>> herbs = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).holders()
                .filter(feature -> feature.key().location().getNamespace().equals(CodexSpellbrew.MOD_ID) && feature.key().location().getPath().startsWith("herb_")).toList();
        BlockPos corner = pos.getWorldPosition().atY(level.getMinBuildHeight());
        for (Holder.Reference<PlacedFeature> herb : herbs) {
            herb.value().placeWithBiomeCheck(level, level.getChunkSource().getGenerator(), random, corner);
        }
    }

    /** Chests, beds, furnaces and the like near the surface. */
    private static boolean livedIn(ServerLevel level, LevelChunk chunk) {
        for (BlockPos at : chunk.getBlockEntitiesPos()) {
            if (at.getY() > level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX(), at.getZ()) - CELLAR) {
                return true;
            }
        }
        return false;
    }
}
