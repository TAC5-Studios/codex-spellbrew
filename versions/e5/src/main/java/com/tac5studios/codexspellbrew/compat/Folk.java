package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.registry.ModVillagers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerType;

/** What a villager is. */
public final class Folk {
    public static boolean isMagus(VillagerData data) {
        return data.profession().is(ModVillagers.MAGUS.getKey());
    }

    public static int level(VillagerData data) {
        return data.level();
    }

    public static VillagerData magus(ResourceKey<VillagerType> type, int level) {
        return new VillagerData(BuiltInRegistries.VILLAGER_TYPE.getOrThrow(type), ModVillagers.MAGUS, level);
    }

    private Folk() {
    }
}
