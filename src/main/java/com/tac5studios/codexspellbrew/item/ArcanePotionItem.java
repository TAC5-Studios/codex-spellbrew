package com.tac5studios.codexspellbrew.item;

import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.potion.Drinking;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** A bottle from the Arcane Cauldron. Undying is thrown, the others are drunk. */
public class ArcanePotionItem extends TieredItem {
    private static final int DRINK_TICKS = 32;
    /** How long an Endless draught takes to fill up again. */
    private static final int ENDLESS_REST = 600;

    private final ArcanePotion potion;

    public ArcanePotionItem(ArcanePotion potion, Properties properties) {
        super(potion.tier(), properties);
        this.potion = potion;
    }

    public ArcanePotion potion() {
        return potion;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (potion == ArcanePotion.UNDYING) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.5F,
                    0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
            if (level instanceof ServerLevel server) {
                Drinking.throwUndying(server, player);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            stack.consume(1, player);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (!level.isClientSide()) {
            Component problem = Drinking.problem(potion, player);
            if (problem != null) {
                player.displayClientMessage(problem, true);
                return InteractionResultHolder.fail(stack);
            }
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public @NotNull ItemStack finishUsingItem(@NotNull ItemStack stack, @NotNull Level level, @NotNull LivingEntity drinker) {
        if (!(drinker instanceof Player player)) {
            return stack;
        }
        if (!level.isClientSide()) {
            // Checked again: something may have changed while drinking.
            if (Drinking.problem(potion, player) != null) {
                return stack;
            }
            Drinking.drink(potion, player);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        drinker.gameEvent(GameEvent.DRINK);
        if (stack.has(ModComponents.ENDLESS.get())) {
            player.getCooldowns().addCooldown(this, ENDLESS_REST);
            return stack;
        }
        stack.consume(1, player);
        if (player.hasInfiniteMaterials()) {
            return stack;
        }
        return new ItemStack(Items.GLASS_BOTTLE);
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return stack.has(ModComponents.ENDLESS.get()) || super.isFoil(stack);
    }

    @Override
    public int getUseDuration(@NotNull ItemStack stack, @NotNull LivingEntity user) {
        return potion == ArcanePotion.UNDYING ? 0 : DRINK_TICKS;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(@NotNull ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @NotNull TooltipContext context, @NotNull List<Component> lines, @NotNull TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.codex_spellbrew.tier", tier().displayName()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(getDescriptionId() + ".lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        if (stack.has(ModComponents.ENDLESS.get())) {
            lines.add(Component.translatable("tooltip.codex_spellbrew.endless").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Component.empty());
        Stat seconds = potion.seconds();
        if (seconds != null) {
            int s = seconds.shown();
            lines.add(Component.translatable("tooltip.codex_spellbrew." + (potion == ArcanePotion.UNDYING ? "splash" : "lasts"),
                    s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("tooltip.codex_spellbrew." + (potion == ArcanePotion.WYRMHEART ? "permanent" : "instant")).withStyle(ChatFormatting.GRAY));
        }
        effectLines().forEach(line -> lines.add(line.withStyle(ChatFormatting.BLUE)));
    }

    /** What it does, with this server's numbers. */
    public List<MutableComponent> effectLines() {
        int[] numbers = numbers();
        Object[] args = new Object[numbers.length];
        for (int i = 0; i < numbers.length; i++) {
            args[i] = numbers[i];
        }
        List<MutableComponent> lines = new ArrayList<>();
        for (int i = 1; i <= potion.lines(); i++) {
            lines.add(Component.translatable(getDescriptionId() + ".effect." + i, args));
        }
        return lines;
    }

    /** The settings its effect lines mention, in order. */
    private int[] numbers() {
        return switch (potion) {
            case STONESKIN -> shown(Stat.STONESKIN_LESS_DAMAGE);
            case MAGNETISM -> shown(Stat.MAGNETISM_RANGE);
            case KINSHIP -> shown(Stat.KINSHIP_MORE_DAMAGE, Stat.KINSHIP_HEAL_EVERY, Stat.KINSHIP_PETS, Stat.KINSHIP_RANGE);
            case PLUNDER -> shown(Stat.PLUNDER_MULTIPLIER);
            case HUNTERS_SENSE -> shown(Stat.HUNTERS_SENSE_RANGE);
            case PROSPECTOR -> shown(Stat.PROSPECTOR_RANGE);
            case SHARDCALLER -> shown(Stat.SHARDCALLER_MULTIPLIER);
            case RENEWAL -> shown(Stat.RENEWAL_COOLDOWN);
            case IRON_GUT -> shown(Stat.IRON_GUT_MORE_FOOD);
            case TITAN -> shown(Stat.TITAN_MORE_SIZE, Stat.TITAN_MORE_HEALTH, Stat.TITAN_MORE_ATTACK, Stat.TITAN_MORE_REACH);
            case WYRMHEART -> shown(Stat.WYRMHEART_HEARTS, Stat.WYRMHEART_MAX);
            case DOMINION -> shown(Stat.DOMINION_RANGE);
            default -> new int[0];
        };
    }

    private static int[] shown(Stat... stats) {
        int[] out = new int[stats.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = stats[i].shown();
        }
        return out;
    }
}
