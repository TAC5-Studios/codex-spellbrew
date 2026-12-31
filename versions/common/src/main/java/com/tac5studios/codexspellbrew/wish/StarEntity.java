package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.registry.ModEntities;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** A hidden star lying in the world. Never saved: the hoard remembers it and lays it out again. */
@SuppressWarnings("resource") // levels are the game's to close
public class StarEntity extends Entity {
    private static final EntityDataAccessor<Integer> NUMBER = SynchedEntityData.defineId(StarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FEELS = SynchedEntityData.defineId(StarEntity.class, EntityDataSerializers.INT);
    private static final int FEEL_EVERY = 20;
    private static final int HUM_EVERY = 60;

    private int stamp;

    public StarEntity(EntityType<? extends StarEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    StarEntity(ServerLevel level, int number, int stamp) {
        this(ModEntities.CELESTIAL_STAR.get(), level);
        entityData.set(NUMBER, number);
        this.stamp = stamp;
    }

    public int number() {
        return entityData.get(NUMBER);
    }

    int stamp() {
        return stamp;
    }

    /** How many other stars are close, 0 to 6. */
    public int feels() {
        return entityData.get(FEELS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(NUMBER, 1);
        builder.define(FEELS, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (tickCount % FEEL_EVERY == 0) {
                StarHoard hoard = StarHoard.of(level.getServer());
                if (!hoard.star(number()).hidden || hoard.stamp(number()) != stamp) {
                    discard();
                    return;
                }
                entityData.set(FEELS, StarKeeper.feels(this));
            }
            if (tickCount % HUM_EVERY == 0) {
                StarKeeper.hum(level, position(), feels());
            }
        } else if (random.nextInt(Math.max(2, 9 - feels())) == 0) {
            level().addParticle(ColorParticleOption.create(ModParticles.PAGE_RUNE.get(), 0xFF000000 | StarItem.color(number())),
                    getX() + (random.nextDouble() - 0.5) * 0.5, getY() + 0.1, getZ() + (random.nextDouble() - 0.5) * 0.5, 0, 0.012, 0);
        }
    }

    @Override
    public @NotNull InteractionResult interact(@NotNull Player player, @NotNull InteractionHand hand) {
        if (player instanceof ServerPlayer finder) {
            StarKeeper.take(finder, this);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
    }
}
