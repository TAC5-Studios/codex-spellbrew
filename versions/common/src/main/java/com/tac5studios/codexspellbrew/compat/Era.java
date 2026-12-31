package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;

import java.util.UUID;

/** The few calls that differ between the versions this jar runs on. */
public interface Era {
    Era NOW = load("Era");

    /** A particle one player sees from any distance. */
    void sendFar(ServerLevel level, ServerPlayer player, ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz);

    void passDoors(FlyingPathNavigation path);

    static UUID owner(OwnableEntity pet) {
        return pet.getOwnerUUID();
    }

    /** Whether a raised shield would stop this. */
    static boolean blocks(LivingEntity holder, DamageSource source, float amount) {
        return holder.isDamageSourceBlocked(source);
    }

    /** Picks the class made for the running version. */
    @SuppressWarnings("unchecked") // each name belongs to one interface
    static <T> T load(String name) {
        boolean newer;
        try {
            Class.forName("net.minecraft.world.item.equipment.EquipmentAsset", false, Era.class.getClassLoader());
            newer = true;
        } catch (ClassNotFoundException e) {
            newer = false;
        }
        int era = newer ? 4 : 3;
        try {
            return (T) Class.forName("com.tac5studios.codexspellbrew.compat.v" + era + "." + name + era).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
