package com.tac5studios.codexspellbrew.effect;

import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Per-entity enchant cooldowns. Kept by id, so relogging doesn't reset them. */
@SuppressWarnings("resource") // levels are the game's to close
final class Cooldowns {
    private record Key(UUID entity, String enchant) {
    }

    private static final int CLEANUP_SIZE = 512;
    private static final Map<Key, Long> READY_AT = new HashMap<>();

    static boolean ready(LivingEntity entity, String enchant) {
        Long at = READY_AT.get(new Key(entity.getUUID(), enchant));
        return at == null || entity.level().getGameTime() >= at;
    }

    static void start(LivingEntity entity, String enchant, double seconds) {
        long now = entity.level().getGameTime();
        if (READY_AT.size() > CLEANUP_SIZE) {
            READY_AT.values().removeIf(at -> at <= now);
        }
        READY_AT.put(new Key(entity.getUUID(), enchant), now + Math.round(seconds * 20));
    }

    static int secondsLeft(LivingEntity entity, String enchant) {
        Long at = READY_AT.get(new Key(entity.getUUID(), enchant));
        return at == null ? 0 : (int) Math.max(0, (at - entity.level().getGameTime() + 19) / 20);
    }

    static void clear(LivingEntity entity, String enchant) {
        READY_AT.remove(new Key(entity.getUUID(), enchant));
    }

    static void clear() {
        READY_AT.clear();
    }

    private Cooldowns() {
    }
}
