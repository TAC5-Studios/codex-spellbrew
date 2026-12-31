package com.tac5studios.codexspellbrew.drop;

import com.tac5studios.codexspellbrew.config.Features;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.config.PaperSettings;
import com.tac5studios.codexspellbrew.config.ShardSettings;
import com.tac5studios.codexspellbrew.config.WishSettings;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.grimoire.MissingPageItem;
import com.tac5studios.codexspellbrew.grimoire.RecipeItem;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.registry.ModItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** Potion Recipes and Missing Pages, from mobs and loot chests. */
@SuppressWarnings("resource") // levels are the game's to close
public final class PaperDrops {
    @SubscribeEvent
    public void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof Mob) || victim.level().isClientSide()) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        if (ShardSettings.playerKillsOnly && (!(killer instanceof Player) || killer instanceof FakePlayer && !ShardSettings.fakePlayerKills)) {
            return;
        }
        roll(victim.getRandom(), killer, PaperSettings.recipeMobs, PaperSettings.pageMobs, paper -> {
            ItemEntity item = new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), paper);
            item.setDefaultPickUpDelay();
            event.getDrops().add(item);
        });
    }

    private static void roll(RandomSource random, Entity finder, double recipeChance, double pageChance, Consumer<ItemStack> out) {
        // Fake players know nothing, so they find anything.
        Player player = finder instanceof ServerPlayer real && !(real instanceof FakePlayer) ? real : null;
        if (Features.customPotions && random.nextDouble() * 100 < recipeChance) {
            recipe(random, player, out);
        }
        // The pages tell how to call Aurelios, so they stay away when nobody can.
        if (WishSettings.stars && WishSettings.summoning && random.nextDouble() * 100 < pageChance) {
            page(random, player, out);
        }
    }

    private static void recipe(RandomSource random, Player player, Consumer<ItemStack> out) {
        List<ArcanePotion> left = new ArrayList<>(Arrays.asList(ArcanePotion.values()));
        if (player != null && PaperSettings.newRecipes) {
            List<String> known = Discoveries.potions(player);
            left.removeIf(potion -> known.contains(Discoveries.idOf(new ItemStack(ModItems.POTIONS.get(potion).get())))
                    || player.getInventory().contains(stack -> RecipeItem.potion(stack) == ModItems.POTIONS.get(potion).get() && stack.is(ModItems.POTION_RECIPE.get())));
        }
        List<Tier> tiers = PaperSettings.WEIGHTS.keySet().stream().filter(tier -> left.stream().anyMatch(potion -> potion.tier() == tier)).toList();
        int total = tiers.stream().mapToInt(PaperSettings.WEIGHTS::get).sum();
        if (total <= 0) {
            return;
        }
        int at = random.nextInt(total);
        for (Tier tier : tiers) {
            at -= PaperSettings.WEIGHTS.get(tier);
            if (at < 0) {
                List<ArcanePotion> here = left.stream().filter(potion -> potion.tier() == tier).toList();
                out.accept(RecipeItem.of(here.get(random.nextInt(here.size()))));
                return;
            }
        }
    }

    private static void page(RandomSource random, Player player, Consumer<ItemStack> out) {
        List<Integer> left = new ArrayList<>(IntStream.rangeClosed(1, MissingPageItem.PAGES).boxed().toList());
        if (player != null && PaperSettings.newPages) {
            List<Integer> back = Discoveries.pages(player);
            left.removeIf(page -> back.contains(page) || player.getInventory().contains(stack -> stack.is(ModItems.MISSING_PAGE.get()) && MissingPageItem.page(stack) == page));
        }
        if (!left.isEmpty()) {
            out.accept(MissingPageItem.of(left.get(random.nextInt(left.size()))));
        }
    }

    /** The same for every loot chest table (chests/...). */
    public static class Chests extends LootModifier {
        public static final MapCodec<Chests> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst).apply(inst, Chests::new));

        public Chests(LootItemCondition[] conditions) {
            super(conditions);
        }

        @Override
        protected @NotNull ObjectArrayList<ItemStack> doApply(@NotNull ObjectArrayList<ItemStack> loot, @NotNull LootContext context) {
            if (context.getQueriedLootTableId().getPath().startsWith("chests/")) {
                roll(context.getRandom(), context.getOptionalParameter(LootContextParams.THIS_ENTITY), PaperSettings.recipeChests, PaperSettings.pageChests, loot::add);
            }
            return loot;
        }

        @Override
        public @NotNull MapCodec<? extends IGlobalLootModifier> codec() {
            return CODEC;
        }
    }
}
