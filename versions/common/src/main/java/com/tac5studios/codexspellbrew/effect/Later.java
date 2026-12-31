package com.tac5studios.codexspellbrew.effect;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/** Things that happen once the current hit or tick is over and done. */
@SuppressWarnings("resource") // levels are the game's to close
final class Later {
    private record Task(long at, Runnable what) {
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static long now;

    /** 0 = at the end of this tick. */
    static void run(int ticks, Runnable what) {
        TASKS.add(new Task(now + ticks, what));
    }

    /** Magic damage from an enchant, on top of the hit that caused it. */
    static void blow(LivingEntity attacker, LivingEntity target, double hearts, int ticks) {
        blow(attacker, target, DamageTypes.INDIRECT_MAGIC, hearts, ticks);
    }

    static void blow(LivingEntity attacker, LivingEntity target, ResourceKey<DamageType> type, double hearts, int ticks) {
        run(ticks, () -> {
            if (hearts > 0 && target.isAlive() && target.level() instanceof ServerLevel level) {
                // Neither eaten by the hit before it nor in the way of the next one.
                int guard = target.invulnerableTime;
                target.invulnerableTime = 0;
                target.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), null, attacker), (float) (hearts * 2));
                target.invulnerableTime = guard;
            }
        });
    }

    static void tick() {
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(task -> {
            if (task.at > now) {
                return false;
            }
            due.add(task);
            return true;
        });
        now++;
        due.forEach(task -> task.what.run());
    }

    static void clear() {
        TASKS.clear();
    }

    private Later() {
    }
}
