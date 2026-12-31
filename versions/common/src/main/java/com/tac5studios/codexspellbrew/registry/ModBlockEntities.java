package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.attune.ArcaneBlockEntity;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternBlockEntity;
import com.tac5studios.codexspellbrew.table.ArcaneTableBlockEntity;
import com.tac5studios.codexspellbrew.tower.RuneHeartBlockEntity;
import com.tac5studios.codexspellbrew.warp.WarpPadBlockEntity;
import com.tac5studios.codexspellbrew.wish.WingDisplayBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CodexSpellbrew.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneTableBlockEntity>> ARCANE_TABLE = BLOCK_ENTITIES.register("arcane_table",
            () -> new BlockEntityType<>(ArcaneTableBlockEntity::new, ModBlocks.ARCANE_TABLE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneBlockEntity>> ARCANE_BLOCK = BLOCK_ENTITIES.register("arcane_block",
            () -> new BlockEntityType<>(ArcaneBlockEntity::new, ModBlocks.ARCANE_ANVIL.get(), ModBlocks.ARCANE_CAULDRON.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarpPadBlockEntity>> WARP_PAD = BLOCK_ENTITIES.register("warp_pad",
            () -> new BlockEntityType<>(WarpPadBlockEntity::new, ModBlocks.WARP_PAD.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RuneHeartBlockEntity>> RUNE_HEART = BLOCK_ENTITIES.register("rune_heart",
            () -> new BlockEntityType<>(RuneHeartBlockEntity::new, ModBlocks.RUNE_HEART.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MaterialLecternBlockEntity>> LECTERN = BLOCK_ENTITIES.register("lectern",
            () -> new BlockEntityType<>(MaterialLecternBlockEntity::new, ModBlocks.LECTERN.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WingDisplayBlockEntity>> WING_DISPLAY = BLOCK_ENTITIES.register("wing_display",
            () -> new BlockEntityType<>(WingDisplayBlockEntity::new, ModBlocks.WING_DISPLAY.get()));

    private ModBlockEntities() {
    }
}
