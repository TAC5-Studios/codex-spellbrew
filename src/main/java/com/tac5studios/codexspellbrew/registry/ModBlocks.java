package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.anvil.ArcaneAnvilBlock;
import com.tac5studios.codexspellbrew.attune.Attunement;
import com.tac5studios.codexspellbrew.cauldron.ArcaneCauldronBlock;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.herb.HerbBlock;
import com.tac5studios.codexspellbrew.lectern.MaterialLecternBlock;
import com.tac5studios.codexspellbrew.table.ArcaneTableBlock;
import com.tac5studios.codexspellbrew.tower.RuneHeartBlock;
import com.tac5studios.codexspellbrew.tower.RunedObsidianBlock;
import com.tac5studios.codexspellbrew.warp.WarpPadBlock;
import com.tac5studios.codexspellbrew.wish.WingDisplayBlock;
import com.tac5studios.codexspellbrew.wish.WishLight;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CodexSpellbrew.MOD_ID);

    public static final DeferredBlock<ArcaneAnvilBlock> ARCANE_ANVIL = BLOCKS.registerBlock("arcane_anvil", ArcaneAnvilBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 1200.0F)
                    .sound(SoundType.ANVIL)
                    .lightLevel(state -> state.getValue(Attunement.AWAKE) ? 7 : 0)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK));

    // Breaks with anything: it holds a nether star, so it should never be lost to the wrong tool.
    public static final DeferredBlock<ArcaneTableBlock> ARCANE_TABLE = BLOCKS.registerBlock("arcane_table", ArcaneTableBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 1200.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(Attunement.AWAKE) ? 7 : 0)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK));

    public static final DeferredBlock<ArcaneCauldronBlock> ARCANE_CAULDRON = BLOCKS.registerBlock("arcane_cauldron", ArcaneCauldronBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(4.0F, 1200.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(Attunement.AWAKE) ? 11 : 4)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK));

    /** Air that shines, around a Lightbearer. */
    public static final DeferredBlock<WishLight> WISH_LIGHT = BLOCKS.registerBlock("wish_light", WishLight::new,
            BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable().noOcclusion().air().lightLevel(state -> 14));

    /** Dragon wings on a wall. */
    public static final DeferredBlock<WingDisplayBlock> WING_DISPLAY = BLOCKS.registerBlock("wing_display", WingDisplayBlock::new,
            BlockBehaviour.Properties.of().noCollission().instabreak().noOcclusion().sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY));

    /** Thin plates made of any stone, metal or crystal; the material sits in the block entity. */
    public static final DeferredBlock<WarpPadBlock> WARP_PAD = BLOCKS.registerBlock("warp_pad", WarpPadBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> 7)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK));

    /** Lecterns made of any block with a slab that isn't wood. */
    public static final DeferredBlock<MaterialLecternBlock> LECTERN = BLOCKS.registerBlock("lectern", MaterialLecternBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .pushReaction(PushReaction.BLOCK));

    public static final DeferredBlock<RunedObsidianBlock> RUNED_OBSIDIAN = BLOCKS.registerBlock("runed_obsidian", RunedObsidianBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> 9));

    public static final DeferredBlock<RuneHeartBlock> RUNE_HEART = BLOCKS.registerBlock("rune_heart", RuneHeartBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> 15));

    public static final Map<Herb, DeferredBlock<HerbBlock>> HERBS = new EnumMap<>(Herb.class);

    static {
        for (Herb herb : Herb.values()) {
            HERBS.put(herb, BLOCKS.registerBlock(herb.id(), properties -> new HerbBlock(herb == Herb.HOLLOWROOT, properties),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.PLANT)
                            .noCollission()
                            .instabreak()
                            .randomTicks()
                            .sound(SoundType.GRASS)
                            .lightLevel(state -> state.getValue(HerbBlock.AGE) == HerbBlock.RIPE ? herb.light() : 0)
                            .offsetType(BlockBehaviour.OffsetType.XZ)
                            .pushReaction(PushReaction.DESTROY)));
        }
    }

    private ModBlocks() {
    }
}
