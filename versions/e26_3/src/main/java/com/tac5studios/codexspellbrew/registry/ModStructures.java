package com.tac5studios.codexspellbrew.registry;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.tower.NearVillagePlacement;
import com.tac5studios.codexspellbrew.tower.TowerPiece;
import com.tac5studios.codexspellbrew.tower.TowerStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Magus tower as world generation knows it. */
public final class ModStructures {
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, CodexSpellbrew.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, CodexSpellbrew.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends StructurePlacement>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, CodexSpellbrew.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<TowerStructure>> MAGUS_TOWER = TYPES.register("magus_tower", () -> () -> TowerStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TOWER_PIECE = PIECES.register("magus_tower", () -> TowerPiece::new);
    public static final DeferredHolder<MapCodec<? extends StructurePlacement>, MapCodec<NearVillagePlacement>> NEAR_VILLAGE = PLACEMENTS.register("near_village", () -> NearVillagePlacement.CODEC);

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        PIECES.register(modBus);
        PLACEMENTS.register(modBus);
    }

    private ModStructures() {
    }
}
