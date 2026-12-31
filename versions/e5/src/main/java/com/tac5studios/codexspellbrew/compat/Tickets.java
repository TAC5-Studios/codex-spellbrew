package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Keeps the land under a tower loaded while it is raised. */
public final class Tickets {
    private static final int PATIENCE = 1200;
    private static final DeferredRegister<TicketType> TYPES = DeferredRegister.create(Registries.TICKET_TYPE, CodexSpellbrew.MOD_ID);
    private static final DeferredHolder<TicketType, TicketType> TOWER = TYPES.register("tower", () -> new TicketType(PATIENCE, false, TicketType.TicketUse.LOADING_AND_SIMULATION));

    public static void add(ServerLevel level, ChunkPos middle, int around) {
        level.getChunkSource().addTicketWithRadius(TOWER.get(), middle, around);
    }

    public static void remove(ServerLevel level, ChunkPos middle, int around) {
        level.getChunkSource().removeTicketWithRadius(TOWER.get(), middle, around);
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    private Tickets() {
    }
}
