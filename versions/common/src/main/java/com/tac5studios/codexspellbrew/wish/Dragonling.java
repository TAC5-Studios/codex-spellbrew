package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.compat.Nbt;
import com.tac5studios.codexspellbrew.compat.Era;
import java.util.Set;
import net.minecraft.world.entity.EntitySpawnReason;
import com.tac5studios.codexspellbrew.effect.SpellVisuals;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModEntities;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A tiny dragon that belongs to someone. It follows them anywhere, and nothing can hurt it. */
@SuppressWarnings("resource") // levels are the game's to close
public class Dragonling extends TamableAnimal implements FlyingAnimal {
    private static final EntityDataAccessor<Integer> DRAGON = SynchedEntityData.defineId(Dragonling.class, EntityDataSerializers.INT);
    private static final String KEY = "Dragon";
    /** Further away than this it doesn't fly after its owner, it is simply there. */
    private static final double LOST = 32;
    private static final int FLAP_EVERY = 9;

    /** The ones that are awake, by owner and by their own id, so that they can come along on every journey. */
    private static final Map<UUID, Map<UUID, Dragonling>> AWAKE = new ConcurrentHashMap<>();

    public Dragonling(EntityType<? extends Dragonling> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 12, false);
        setPathfindingMalus(PathType.DANGER_FIRE, -1);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.FLYING_SPEED, 0.75).add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new FollowOwnerGoal(this, 1, 4, 1.5F));
        goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 0.7));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected @NotNull PathNavigation createNavigation(@NotNull Level level) {
        FlyingPathNavigation out = new FlyingPathNavigation(this, level);
        out.setCanOpenDoors(false);
        out.setCanFloat(true);
        Era.NOW.passDoors(out);
        return out;
    }

    // What it is

    static Dragon dragonIn(CompoundTag pet) {
        Dragon dragon = Dragon.byId(pet.getString(KEY));
        return dragon == null ? Dragon.OUROBOROS : dragon;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DRAGON, 0);
    }

    public Dragon dragon() {
        return Dragon.byNumber(entityData.get(DRAGON));
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        Nbt.write(tag, data -> data.putString(KEY, dragon().id()));
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Dragon dragon = Dragon.byId(Nbt.read(tag).getString(KEY));
        entityData.set(DRAGON, dragon == null ? 0 : dragon.ordinal());
    }

    // Out of its egg and back into it

    /** Hatches next to its owner. The name on the egg is its name. */
    static void hatch(ServerPlayer owner, ItemStack egg, Vec3 at) {
        ServerLevel level = owner.serverLevel();
        Dragonling small = ModEntities.DRAGONLING.get().create(level, EntitySpawnReason.TRIGGERED);
        if (small == null) {
            return;
        }
        small.entityData.set(DRAGON, egg.getOrDefault(ModComponents.DRAGON.get(), Dragon.OUROBOROS).ordinal());
        small.setCustomName(egg.get(DataComponents.CUSTOM_NAME));
        small.moveTo(at.x, at.y, at.z, owner.getYRot() + 180, 0);
        small.tame(owner);
        level.addFreshEntity(small);
        level.broadcastEntityEvent(small, (byte) 7);
        small.sparkle(level);
        level.playSound(null, small.blockPosition(), ModSounds.DRAGONLING_HATCH.get(), SoundSource.NEUTRAL, 1, 1);
    }

    /** Back into the world from its owner's shoulder. */
    static boolean wake(ServerPlayer owner, CompoundTag pet, Vec3 at) {
        ServerLevel level = owner.serverLevel();
        Dragonling small = ModEntities.DRAGONLING.get().create(level, EntitySpawnReason.TRIGGERED);
        if (small == null) {
            return false;
        }
        Nbt.load(small, pet);
        small.setOrderedToSit(false);
        small.setInSittingPose(false);
        small.setDeltaMovement(Vec3.ZERO);
        small.fallDistance = 0;
        small.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
        return level.addFreshEntity(small);
    }

    public static ItemStack egg(Dragon dragon) {
        ItemStack out = new ItemStack(ModItems.DRAGONLING_EGG.get());
        out.set(ModComponents.DRAGON.get(), dragon);
        return out;
    }

    private ItemStack egg() {
        ItemStack out = egg(dragon());
        if (hasCustomName()) {
            out.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        return out;
    }

    private void sparkle(ServerLevel level) {
        SpellVisuals.runes(level, position().add(0, 0.3, 0), dragon().accent(), 10, 0.12);
    }

    @Override
    public @NotNull InteractionResult mobInteract(@NotNull Player player, @NotNull InteractionHand hand) {
        if (!isOwnedBy(player) || hand != InteractionHand.MAIN_HAND) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level) {
            if (player.isSecondaryUseActive() && player.getItemInHand(hand).isEmpty()) {
                sparkle(level);
                level.playSound(null, blockPosition(), ModSounds.DRAGONLING_HATCH.get(), SoundSource.NEUTRAL, 0.8F, 1.3F);
                ItemStack egg = egg();
                discard();
                ItemHandlerHelper.giveItemToPlayer(player, egg);
            } else {
                // Follows, sits, climbs up, and back to following when there is no room.
                if (isOrderedToSit() && !hasPassenger(e -> true) && player instanceof ServerPlayer owner && Shoulders.climb(owner, this)) {
                    level.playSound(null, player.blockPosition(), ModSounds.DRAGONLING_PURR.get(), SoundSource.NEUTRAL, 0.7F, 1.1F);
                    return InteractionResult.SUCCESS;
                }
                setOrderedToSit(!isOrderedToSit());
                jumping = false;
                navigation.stop();
                level.playSound(null, blockPosition(), ModSounds.DRAGONLING_PURR.get(), SoundSource.NEUTRAL, 0.7F, getVoicePitch());
            }
        }
        return InteractionResult.SUCCESS;
    }

    // Staying with its owner

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel) {
            UUID owner = Era.owner(this);
            if (owner != null && isAlive()) {
                AWAKE.computeIfAbsent(owner, id -> new ConcurrentHashMap<>()).put(getUUID(), this);
            }
            if (isFlying() && tickCount % FLAP_EVERY == 0 && !isSilent()) {
                level().playSound(null, blockPosition(), ModSounds.DRAGONLING_FLAP.get(), SoundSource.NEUTRAL, 0.12F, 0.9F + random.nextFloat() * 0.2F);
            }
        }
    }

    /** Called from {@link Follow} for as long as the owner is around. */
    private void keepUp(ServerPlayer owner) {
        if (isOrderedToSit() || isPassenger() || isLeashed() || owner.isSpectator() || !owner.isAlive()) {
            return;
        }
        if (owner.level() != level() || distanceToSqr(owner) > LOST * LOST) {
            Vec3 to = owner.position().add(0, 1, 0).subtract(owner.getLookAngle().multiply(1, 0, 1));
            if (!owner.level().noCollision(getType().getDimensions().makeBoundingBox(to))) {
                to = owner.position();
            }
            navigation.stop();
            teleport(new TeleportTransition(owner.serverLevel(), to, Vec3.ZERO, owner.getYRot(), 0, Set.of(), TeleportTransition.DO_NOTHING));
        }
    }

    /** Keeps an eye on every owner. */
    public static final class Follow {
        @SubscribeEvent
        public void onTick(PlayerTickEvent.Post event) {
            if (event.getEntity() instanceof ServerPlayer owner) {
                Map<UUID, Dragonling> mine = AWAKE.get(owner.getUUID());
                if (mine != null) {
                    mine.values().removeIf(Entity::isRemoved);
                    mine.values().forEach(small -> small.keepUp(owner));
                }
            }
        }
    }

    public static void forgetAll() {
        AWAKE.clear();
    }

    @Override
    protected void onBelowWorld() {
        LivingEntity owner = getOwner();
        if (owner != null) {
            setDeltaMovement(Vec3.ZERO);
            teleportTo(owner.getX(), owner.getY() + 1, owner.getZ());
        } else {
            setOrderedToSit(true);
            setNoGravity(true);
            teleportTo(getX(), level().getMinY() + 1, getZ());
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public boolean isInvulnerableTo(@NotNull ServerLevel level, @NotNull DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
    }

    /** Should it ever be killed, by a command, its egg is left. */
    @Override
    protected void dropAllDeathLoot(@NotNull ServerLevel level, @NotNull DamageSource source) {
        spawnAtLocation(level, egg());
    }

    // Small habits

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 way = getDeltaMovement();
        if (!onGround() && way.y < 0) {
            setDeltaMovement(way.multiply(1, 0.6, 1));
        }
    }

    @Override
    public boolean isFlying() {
        return !onGround() && !isInSittingPose();
    }

    @Override
    protected boolean canFlyToOwner() {
        return true;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, @NotNull BlockState state, @NotNull BlockPos pos) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(@NotNull Entity entity) {
    }

    @Override
    public boolean isFood(@NotNull ItemStack stack) {
        return false;
    }

    @Override
    public boolean canMate(@NotNull Animal other) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(@NotNull ServerLevel level, @NotNull AgeableMob other) {
        return null;
    }

    @Override
    public boolean isBaby() {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isInSittingPose() && random.nextInt(3) > 0 ? ModSounds.DRAGONLING_PURR.get() : ModSounds.DRAGONLING_CHIRP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    public @NotNull SoundSource getSoundSource() {
        return SoundSource.NEUTRAL;
    }

    @Override
    protected void playStepSound(@NotNull BlockPos pos, @NotNull BlockState state) {
    }
}
