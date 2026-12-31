package com.tac5studios.codexspellbrew.potion;

import com.tac5studios.codexspellbrew.compat.Era;
import net.minecraft.core.component.DataComponents;
import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What the Arcane Cauldron's potions do. */
@SuppressWarnings("resource") // levels are the game's to close
public final class PotionPowers {
    private static final ParticleOptions THRALL = new DustParticleOptions(0x7A3DF0, 1.1F);
    private static final double PULL = 0.45;
    private static final double CALM_RANGE = 48;
    private static final double THRALL_SIGHT = 24;

    private record Grudge(UUID mob, UUID player) {
    }

    /** Mobs a calm player has hit. They may fight back. */
    private static final Set<Grudge> GRUDGES = new HashSet<>();
    /** Mobs under Dominion and the player they fight for. */
    private static final Map<UUID, UUID> THRALLS = new HashMap<>();
    /** Nidhoggr's risen and the player who raised them. They keep the same rules as thralls. */
    private static final Map<UUID, UUID> FOLLOWERS = new HashMap<>();

    public static boolean has(LivingEntity entity, ArcanePotion potion) {
        return entity.hasEffect(ModEffects.POTIONS.get(potion));
    }

    private static int percentOf(Stat stat) {
        return 100 + stat.get();
    }

    static void started(ArcanePotion potion, LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        switch (potion) {
            case CALM -> {
                GRUDGES.removeIf(grudge -> grudge.player.equals(entity.getUUID()));
                for (Mob mob : level.getEntitiesOfClass(Mob.class, entity.getBoundingBox().inflate(CALM_RANGE), mob -> targetOf(mob) == entity)) {
                    forget(mob);
                }
            }
            case SUREFOOT -> entity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            case PURITY -> {
                for (var effect : List.copyOf(entity.getActiveEffects())) {
                    if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                        entity.removeEffect(effect.getEffect());
                    }
                }
            }
            case TITAN -> entity.setHealth(entity.getHealth() * percentOf(Stat.TITAN_MORE_HEALTH) / 100);
            case DRAGONHEART -> entity.clearFire();
            case DOMINION -> {
                if (entity instanceof Player player) {
                    recruit(level, player);
                }
            }
            default -> {
            }
        }
    }

    static void tick(ArcanePotion potion, LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        switch (potion) {
            case MAGNETISM -> pull(level, entity);
            // Freezing slows as well.
            case SUREFOOT -> entity.setTicksFrozen(0);
            case KINSHIP -> {
                for (LivingEntity pet : pets(level, entity)) {
                    if (pet.getHealth() < pet.getMaxHealth()) {
                        pet.heal(1);
                        level.sendParticles(ParticleTypes.HEART, pet.getX(), pet.getY(1) + 0.2, pet.getZ(), 1, 0.2, 0.1, 0.2, 0);
                    }
                }
            }
            case DOMINION -> {
                if (entity instanceof Player player) {
                    command(level, player);
                }
            }
            default -> {
            }
        }
    }

    // Magnetism

    private static void pull(ServerLevel level, LivingEntity entity) {
        if (entity.isSpectator()) {
            return;
        }
        double range = Stat.MAGNETISM_RANGE.get();
        Vec3 middle = entity.position().add(0, entity.getBbHeight() * 0.4, 0);
        for (Entity thing : level.getEntities(entity, entity.getBoundingBox().inflate(range), e -> e instanceof ItemEntity || e instanceof ExperienceOrb)) {
            // Freshly thrown items stay put, and other mods' conveyors keep theirs.
            if (thing instanceof ItemEntity item && (item.hasPickUpDelay() || item.getPersistentData().getBoolean("PreventRemoteMovement"))) {
                continue;
            }
            Vec3 way = middle.subtract(thing.position());
            double distance = way.length();
            if (distance > 0.6 && distance <= range) {
                thing.setDeltaMovement(way.scale(Math.min(PULL, distance) / distance));
                thing.hasImpulse = true;
            }
        }
    }

    // Kinship

    private static List<LivingEntity> pets(ServerLevel level, LivingEntity owner) {
        List<LivingEntity> pets = level.getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(Stat.KINSHIP_RANGE.get()),
                e -> e instanceof OwnableEntity pet && owner.getUUID().equals(Era.owner(pet)) && e.isAlive());
        pets.sort(Comparator.comparingDouble(owner::distanceToSqr));
        return pets.size() > Stat.KINSHIP_PETS.get() ? pets.subList(0, Stat.KINSHIP_PETS.get()) : pets;
    }

    // Dominion

    private static boolean isNoBoss(LivingEntity entity) {
        return !entity.getType().is(Tags.EntityTypes.BOSSES);
    }

    private static void recruit(ServerLevel level, Player player) {
        THRALLS.values().removeIf(player.getUUID()::equals);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(Stat.DOMINION_RANGE.get()),
                mob -> mob instanceof Enemy && mob.isAlive() && isNoBoss(mob))) {
            THRALLS.put(mob.getUUID(), player.getUUID());
            forget(mob);
            level.sendParticles(THRALL, mob.getX(), mob.getY(0.5), mob.getZ(), 24, 0.4, 0.6, 0.4, 0);
        }
    }

    private static UUID masterOf(LivingEntity mob) {
        UUID master = THRALLS.get(mob.getUUID());
        return master != null ? master : FOLLOWERS.get(mob.getUUID());
    }

    public static void follow(UUID mob, UUID player) {
        FOLLOWERS.put(mob, player);
    }

    public static List<Mob> followers(ServerLevel level, Player player) {
        List<Mob> out = new ArrayList<>();
        FOLLOWERS.forEach((mob, master) -> {
            if (master.equals(player.getUUID()) && level.getEntity(mob) instanceof Mob found && found.isAlive()) {
                out.add(found);
            }
        });
        return out;
    }

    /** True when the mob fights for the other one, or both fight for the same player. */
    public static boolean sameSide(LivingEntity mob, LivingEntity other) {
        UUID master = masterOf(mob);
        return master != null && (master.equals(other.getUUID()) || master.equals(masterOf(other))
                || other instanceof OwnableEntity pet && master.equals(Era.owner(pet)));
    }

    private static LivingEntity calledBy(Player master) {
        return master.getLastHurtMob() != null ? master.getLastHurtMob() : master.getLastHurtByMob();
    }

    /** Thralls leave villagers, golems and other players alone, unless their master fights them or they struck first. */
    private static boolean leavesAlone(LivingEntity mob, LivingEntity target) {
        UUID master = masterOf(mob);
        if (master == null || target instanceof Enemy || target == mob.getLastHurtByMob()) {
            return false;
        }
        Player player = mob.level().getPlayerByUUID(master);
        return player == null || calledBy(player) != target;
    }

    /** Keeps every thrall busy. */
    private static void command(ServerLevel level, Player player) {
        for (Map.Entry<UUID, UUID> thrall : THRALLS.entrySet()) {
            if (!thrall.getValue().equals(player.getUUID()) || !(level.getEntity(thrall.getKey()) instanceof Mob mob) || !mob.isAlive()) {
                continue;
            }
            level.sendParticles(THRALL, mob.getX(), mob.getY(1) + 0.3, mob.getZ(), 2, 0.15, 0.05, 0.15, 0);
            order(level, player, mob);
        }
    }

    /** One mob's orders: whoever its master fights, or else the nearest free monster. */
    public static void order(ServerLevel level, Player player, Mob mob) {
        LivingEntity called = calledBy(player);
        LivingEntity target = targetOf(mob);
        if (called != null && called.isAlive() && called != mob && !sameSide(mob, called) && mob.distanceTo(called) < THRALL_SIGHT) {
            attack(mob, called);
        } else if (target == null || !target.isAlive() || sameSide(mob, target) || leavesAlone(mob, target)) {
            level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(THRALL_SIGHT, 8, THRALL_SIGHT),
                            other -> other != mob && other instanceof Enemy && other.isAlive() && !sameSide(mob, other)).stream()
                    .min(Comparator.comparingDouble(mob::distanceToSqr)).ifPresentOrElse(other -> attack(mob, other), () -> {
                        if (target != null) {
                            forget(mob);
                        }
                    });
        }
    }

    private static LivingEntity targetOf(Mob mob) {
        LivingEntity target = mob.getTarget();
        return target != null ? target : mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                ? mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) : null;
    }

    public static void attack(Mob mob, LivingEntity target) {
        mob.setTarget(target);
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        }
    }

    /** Makes a mob drop its target and whatever it was angry about. */
    public static void forget(Mob mob) {
        mob.setTarget(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        mob.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
        mob.setLastHurtByMob(null);
        mob.getNavigation().stop();
    }

    @SubscribeEvent
    public void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        LivingEntity mob = event.getEntity();
        if (target == null || mob.level().isClientSide()) {
            return;
        }
        if (sameSide(mob, target) || leavesAlone(mob, target) || mob instanceof Enemy && isNoBoss(mob) && has(target, ArcanePotion.CALM)
                && !GRUDGES.contains(new Grudge(mob.getUUID(), target.getUUID()))) {
            event.setCanceled(true);
        }
    }

    // Effects that come and go

    @SubscribeEvent
    public void onExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() != null) {
            ended(event.getEntity(), event.getEffectInstance().getEffect().value());
        }
    }

    @SubscribeEvent
    public void onRemoved(MobEffectEvent.Remove event) {
        if (event.getEffectInstance() != null) {
            ended(event.getEntity(), event.getEffectInstance().getEffect().value());
        }
    }

    private static void ended(LivingEntity entity, MobEffect effect) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }
        if (effect == ModEffects.POTIONS.get(ArcanePotion.CALM).get()) {
            GRUDGES.removeIf(grudge -> grudge.player.equals(entity.getUUID()));
        } else if (effect == ModEffects.POTIONS.get(ArcanePotion.DOMINION).get()) {
            List<UUID> freed = new ArrayList<>();
            THRALLS.forEach((mob, master) -> {
                if (master.equals(entity.getUUID())) {
                    freed.add(mob);
                }
            });
            freed.forEach(THRALLS::remove);
            for (UUID id : freed) {
                if (level.getEntity(id) instanceof Mob mob) {
                    forget(mob);
                }
            }
        }
    }

    @SubscribeEvent
    public void onApplicable(MobEffectEvent.Applicable event) {
        MobEffect effect = event.getEffectInstance().getEffect().value();
        if (effect.getCategory() != MobEffectCategory.HARMFUL) {
            return;
        }
        LivingEntity entity = event.getEntity();
        boolean slowness = event.getEffectInstance().is(MobEffects.MOVEMENT_SLOWDOWN);
        if (has(entity, ArcanePotion.PURITY) || slowness && has(entity, ArcanePotion.SUREFOOT)
                || has(entity, ArcanePotion.IRON_GUT) && swallowing(entity)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    // Iron Gut

    /** The moment the last bite goes down, when food hands out its effects. */
    private static boolean swallowing(LivingEntity entity) {
        return entity.isUsingItem() && entity.getUseItemRemainingTicks() <= 0 && entity.getUseItem().has(DataComponents.FOOD);
    }

    @SubscribeEvent
    public void onEaten(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide() && has(player, ArcanePotion.IRON_GUT)) {
            FoodProperties food = event.getItem().get(DataComponents.FOOD);
            if (food != null) {
                float more = Stat.IRON_GUT_MORE_FOOD.get() / 100F;
                // Rounded up, so small snacks count too. The second number is a share of the first, saturation is worth twice that.
                int nutrition = (int) Math.ceil(food.nutrition() * more);
                if (nutrition > 0) {
                    player.getFoodData().eat(nutrition, food.nutrition() == 0 ? 0 : food.saturation() / food.nutrition() / 2);
                }
            }
        }
    }

    // Damage

    @SubscribeEvent
    public void onInvulnerable(EntityInvulnerabilityCheckEvent event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        DamageSource source = event.getSource();
        if (has(entity, ArcanePotion.WYRMBLOOD) || has(entity, ArcanePotion.DRAGONHEART)
                && (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE))) {
            event.setInvulnerable(true);
        }
    }

    @SubscribeEvent
    public void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker) {
            if (victim instanceof Mob && attacker instanceof Player && has(attacker, ArcanePotion.CALM)) {
                GRUDGES.add(new Grudge(victim.getUUID(), attacker.getUUID()));
            }
            if (attacker instanceof OwnableEntity pet && pet.getOwner() instanceof Player owner && has(owner, ArcanePotion.KINSHIP)
                    && owner.level() == level && pets(level, owner).contains(attacker)) {
                event.setAmount(event.getAmount() * percentOf(Stat.KINSHIP_MORE_DAMAGE) / 100);
            }
        }
        if (has(victim, ArcanePotion.STONESKIN) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * (100 - Stat.STONESKIN_LESS_DAMAGE.get()) / 100);
        }
    }

    /** Undying: whatever is left after armor can't take the last half heart. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void beforeDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (!has(entity, ArcanePotion.UNDYING) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        float most = Math.max(0, entity.getHealth() - 1);
        if (event.getNewDamage() > most) {
            event.setNewDamage(most);
            if (entity.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, entity.getX(), entity.getY(0.6), entity.getZ(), 18, 0.3, 0.5, 0.3, 0.25);
                level.playSound(null, entity.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 0.6F);
            }
        }
    }

    // Windward

    @SubscribeEvent
    public void onProjectile(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target
                && projectile.getOwner() != target && has(target, ArcanePotion.WINDWARD)) {
            event.setCanceled(true);
            if (projectile.level() instanceof ServerLevel level) {
                // Bends off to whichever side it was already passing.
                Vec3 way = projectile.getDeltaMovement();
                Vec3 off = projectile.position().subtract(target.position());
                float side = way.x * off.z - way.z * off.x >= 0 ? -1 : 1;
                projectile.setDeltaMovement(way.yRot(side * 1.1F).add(0, 0.12, 0).scale(0.8));
                projectile.hasImpulse = true;
                level.sendParticles(ParticleTypes.CLOUD, projectile.getX(), projectile.getY(), projectile.getZ(), 6, 0.1, 0.1, 0.1, 0.03);
                level.playSound(null, target.blockPosition(), SoundEvents.BREEZE_DEFLECT, SoundSource.PLAYERS, 0.7F, 1.3F);
            }
        }
    }

    // Plunder

    private static boolean plundered(LivingEntity victim, Entity killer) {
        return killer instanceof Player player && victim instanceof Mob mob && has(player, ArcanePotion.PLUNDER)
                && mob.getSpawnType() != EntitySpawnReason.SPAWNER && mob.getSpawnType() != EntitySpawnReason.TRIAL_SPAWNER;
    }

    // Early, so Spellbrew's own shards (Shardcaller's job) aren't in the list yet.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!plundered(victim, event.getSource().getEntity())) {
            return;
        }
        for (ItemEntity drop : List.copyOf(event.getDrops())) {
            // What a mob wore or carried exists once.
            if (worn(victim, drop.getItem())) {
                continue;
            }
            for (int i = 1; i < Stat.PLUNDER_MULTIPLIER.get(); i++) {
                ItemEntity copy = new ItemEntity(victim.level(), drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy());
                copy.setDefaultPickUpDelay();
                event.getDrops().add(copy);
            }
        }
    }

    private static boolean worn(LivingEntity victim, ItemStack stack) {
        if (stack.isStackable()) {
            return false;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (victim.getItemBySlot(slot).is(stack.getItem())) {
                return true;
            }
        }
        return stack.isDamageableItem();
    }

    @SubscribeEvent
    public void onExperience(LivingExperienceDropEvent event) {
        if (plundered(event.getEntity(), event.getAttackingPlayer())) {
            event.setDroppedExperience(event.getDroppedExperience() * Stat.PLUNDER_MULTIPLIER.get());
        }
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        GRUDGES.clear();
        THRALLS.clear();
        FOLLOWERS.clear();
    }
}
