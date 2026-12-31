package com.tac5studios.codexspellbrew.registry;

import com.google.common.collect.ImmutableSet;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.table.ArcaneTableBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.stream.Collectors;

/** The Magus and the job site he works at. */
public final class ModVillagers {
    private static final DeferredRegister<PoiType> POI = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, CodexSpellbrew.MOD_ID);
    private static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, CodexSpellbrew.MOD_ID);

    /** Only a table in a complete L counts. */
    public static final DeferredHolder<PoiType, PoiType> JOB_SITE = POI.register("magus", () -> new PoiType(
            ModBlocks.ARCANE_TABLE.get().getStateDefinition().getPossibleStates().stream().filter(state -> state.getValue(ArcaneTableBlock.JOB_SITE)).collect(Collectors.toUnmodifiableSet()), 1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> MAGUS = PROFESSIONS.register("magus", () -> new VillagerProfession(
            "magus", site -> site.is(JOB_SITE.getKey()), site -> site.is(JOB_SITE.getKey()), ImmutableSet.of(), ImmutableSet.of(), ModSounds.MAGUS_WORK.get()));

    public static void register(IEventBus modBus) {
        POI.register(modBus);
        PROFESSIONS.register(modBus);
    }

    private ModVillagers() {
    }
}
