package com.tac5studios.codexspellbrew.tower;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.attune.AttunedBlockEntity;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.config.TowerSettings;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.mixin.VillagerInvoker;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModVillagers;
import com.tac5studios.codexspellbrew.warp.WarpPadBlockEntity;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.Optional;

/** Puts a plan into the world, one chunk's worth at a time. */
final class TowerBuilder {
    /** Without shaking the neighbours: half a tower has lanterns with nothing to hang from yet. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int DEEPEST = 24;
    /** He starts as an Apprentice, so he has the Grimoire from the first day. */
    private static final int LEVEL = 2;
    private static final int LEVEL_XP = 10;

    static BlockPos at(BlockPos plan, BlockPos origin, Rotation turn) {
        return plan.rotate(turn).offset(origin);
    }

    static void build(WorldGenLevel level, TowerPlan plan, VillageStyle style, BlockPos origin, Rotation turn, BoundingBox box, long seed) {
        blocks(level, plan, style, origin, turn, box);
        furnish(level, plan, style, origin, turn, box, seed);
    }

    static void blocks(WorldGenLevel level, TowerPlan plan, VillageStyle style, BlockPos origin, Rotation turn, BoundingBox box) {
        BlockPos.MutableBlockPos from = new BlockPos.MutableBlockPos();
        for (Long2ObjectMap.Entry<BlockState> entry : plan.blocks.long2ObjectEntrySet()) {
            from.set(entry.getLongKey());
            BlockPos pos = at(from, origin, turn);
            if (!box.isInside(pos)) {
                continue;
            }
            BlockState state = entry.getValue().rotate(level, pos, turn);
            if (state.isAir() && level.isEmptyBlock(pos)) {
                continue;
            }
            level.setBlock(pos, state, QUIET);
            if (state.getBlock() instanceof CrossCollisionBlock && level instanceof WorldGenRegion) {
                // Fences and panes find their neighbours once the chunk is whole.
                level.getChunk(pos).markPosForPostprocessing(pos);
            }
        }
        support(level, plan, style, origin, turn, box);
    }

    /** What is in the chests and on the shelves, and the Magus. The blocks have to stand by then. */
    static void furnish(WorldGenLevel level, TowerPlan plan, VillageStyle style, BlockPos origin, Rotation turn, BoundingBox box, long seed) {
        for (int i = 0; i < plan.extras.size(); i++) {
            TowerPlan.Extra extra = plan.extras.get(i);
            BlockPos pos = at(extra.pos(), origin, turn);
            if (box.isInside(pos)) {
                furnish(level, extra, style, pos, RandomSource.create(seed ^ i * 0x9E3779B97F4A7C15L));
            }
        }
    }

    /** Rock down to solid ground, so nothing hangs in the air on a slope. */
    private static void support(WorldGenLevel level, TowerPlan plan, VillageStyle style, BlockPos origin, Rotation turn, BoundingBox box) {
        int lowest = plan.lowest();
        for (Long2ObjectMap.Entry<BlockState> entry : plan.blocks.long2ObjectEntrySet()) {
            BlockPos from = BlockPos.of(entry.getLongKey());
            if (from.getY() != lowest || entry.getValue().isAir()) {
                continue;
            }
            BlockPos.MutableBlockPos pos = at(from, origin, turn).mutable();
            if (!box.isInside(pos)) {
                continue;
            }
            for (int i = 0; i < DEEPEST; i++) {
                pos.move(0, -1, 0);
                if (level.isOutsideBuildHeight(pos) || level.getBlockState(pos).isSolidRender(level, pos)) {
                    break;
                }
                level.setBlock(pos, style.rock.defaultBlockState(), QUIET);
            }
        }
    }

