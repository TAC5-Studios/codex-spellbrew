package com.tac5studios.codexspellbrew.potion;

import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import com.tac5studios.codexspellbrew.effect.GodCooldowns;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.List;
import java.util.Optional;

/** What happens when an Arcane Cauldron potion goes down. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Drinking {
    private static final String RENEWAL_READY = "codex_spellbrew.renewal_ready";
    private static final String MESSAGE = "message.codex_spellbrew.";

    /** Why this player can't drink it right now, or null. */
    public static Component problem(ArcanePotion potion, Player player) {
        if (potion == ArcanePotion.WYRMHEART && WyrmHearts.drinks(player) >= Stat.WYRMHEART_MAX.get()) {
            return Component.translatable(MESSAGE + "wyrmheart_full");
        }
        if (potion == ArcanePotion.RENEWAL) {
            long left = kept(player).getLong(RENEWAL_READY) - player.level().getGameTime();
            if (left > 0) {
                return Component.translatable(MESSAGE + "renewal_wait", (left + 1199) / 1200);
            }
            if (GodCooldowns.running(player).isEmpty()) {
                return Component.translatable(MESSAGE + "renewal_nothing");
            }
        }
        return null;
    }

    private static CompoundTag kept(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static MobEffectInstance effect(ArcanePotion potion) {
        return new MobEffectInstance(ModEffects.POTIONS.get(potion), 20 * potion.seconds().get());
    }

    public static void drink(ArcanePotion potion, Player player) {
        ServerLevel level = (ServerLevel) player.level();
        switch (potion) {
            case WYRMHEART -> {
                WyrmHearts.drink(player);
                level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY(0.7), player.getZ(), 14, 0.5, 0.6, 0.5, 0);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.6F);
            }
            case RENEWAL -> {
                Component enchant = GodCooldowns.clearOne(player);
                CompoundTag kept = kept(player);
                kept.putLong(RENEWAL_READY, level.getGameTime() + 1200L * Stat.RENEWAL_COOLDOWN.get());
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
                player.displayClientMessage(Component.translatable(MESSAGE + "renewed", enchant), true);
            }
            default -> {
                // Drinking it again starts over, also for what only happens at the start.
                player.removeEffect(ModEffects.POTIONS.get(potion));
                player.addEffect(effect(potion));
            }
        }
    }

    public static void throwUndying(ServerLevel level, Player player) {
        ItemStack bottle = new ItemStack(Items.SPLASH_POTION);
        bottle.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(ArcanePotion.UNDYING.color()), List.of(effect(ArcanePotion.UNDYING))));
        ThrownPotion thrown = new ThrownPotion(level, player);
        thrown.setItem(bottle);
        thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), -20, 0.5F, 1);
        level.addFreshEntity(thrown);
    }

    private Drinking() {
    }
}
