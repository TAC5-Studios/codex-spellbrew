package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.registry.ModVillagers;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerType;

/** What a villager is. */
public final class Folk {
    public static boolean isMagus(VillagerData data) {
        return data.getProfession() == ModVillagers.MAGUS.get();
    }

    public static int level(VillagerData data) {
        return data.getLevel();
    }

    public static VillagerData magus(VillagerType type, int level) {
        return new VillagerData(type, ModVillagers.MAGUS.get(), level);
    }

    private Folk() {
    }
}
