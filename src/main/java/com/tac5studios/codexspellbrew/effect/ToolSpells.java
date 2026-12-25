package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.BookData;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.drop.ShardRoller;
import com.tac5studios.codexspellbrew.herb.Herb;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** What the tool enchants do. */
@SuppressWarnings("resource") // levels are the game's to close
public final class ToolSpells {
    private static final Set<Herb> GOD_HERBS = EnumSet.of(Herb.ELDERBLOOM, Herb.HOLLOWROOT, Herb.CROWNTHORN);
    private static final Set<Herb> DEEP_HERBS = EnumSet.of(Herb.RUNELEAF, Herb.AGEMOSS, Herb.SOULVINE, Herb.DRAGONBLOOM, Herb.SUNROOT, Herb.GIANTCAP, Herb.EMBERROOT);
    private static final int ENCHANTING_POWER = 30;

    // Blocks

    @SubscribeEvent
    public void onDrops(BlockDropsEvent event) {
        ItemStack tool = event.getTool();
        if (event.isCanceled() || !(event.getBreaker() instanceof Player player) || !tool.isEnchanted()) {
            return;
        }
        ServerLevel level = event.getLevel();
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        // Silk Touch hands the block back, so it could be broken again and again.
        boolean silk = tool.getEnchantmentLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH)) > 0;
        Vec3 at = Vec3.atCenterOf(pos);
        int lvl = Spells.level(player, tool, "essence_tap");
        if (lvl > 0 && !silk && state.is(Tags.Blocks.ORES) && !event.getDrops().isEmpty() && Spells.rolls(player, tool, SpellNumbers.get("essence_tap.chance", lvl))) {
            drop(event, new ItemStack(ModItems.ESSENCE_OF_MAGIC.get()));
            SpellVisuals.motes(level, at, 0x6FF2EE, 14, 0.25, 0.05);
            SpellVisuals.sound(level, at, "essence_tap", 1, 1);
        }
        ItemStack herb = ripeCrop(state) ? verdant(level, player, tool, pos) : ItemStack.EMPTY;
        if (!herb.isEmpty()) {
            drop(event, herb);
        }
        lvl = Spells.level(player, tool, "archivist");
        if (lvl > 0 && !silk && (state.is(Blocks.BOOKSHELF) || state.is(Tags.Blocks.BOOKSHELVES)) && Spells.rolls(player, tool, SpellNumbers.get("archivist.chance", lvl))) {
            ItemStack book = archivistBook(level, player.getRandom());
            if (!book.isEmpty()) {
                drop(event, book);
                level.sendParticles(ModParticles.PAGE.get(), at.x, at.y, at.z, 16, 0.3, 0.3, 0.3, 0.12);
                SpellVisuals.sound(level, at, "archivist", 1, 1);
            }
        }
    }

    /** Verdant Rune: a herb from one ripe crop, or nothing. */
    private static ItemStack verdant(ServerLevel level, Player player, ItemStack tool, BlockPos pos) {
        int lvl = Spells.level(player, tool, "verdant_rune");
        if (lvl <= 0 || !(level.getBlockState(pos.below()).getBlock() instanceof FarmBlock)) {
            return ItemStack.EMPTY;
        }
        List<Herb> found = new ArrayList<>();
        for (String id : Discoveries.herbs(player)) {
            for (Herb herb : Herb.values()) {
                if (herb.id().equals(id) && (SpellNumbers.get("verdant_rune.divine_herbs") > 0 || !GOD_HERBS.contains(herb))) {
                    found.add(herb);
                }
            }
        }
        if (found.isEmpty() || !Spells.rolls(player, tool, SpellNumbers.get("verdant_rune.chance", lvl))) {
            return ItemStack.EMPTY;
        }
        Vec3 at = Vec3.atCenterOf(pos);
        int color = Spells.color(tool, "verdant_rune");
        SpellVisuals.runes(level, at, color, 5, 0.05);
        SpellVisuals.motes(level, at, 0x8FE05A, 10, 0.3, 0.03);
        SpellVisuals.sound(level, at, "verdant_rune", 1, 1);
        return new ItemStack(ModItems.HERBS.get(found.get(player.getRandom().nextInt(found.size()))).get());
    }

    /** Right-click harvesting from other mods replants the crop without breaking it, so look for a ripe crop that went back to a younger one. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onClickCrop(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack hoe = player.getMainHandItem();
        BlockPos pos = event.getPos();
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getLevel() instanceof ServerLevel level) || !ripeCrop(level.getBlockState(pos)) || Spells.level(player, hoe, "verdant_rune") <= 0) {
            return;
        }
        BlockState ripe = level.getBlockState(pos);
        Later.run(0, () -> {
            BlockState now = level.getBlockState(pos);
            if (now.is(ripe.getBlock()) && !ripeCrop(now)) {
                ItemStack herb = verdant(level, player, hoe, pos);
                if (!herb.isEmpty()) {
                    Block.popResource(level, pos, herb);
                }
            }
        });
    }

    private static void drop(BlockDropsEvent event, ItemStack stack) {
        ItemEntity item = new ItemEntity(event.getLevel(), event.getPos().getX() + 0.5, event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, stack);
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }

    private static boolean ripeCrop(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && state.is(BlockTags.CROPS) && crop.isMaxAge(state);
    }

    private static ItemStack archivistBook(ServerLevel level, RandomSource random) {
        Tier[] tiers = {Tier.COMMON, Tier.RARE, Tier.EPIC, Tier.LEGENDARY, Tier.S_CLASS};
        double[] weights = new double[tiers.length + 1];
        weights[0] = SpellNumbers.get("archivist.vanilla");
        for (int i = 0; i < tiers.length; i++) {
            weights[i + 1] = SpellNumbers.get("archivist." + tiers[i].id());
        }
        int pick = pick(weights, random);
        if (pick == 0) {
            return EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), ENCHANTING_POWER, level.registryAccess(),
                    level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getTag(EnchantmentTags.IN_ENCHANTING_TABLE));
        }
        if (pick < 0) {
            return ItemStack.EMPTY;
        }
        Tier tier = tiers[pick - 1];
        BookData data = BookData.rollAny(tier, random);
        if (data == null) {
            return ItemStack.EMPTY;
        }
        if (tier.ordinal() >= Tier.EPIC.ordinal()) {
            data = new BookData(data.enchant(), data.level(), (int) Math.min(100, SpellNumbers.get("archivist.success")), data.ascension(), data.attempts());
        }
        ItemStack book = new ItemStack(ModItems.BOOKS.get(tier).get());
        book.set(ModComponents.BOOK.get(), data);
        return book;
    }

    /** An index by weight, -1 when every weight is 0. */
    private static int pick(double[] weights, RandomSource random) {
        double total = 0;
        for (double weight : weights) {
            total += weight;
        }
        double roll = random.nextDouble() * total;
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) {
                return i;
            }
        }
        return -1;
    }

    // Deepcall

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onFished(ItemFishedEvent event) {
        Player player = event.getEntity();
        ItemStack rod = Spells.level(player, player.getMainHandItem(), "deepcall") > 0 ? player.getMainHandItem() : player.getOffhandItem();
        int lvl = Spells.level(player, rod, "deepcall");
        if (event.isCanceled() || lvl <= 0 || !(player.level() instanceof ServerLevel level) || !Spells.rolls(player, rod, SpellNumbers.get("deepcall.chance", lvl))) {
            return;
        }
        ItemStack catchOfTheDeep = fromTheDeep(level.random);
        if (catchOfTheDeep.isEmpty()) {
            return;
        }
        event.setCanceled(true);
        Vec3 at = event.getHookEntity().position();
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, catchOfTheDeep);
        Vec3 way = player.position().subtract(at);
        item.setDeltaMovement(way.x * 0.1, way.y * 0.1 + Math.sqrt(way.length()) * 0.08, way.z * 0.1);
        level.addFreshEntity(item);
        level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, level.random.nextInt(6) + 1));
        for (int i = 0; i < 18; i++) {
            SpellVisuals.one(level, SpellVisuals.tinted(ModParticles.POTION_SWIRL.get(), i % 3 == 0 ? 0xBFF6FF : 0x2C8FD0), at.add(0, -0.4, 0), new Vec3(0.7, 1.4, Math.PI * 2 * i / 18));
        }
        SpellVisuals.pulse(level, at, 1.6, 14, 0x55C8E8);
        SpellVisuals.sound(level, at, "deepcall", 1.1F, 1);
    }

    private static ItemStack fromTheDeep(RandomSource random) {
        return switch (pick(new double[]{SpellNumbers.get("deepcall.essence_shard"), SpellNumbers.get("deepcall.nautilus_shell"), SpellNumbers.get("deepcall.herb")}, random)) {
            case 0 -> ShardRoller.rollEssence(random);
            case 1 -> new ItemStack(Items.NAUTILUS_SHELL);
            case 2 -> new ItemStack(ModItems.HERBS.get(List.copyOf(DEEP_HERBS).get(random.nextInt(DEEP_HERBS.size()))).get());
            default -> ItemStack.EMPTY;
        };
    }

    // Runemend

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameTime() % 20 != 0) {
            return;
        }
        long time = player.level().getGameTime();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isDamaged()) {
                int lvl = Spells.level(player, stack, "runemend");
                if (lvl > 0 && time % Math.max(20, 20 * Math.round(SpellNumbers.get("runemend.seconds", lvl))) == 0) {
                    stack.setDamageValue(stack.getDamageValue() - 1);
                }
            }
        }
    }

    // Alchemist's Eye

    /** Called when a brew is done. Only a potion this player had brewed before can come out twice. */
    public static void brewed(ServerLevel level, BlockPos cauldron, Player player, ItemStack potion) {
        boolean known = Discoveries.potions(player).contains(Discoveries.idOf(potion));
        Discoveries.brewed(player, potion);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        int lvl = Spells.level(player, helmet, "alchemists_eye");
        if (!known || lvl <= 0 || !Spells.rolls(player, helmet, SpellNumbers.get("alchemists_eye.chance", lvl))) {
            return;
        }
        ItemHandlerHelper.giveItemToPlayer(player, potion.copy());
        SpellVisuals.swirl(level, player, Spells.color(helmet, "alchemists_eye"), 16);
        SpellVisuals.sound(level, Vec3.atCenterOf(cauldron), "alchemists_eye", 1, 1);
    }
}
