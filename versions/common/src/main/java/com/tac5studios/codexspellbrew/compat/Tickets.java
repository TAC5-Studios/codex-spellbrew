package com.tac5studios.codexspellbrew.compat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.IEventBus;

import java.util.Comparator;

/** Keeps the land under a tower loaded while it is raised. */
public final class Tickets {
    private static final int PATIENCE = 1200;
    private static final TicketType<ChunkPos> TOWER = TicketType.create("codex_spellbrew_tower", Comparator.comparingLong(ChunkPos::toLong), PATIENCE);

    public static void add(ServerLevel level, ChunkPos middle, int around) {
        level.getChunkSource().addRegionTicket(TOWER, middle, around, middle);
    }

    public static void remove(ServerLevel level, ChunkPos middle, int around) {
        level.getChunkSource().removeRegionTicket(TOWER, middle, around, middle);
    }

    /** Later versions want their tickets registered. */
    @SuppressWarnings("unused")
    public static void register(IEventBus modBus) {
    }

    private Tickets() {
    }
}
