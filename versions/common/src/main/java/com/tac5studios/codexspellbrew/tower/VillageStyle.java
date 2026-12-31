package com.tac5studios.codexspellbrew.tower;

import com.mojang.serialization.Codec;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;

/** What a tower is built of: the blocks of the villages in its biome, and how tall it carries its roof. */
public enum VillageStyle implements StringRepresentable {
    PLAINS(VillagerType.PLAINS, 1.0, 1.55,
            Blocks.STONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB, Blocks.COBBLESTONE, Blocks.WHITE_TERRACOTTA,
            Blocks.OAK_LOG, Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.OAK_SLAB, Blocks.OAK_FENCE, Blocks.OAK_TRAPDOOR, Blocks.OAK_DOOR,
            Blocks.OAK_PLANKS, Blocks.OAK_STAIRS, Blocks.COBBLESTONE, Blocks.PURPLE_CARPET, Blocks.PURPLE_BED, Blocks.GRASS_BLOCK),
    DESERT(VillagerType.DESERT, 0.85, 1.25,
            Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.CUT_SANDSTONE, Blocks.SMOOTH_SANDSTONE,
            Blocks.CHISELED_SANDSTONE, Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_STAIRS, Blocks.JUNGLE_SLAB, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_TRAPDOOR, Blocks.JUNGLE_DOOR,
            Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.ORANGE_TERRACOTTA, Blocks.CYAN_CARPET, Blocks.CYAN_BED, Blocks.SAND),
    SAVANNA(VillagerType.SAVANNA, 0.95, 1.9,
            Blocks.STONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB, Blocks.TERRACOTTA, Blocks.YELLOW_TERRACOTTA,
            Blocks.ACACIA_LOG, Blocks.ACACIA_PLANKS, Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.ACACIA_FENCE, Blocks.ACACIA_TRAPDOOR, Blocks.ACACIA_DOOR,
            Blocks.ACACIA_PLANKS, Blocks.ACACIA_STAIRS, Blocks.ACACIA_LOG, Blocks.ORANGE_CARPET, Blocks.ORANGE_BED, Blocks.GRASS_BLOCK),
    TAIGA(VillagerType.TAIGA, 1.2, 1.35,
            Blocks.STONE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB, Blocks.COBBLESTONE, Blocks.STRIPPED_SPRUCE_LOG,
            Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_DOOR,
            Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.COBBLESTONE, Blocks.LIGHT_BLUE_CARPET, Blocks.LIGHT_BLUE_BED, Blocks.PODZOL),
    SNOWY(VillagerType.SNOW, 1.1, 1.5,
            Blocks.STONE, Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB, Blocks.DIORITE, Blocks.SNOW_BLOCK,
            Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_DOOR,
            Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_STAIRS, Blocks.PACKED_ICE, Blocks.BLUE_CARPET, Blocks.BLUE_BED, Blocks.SNOW_BLOCK);

    public static final Codec<VillageStyle> CODEC = StringRepresentable.fromEnum(VillageStyle::values);

    /** Where towers of this kind stand on their own. */
    private final TagKey<Biome> biomes = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "magus_tower/" + getSerializedName()));
    final VillagerType folk;
    /** Roof height against the usual, and how much it sweeps out at the eaves. */
    final double steep;
    final double sweep;
    final Block rock;
    final Block stone;
    final Block stoneStairs;
    final Block stoneSlab;
    /** Walls of the bottom floor, and of the floors above. */
    final Block lowerWall;
    final Block upperWall;
    final Block timber;
    final Block planks;
    final Block stairs;
    final Block slab;
    final Block fence;
    final Block trapdoor;
    final Block door;
    final Block roof;
    final Block roofStairs;
    /** Runs up the eight edges of the roof. */
    final Block rib;
    final Block carpet;
    final Block bed;
    /** What lies on top of the mound. */
    final Block turf;

    VillageStyle(VillagerType folk, double steep, double sweep, Block rock, Block stone, Block stoneStairs, Block stoneSlab, Block lowerWall, Block upperWall,
                 Block timber, Block planks, Block stairs, Block slab, Block fence, Block trapdoor, Block door, Block roof, Block roofStairs, Block rib, Block carpet, Block bed, Block turf) {
        this.folk = folk;
        this.steep = steep;
        this.sweep = sweep;
        this.rock = rock;
        this.stone = stone;
        this.stoneStairs = stoneStairs;
        this.stoneSlab = stoneSlab;
        this.lowerWall = lowerWall;
        this.upperWall = upperWall;
        this.timber = timber;
        this.planks = planks;
        this.stairs = stairs;
        this.slab = slab;
        this.fence = fence;
        this.trapdoor = trapdoor;
        this.door = door;
        this.roof = roof;
        this.roofStairs = roofStairs;
        this.rib = rib;
        this.carpet = carpet;
        this.bed = bed;
        this.turf = turf;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The kind of tower that suits a biome, if any does. Snow goes before the forest under it. */
    static Optional<VillageStyle> of(Holder<Biome> biome) {
        for (VillageStyle style : new VillageStyle[]{SNOWY, DESERT, SAVANNA, TAIGA, PLAINS}) {
            if (biome.is(style.biomes)) {
                return Optional.of(style);
            }
        }
        return Optional.empty();
    }
}
