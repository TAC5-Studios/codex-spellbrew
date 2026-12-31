package com.tac5studios.codexspellbrew.drop;

import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import com.tac5studios.codexspellbrew.config.ShardSettings;
import com.tac5studios.codexspellbrew.config.ShardSettings.Group;
import com.tac5studios.codexspellbrew.effect.WeaponSpells;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** Shards from mob kills. Bosses and minibosses roll with higher tier weights. */
@SuppressWarnings("resource") // levels are the game's to close
public final class MobShardDrops {
    @SubscribeEvent
    public void onDrops(LivingDropsEvent event) {
        if (!Features.mobDrops) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (!(victim instanceof Mob) || victim.level().isClientSide()) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        if (ShardSettings.playerKillsOnly) {
            if (!(killer instanceof Player)) {
                return;
            }
            if (killer instanceof FakePlayer && !ShardSettings.fakePlayerKills) {
                return;
            }
        }
        // Shardcaller: one more roll per multiple, so the chance doubles.
        int rolls = killer instanceof Player player && PotionPowers.has(player, ArcanePotion.SHARDCALLER) ? Stat.SHARDCALLER_MULTIPLIER.get() : 1;
        for (int i = 0; i < rolls; i++) {
            ItemStack shard = ShardRoller.rollKill(victim.getRandom(), groupOf(victim));
            if (!shard.isEmpty()) {
                if (killer instanceof Player player) {
                    shard = WeaponSpells.seek(player, event.getSource(), shard);
                }
                ItemEntity item = new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), shard);
                item.setDefaultPickUpDelay();
                event.getDrops().add(item);
            }
        }
    }

    private static Group groupOf(LivingEntity victim) {
        if (victim.getType().is(Tags.EntityTypes.BOSSES)) {
            return Group.BOSS;
        }
        if (ShardSettings.MINIBOSSES.contains(BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()))) {
            return Group.MINIBOSS;
        }
        return Group.NORMAL;
    }
}