    /** Runeleaf grows wild around towers and nowhere else. */
    static void scatterRuneleaf(WorldGenLevel level, BlockPos origin, int inner, int outer, BoundingBox box, long seed) {
        RandomSource random = RandomSource.create(seed);
        BlockState herb = ModBlocks.HERBS.get(Herb.RUNELEAF).get().wild();
        for (int i = 0; i < TowerSettings.runeleaf; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double far = inner + random.nextDouble() * (outer - inner);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * far);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * far);
            if (!box.isInside(x, box.minY(), z)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            BlockState ground = level.getBlockState(pos.below());
            if (level.isEmptyBlock(pos) && (ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND) || ground.is(Blocks.SNOW_BLOCK)) && herb.canSurvive(level, pos)) {
                level.setBlock(pos, herb, QUIET);
            }
        }
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "chests/magus_" + name));
    }

    private static void furnish(WorldGenLevel level, TowerPlan.Extra extra, VillageStyle style, BlockPos pos, RandomSource random) {
        if (extra.kind() == TowerPlan.Kind.CHEST) {
            RandomizableContainer.setBlockEntityLootTable(level, random, pos, loot(extra.detail()));
            return;
        }
        if (extra.kind() == TowerPlan.Kind.MAGUS) {
            spawnMagus(level, style, pos);
            return;
        }
        BlockEntity block = level.getBlockEntity(pos);
        switch (extra.kind()) {
            case SHELF -> {
                if (block instanceof ChiseledBookShelfBlockEntity shelf) {
                    fill(level, shelf, pos, random);
                }
            }
            case LECTERN -> {
                if (block instanceof LecternBlockEntity lectern) {
                    lectern.setBook(book(level, random));
                    level.setBlock(pos, level.getBlockState(pos).setValue(LecternBlock.HAS_BOOK, true), QUIET);
                }
            }
            case WARP_PAD -> {
                if (block instanceof WarpPadBlockEntity pad) {
                    pad.furnish(Blocks.AMETHYST_BLOCK, extra.detail());
                }
            }
            case ATTUNED -> {
                if (block instanceof AttunedBlockEntity attuned) {
                    attuned.attune(AttunedBlockEntity.MAGUS);
                }
            }
            case HEART -> {
                if (block instanceof RuneHeartBlockEntity heart) {
                    String[] size = extra.detail().split(" ");
                    heart.measure(Integer.parseInt(size[0]), Integer.parseInt(size[1]));
                }
            }
            default -> {
            }
        }
    }

    private static void fill(WorldGenLevel level, ChiseledBookShelfBlockEntity shelf, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        NonNullList<ItemStack> books = NonNullList.withSize(ChiseledBookShelfBlockEntity.MAX_BOOKS_IN_STORAGE, ItemStack.EMPTY);
        for (int slot = 0; slot < books.size(); slot++) {
            if (random.nextInt(10) < 6) {
                books.set(slot, book(level, random));
                state = state.setValue(ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.get(slot), true);
            }
        }
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, books, level.registryAccess());
        level.setBlock(pos, state, QUIET);
        shelf.loadWithComponents(tag, level.registryAccess());
    }

    /** Mostly plain books, some enchanted, and now and then one of the Magus's own. */
    private static ItemStack book(WorldGenLevel level, RandomSource random) {
        int roll = random.nextInt(100);
        if (roll < 2) {
            Tier tier = random.nextInt(4) == 0 ? Tier.RARE : Tier.COMMON;
            BookData data = BookData.rollAny(tier, random);
            if (data != null) {
                ItemStack book = new ItemStack(ModItems.BOOKS.get(tier).get());
                book.set(ModComponents.BOOK.get(), data);
                return book;
            }
        }
        if (roll < 12) {
            HolderLookup.RegistryLookup<Enchantment> enchants = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            Optional<Holder<Enchantment>> pick = enchants.get(EnchantmentTags.IN_ENCHANTING_TABLE).flatMap(set -> set.getRandomElement(random));
            if (pick.isPresent()) {
                return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(pick.get(), 1 + random.nextInt(pick.get().value().getMaxLevel())));
            }
        }
        return new ItemStack(Items.BOOK);
    }

    private static void spawnMagus(WorldGenLevel level, VillageStyle style, BlockPos pos) {
        Villager magus = EntityType.VILLAGER.create(level.getLevel());
        if (magus == null) {
            return;
        }
        magus.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        magus.setVillagerData(new VillagerData(style.folk, ModVillagers.MAGUS.get(), 1));
        magus.getOffers();
        for (int next = 2; next <= LEVEL; next++) {
            magus.setVillagerData(magus.getVillagerData().setLevel(next));
            ((VillagerInvoker) magus).codex_spellbrew$learn();
        }
        magus.setVillagerXp(LEVEL_XP);
        magus.setPersistenceRequired();
        // What he looks for as a Magus, not as the villager without a job he was made as.
        magus.refreshBrain(level.getLevel());
        // The table he works at is his from the start.
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (level.getBlockState(near).is(ModBlocks.ARCANE_TABLE.get())) {
                magus.getBrain().setMemory(MemoryModuleType.JOB_SITE, GlobalPos.of(level.getLevel().dimension(), near.immutable()));
            }
        }
        level.addFreshEntityWithPassengers(magus);
    }

    /** For a tower raised by command, all at once in a finished world. */
    static void settle(WorldGenLevel level, TowerPlan plan, BlockPos origin, Rotation turn) {
        for (long key : plan.blocks.keySet()) {
            BlockPos pos = at(BlockPos.of(key), origin, turn);
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CrossCollisionBlock) {
                level.setBlock(pos, Block.updateFromNeighbourShapes(state, level, pos), QUIET);
            }
        }
    }

    private TowerBuilder() {
    }
}
