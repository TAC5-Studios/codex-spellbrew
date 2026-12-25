package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/** The cooldowns of the God enchants someone wears or holds, for Renewal. */
public final class GodCooldowns {
    public static List<SpellEnchant> running(LivingEntity wearer) {
        List<SpellEnchant> out = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            for (GearEnchants.Applied applied : GearEnchants.on(wearer.getItemBySlot(slot))) {
                if (applied.tier() == Tier.GOD && !Cooldowns.ready(wearer, applied.enchant().id().getPath())) {
                    out.add(applied.enchant());
                }
            }
        }
        return out;
    }

    /** Clears one at random and returns its name. */
    public static Component clearOne(LivingEntity wearer) {
        List<SpellEnchant> running = running(wearer);
        SpellEnchant lucky = running.get(wearer.getRandom().nextInt(running.size()));
        Cooldowns.clear(wearer, lucky.id().getPath());
        if (wearer instanceof ServerPlayer player) {
            GodSpells.sendTimers(player);
        }
        return lucky.name();
    }

    private GodCooldowns() {
    }
}
