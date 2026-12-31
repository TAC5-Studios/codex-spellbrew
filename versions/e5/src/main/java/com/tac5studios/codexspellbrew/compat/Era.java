package com.tac5studios.codexspellbrew.compat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** The few calls that differ between versions. */
public final class Era {
    public static final Era NOW = new Era();

    private Era() {
    }

    /** A particle one player sees from any distance. */
    public void sendFar(ServerLevel level, ServerPlayer player, ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {
        level.sendParticles(player, particle, true, false, x, y, z, 0, dx, dy, dz, 1);
    }

    /** They always can on this version. */
    public void passDoors(FlyingPathNavigation path) {
    }

    public static UUID owner(OwnableEntity pet) {
        return pet.getOwnerReference() == null ? null : pet.getOwnerReference().getUUID();
    }

    /** Whether a raised shield would stop this. */
    public static boolean blocks(LivingEntity holder, DamageSource source, float amount) {
        ItemStack shield = holder.getItemBlockingWith();
        BlocksAttacks blocks = shield == null ? null : shield.get(DataComponents.BLOCKS_ATTACKS);
        if (blocks == null || blocks.bypassedBy().map(source::is).orElse(false) || source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return false;
        }
        double angle = Math.PI;
        Vec3 from = source.getSourcePosition();
        if (from != null) {
            Vec3 there = from.subtract(holder.position());
            angle = Math.acos(new Vec3(there.x, 0, there.z).normalize().dot(holder.calculateViewVector(0, holder.getYHeadRot())));
        }
        return blocks.resolveBlockedDamage(source, amount, angle) > 0;
    }
}
