package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.network.Vision;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Ouroboros, Bahamut, Leviathan, Vritra and Nidhoggr: the God enchants on weapons. */
@SuppressWarnings("resource") // levels are the game's to close
public final class DragonWeapons {
    private static final String CALLED = "codex_spellbrew.called";
    private static final String RISEN = "codex_spellbrew.risen";
    private static final String OWNER = "owner";
    private static final String UNTIL = "until";
    /** Holding right-click repeats every four ticks. */
    private static final int HELD_GAP = 7;
    private static final double SUN_SPEED = 1.15;
    private static final double SUN_RANGE = 96;
    private static final double SUN_WIDTH = 1.4;
    private static final int GREEN = 0x4CFF7A;
    private static final double LEASH = 32;

    private static final class Charge {
        private long started;
        private long held;
        private boolean full;
    }

    private static final class Sun {
        private final ServerLevel level;
        private final ServerPlayer caster;
        private Vec3 at;
        private final Vec3 motion;
        private double left = SUN_RANGE;

        private Sun(ServerLevel level, ServerPlayer caster, Vec3 at, Vec3 motion) {
            this.level = level;
            this.caster = caster;
            this.at = at;
            this.motion = motion;
        }
    }

    private static final Map<UUID, Charge> CHARGES = new HashMap<>();
    private static final List<Sun> SUNS = new ArrayList<>();

    // Ouroboros

    /** True when the item is reborn, or holds on to its last bit of durability until it can be. */
    public static boolean cheatsDeath(ItemStack stack, int damage, LivingEntity holder) {
        if (damage <= 0 || !stack.isDamageableItem() || stack.getDamageValue() + damage < stack.getMaxDamage() || !GodSpells.has(stack, "ouroboros")) {
            return false;
        }
        if (holder == null || !Cooldowns.ready(holder, "ouroboros")) {
            stack.setDamageValue(stack.getMaxDamage() - 1);
            return true;
        }
        stack.setDamageValue(0);
        stack.set(ModComponents.REBIRTHS.get(), stack.getOrDefault(ModComponents.REBIRTHS.get(), 0) + 1);
        GodSpells.start(holder, "ouroboros");
        if (holder.level() instanceof ServerLevel level) {
            Vision.on(level, Vision.Kind.OUROBOROS, holder, Vec3.ZERO, 50);
            SpellVisuals.sound(level, holder.position(), "ouroboros", 1.2F, 1);
            Later.run(36, () -> {
                SpellVisuals.motes(level, SpellVisuals.middle(holder), 0xFFD23A, 40, 0.5, 0.18);
                SpellVisuals.pulse(level, holder.position(), 2.6, 10, 0xFFD23A);
            });
        }
        return true;
    }

    /** Percent more damage and mining speed. */
    public static double rebirthBonus(ItemStack stack) {
        Integer rebirths = stack.get(ModComponents.REBIRTHS.get());
        return rebirths == null || !GodSpells.has(stack, "ouroboros") ? 0 : Math.min(rebirths, SpellNumbers.get("ouroboros.most_rebirths")) * SpellNumbers.get("ouroboros.rebirth");
    }

    @SubscribeEvent
    public void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }
        ItemStack weapon = WeaponSpells.weaponOf(event.getSource());
        double bonus = weapon.isEmpty() ? 0 : rebirthBonus(weapon);
        if (bonus > 0) {
            event.setAmount((float) (event.getAmount() * (1 + bonus / 100)));
        }
        if (isRisen(target) && event.getSource().is(DamageTypes.ON_FIRE)) {
            // The risen don't burn up in the sun.
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onMining(PlayerEvent.BreakSpeed event) {
        double bonus = rebirthBonus(event.getEntity().getMainHandItem());
        if (bonus > 0) {
            event.setNewSpeed((float) (event.getNewSpeed() * (1 + bonus / 100)));
        }
    }

    // Bahamut and Nidhoggr

    static boolean isCharging(LivingEntity caster) {
        return CHARGES.containsKey(caster.getUUID());
    }

    static boolean wantsClick(ServerPlayer player, ItemStack held) {
        return !player.isShiftKeyDown() && GodSpells.has(held, "bahamut") && Cooldowns.ready(player, "bahamut") && GodSpells.busyWith(player, "bahamut") == null;
    }

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (GodSpells.has(held, "bahamut") && !player.isShiftKeyDown()) {
            long now = player.level().getGameTime();
            Charge charge = CHARGES.get(player.getUUID());
            if (charge != null) {
                charge.held = now;
            } else if (GodSpells.ready(player, "bahamut")) {
                charge = new Charge();
                charge.started = now;
                charge.held = now;
                CHARGES.put(player.getUUID(), charge);
                Vision.on(player.serverLevel(), Vision.Kind.SUN_CHARGE, player, new Vec3(SpellNumbers.ticks("bahamut.charge", 1), 0, 0), 1200);
                SpellVisuals.sound(player.serverLevel(), player.position(), "bahamut_charge", 1.2F, 1);
            }
        } else if (GodSpells.has(held, "nidhoggr") && !player.hasEffect(ModEffects.NIDHOGGR) && GodSpells.ready(player, "nidhoggr")) {
            GodSpells.start(player, "nidhoggr");
            player.addEffect(new MobEffectInstance(ModEffects.NIDHOGGR, SpellNumbers.ticks("nidhoggr.seconds", 1), 0, false, false, true));
            Vision.at(player.serverLevel(), Vision.Kind.ROOTS, player.position(), new Vec3(2.2, 2.6, 0), 40);
            SpellVisuals.sound(player.serverLevel(), player.position(), "nidhoggr", 1.4F, 1);
            player.swing(InteractionHand.MAIN_HAND, true);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Charge charge = CHARGES.get(event.getEntity().getUUID());
        if (charge == null || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        if (!charge.full && now - charge.started >= SpellNumbers.ticks("bahamut.charge", 1)) {
            charge.full = true;
            SpellVisuals.sound(level, player.position(), "essence_draw", 1.2F, 0.6F);
        }
        boolean still = player.isAlive() && GodSpells.has(player.getMainHandItem(), "bahamut");
        if (still && now - charge.held <= HELD_GAP) {
            return;
        }
        CHARGES.remove(player.getUUID());
        // Ends the sun in the hand on every screen.
        Vision.on(level, Vision.Kind.SUN_CHARGE, player, Vec3.ZERO, 0);
        if (still && charge.full) {
            GodSpells.start(player, "bahamut");
            launch(level, player);
        }
    }

    private static void launch(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 from = player.getEyePosition().add(look.scale(1.4));
        SUNS.add(new Sun(level, player, from, look.scale(SUN_SPEED)));
        Vision.at(level, Vision.Kind.SUN, from, look.scale(SUN_SPEED), (int) (SUN_RANGE / SUN_SPEED));
        SpellVisuals.sound(level, from, "bahamut_launch", 1.8F, 1);
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    /** False once it has hit something or gone too far. */
    private static boolean fly(Sun sun) {
        ServerLevel level = sun.level;
        Vec3 next = sun.at.add(sun.motion);
        if (!level.isLoaded(BlockPos.containing(next)) || sun.left <= 0) {
            blast(level, sun.caster, sun.at);
            return false;
        }
        BlockHitResult block = level.clip(new ClipContext(sun.at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, sun.caster));
        Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();
        EntityHitResult body = ProjectileUtil.getEntityHitResult(level, sun.caster, sun.at, end, new AABB(sun.at, end).inflate(SUN_WIDTH),
                e -> e instanceof LivingEntity living && living.isAlive() && e != sun.caster && !e.isSpectator() && e.isPickable() && !PotionPowers.sameSide(living, sun.caster), (float) SUN_WIDTH * 0.6F);
        if (body != null || block.getType() != HitResult.Type.MISS) {
            blast(level, sun.caster, body != null ? body.getLocation() : end.subtract(sun.motion.normalize().scale(0.3)));
            return false;
        }
        sun.at = next;
        sun.left -= SUN_SPEED;
        return true;
    }

    /** A cube of TNT going off at once, in the caster's name so claims know whose it is. */
    private static void blast(ServerLevel level, ServerPlayer caster, Vec3 at) {
        Vision.at(level, Vision.Kind.BLAST, at, Vec3.ZERO, 44);
        SpellVisuals.sound(level, at, "bahamut_blast", 6, 1);
        int side = (int) Math.max(1, Math.min(5, SpellNumbers.get("bahamut.tnt")));
        boolean breaks = SpellNumbers.get("bahamut.break_blocks") > 0;
        for (int i = 0; i < side * side * side; i++) {
            int row = i / side % side;
            int layer = i / (side * side);
            Vec3 tnt = at.add(i % side - (side - 1) / 2.0, row - (side - 1) / 2.0, layer - (side - 1) / 2.0);
            level.explode(caster, level.damageSources().explosion(caster, caster), null, tnt.x, tnt.y, tnt.z, 4, false,
                    breaks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE,
                    SpellVisuals.tinted(ModParticles.MOTE.get(), 0xFF9A3A), SpellVisuals.tinted(ModParticles.MOTE.get(), 0xFFD27A),
                    BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.EMPTY));
        }
    }

    // Leviathan and Vritra

    @SubscribeEvent
    public void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof AbstractArrow shot && shot.tickCount == 0 && shot.getOwner() instanceof ServerPlayer player && Spells.firedFrom(shot) instanceof ItemStack bow) {
            String dragon = shot instanceof ThrownTrident ? "leviathan" : "vritra";
            if (GodSpells.has(bow, dragon) && (SpellNumbers.get("divine.sneak_to_call") == 0 || player.isShiftKeyDown()) && GodSpells.ready(player, dragon)) {
                shot.getPersistentData().putString(CALLED, dragon);
            }
        } else if (event.getEntity() instanceof Mob mob && isRisen(mob)) {
            CompoundTag risen = mob.getPersistentData().getCompound(RISEN);
            if (risen.getLong(UNTIL) <= event.getLevel().getGameTime()) {
                event.setCanceled(true);
            } else {
                PotionPowers.follow(mob.getUUID(), risen.getUUID(OWNER));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onImpact(ProjectileImpactEvent event) {
        HitResult hit = event.getRayTraceResult();
        if (event.isCanceled() || hit.getType() == HitResult.Type.MISS || !(event.getProjectile() instanceof AbstractArrow shot) || !(shot.level() instanceof ServerLevel level)
                || !(shot.getOwner() instanceof ServerPlayer player)) {
            return;
        }
        String dragon = shot.getPersistentData().getString(CALLED);
        if (dragon.isEmpty()) {
            return;
        }
        shot.getPersistentData().remove(CALLED);
        // Another one may have been called while this was in the air.
        if (!GodSpells.ready(player, dragon)) {
            return;
        }
        GodSpells.start(player, dragon);
        if (dragon.equals("leviathan")) {
            tide(level, player, hit instanceof EntityHitResult body ? body.getEntity().position() : hit.getLocation());
        } else if (hit instanceof EntityHitResult body && body.getEntity() instanceof LivingEntity target) {
            erase(level, player, target);
        } else {
            quake(level, player, hit.getLocation());
        }
    }

    private static void tide(ServerLevel level, ServerPlayer caster, Vec3 at) {
        double range = SpellNumbers.get("leviathan.blocks");
        Vision.at(level, Vision.Kind.LEVIATHAN, at, new Vec3(range, caster.getYRot(), 0), 70);
        SpellVisuals.sound(level, at, "leviathan", 2.5F, 1);
        // The serpent crashes down, then the wave rolls out.
        Later.run(24, () -> {
            for (LivingEntity foe : GodSpells.foes(level, caster, at, range)) {
                double distance = foe.position().distanceTo(at);
                Vec3 out = foe.position().subtract(at).multiply(1, 0, 1);
                Vec3 way = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
                double force = 2.2 * (1 - 0.5 * distance / range);
                foe.setDeltaMovement(way.x * force, 0.55, way.z * force);
                foe.hasImpulse = true;
                foe.hurtMarked = true;
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SpellNumbers.ticks("leviathan.slow_seconds", 1), 2), caster);
                int ring = (int) Math.min(4, Math.max(1, Math.ceil(distance / range * 4)));
                int seconds = (int) SpellNumbers.get("leviathan.drowning", ring);
                for (int i = 1; i <= seconds; i++) {
                    Later.blow(caster, foe, DamageTypes.DROWN, 1, i * 20);
                    Later.run(i * 20 - 10, () -> bubbles(level, foe));
                }
            }
        });
    }

    private static void bubbles(ServerLevel level, LivingEntity foe) {
        if (foe.isAlive() && foe.level() == level) {
            SpellVisuals.swirl(level, foe, 0x5CC8FF, 5);
            level.sendParticles(ParticleTypes.BUBBLE_POP, foe.getX(), foe.getEyeY(), foe.getZ(), 6, 0.25, 0.2, 0.25, 0.02);
        }
    }

    private static void erase(ServerLevel level, ServerPlayer caster, LivingEntity target) {
        boolean strong = GodSpells.isStrong(target) || target instanceof Player;
        SpellVisuals.sound(level, target.position(), "vritra", 1.8F, 1);
        Vision.on(level, Vision.Kind.CRUMBLE, target, new Vec3(target.getBbWidth(), target.getBbHeight(), 0), 50);
        // After the arrow's own damage.
        Later.run(0, () -> GodSpells.hurt(level, caster, target, DamageTypes.INDIRECT_MAGIC, strong ? SpellNumbers.get("vritra.boss_hearts") : target.getMaxHealth() * 50 + target.getAbsorptionAmount()));
    }

    private static void quake(ServerLevel level, ServerPlayer caster, Vec3 at) {
        double range = SpellNumbers.get("vritra.blocks");
        Vision.at(level, Vision.Kind.SHOCKWAVE, at, new Vec3(range, 0, 0), 60);
        SpellVisuals.sound(level, at, "vritra_ground", 2.5F, 1);
        for (LivingEntity foe : GodSpells.foes(level, caster, at, range)) {
            // The wall of dust takes a moment to get there.
            Later.run((int) (foe.position().distanceTo(at) * 1.2), () -> {
                if (foe.isAlive()) {
                    GodSpells.hurt(level, caster, foe, GodSpells.DRAGON, SpellNumbers.get("vritra.ground_hearts"));
                    foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SpellNumbers.ticks("vritra.slow_seconds", 1), 3), caster);
                }
            });
        }
    }

    // Nidhoggr's risen

    static boolean isRisen(LivingEntity entity) {
        return entity instanceof Mob && entity.getPersistentData().contains(RISEN);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof Mob mob && mob.level() instanceof ServerLevel level && event.getSource().getEntity() instanceof ServerPlayer player
                && player.hasEffect(ModEffects.NIDHOGGR) && !isRisen(mob) && !GodSpells.isStrong(mob)) {
            Later.run(12, () -> raise(level, player, mob));
            Vision.at(level, Vision.Kind.ROOTS, mob.position(), new Vec3(mob.getBbWidth(), mob.getBbHeight(), 0), 34);
            SpellVisuals.sound(level, mob.position(), "nidhoggr_rise", 1, 1);
        }
    }

    private static void raise(ServerLevel level, ServerPlayer player, Mob victim) {
        List<Mob> risen = PotionPowers.followers(level, player);
        if (risen.size() >= SpellNumbers.get("nidhoggr.allies")) {
            return;
        }
        // Whatever can't fight comes back as a zombie; creepers would blow up on their own side.
        boolean fights = victim.getAttribute(Attributes.ATTACK_DAMAGE) != null && !(victim instanceof Creeper);
        EntityType<?> type = fights ? victim.getType() : EntityType.ZOMBIE;
        if (!(type.create(level, EntitySpawnReason.MOB_SUMMONED) instanceof Mob ally)) {
            return;
        }
        ally.moveTo(victim.getX(), victim.getY(), victim.getZ(), victim.getYRot(), 0);
        EventHooks.finalizeMobSpawn(ally, level, level.getCurrentDifficultyAt(ally.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
        ally.setBaby(false);
        ally.setPersistenceRequired();
        ally.setCanPickUpLoot(false);
        CompoundTag tag = new CompoundTag();
        tag.putUUID(OWNER, player.getUUID());
        tag.putLong(UNTIL, level.getGameTime() + (long) (SpellNumbers.get("nidhoggr.ally_minutes") * 1200));
        ally.getPersistentData().put(RISEN, tag);
        ally.setCustomName(Component.translatable("entity.codex_spellbrew.risen", victim.getType().getDescription()));
        PotionPowers.follow(ally.getUUID(), player.getUUID());
        level.addFreshEntity(ally);
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob ally) || ally.tickCount % 10 != 0 || !(ally.level() instanceof ServerLevel level) || !isRisen(ally)) {
            return;
        }
        CompoundTag tag = ally.getPersistentData().getCompound(RISEN);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(tag.getUUID(OWNER));
        if (level.getGameTime() >= tag.getLong(UNTIL)) {
            for (int i = 0; i < 8; i++) {
                SpellVisuals.one(level, ModParticles.GHOST.get(), ally.position().add(0, ally.getRandom().nextDouble() * ally.getBbHeight(), 0), new Vec3(0, 0.03, 0));
            }
            ally.discard();
            return;
        }
        ally.clearFire();
        if (ally.tickCount % 20 == 0) {
            Vision.on(level, Vision.Kind.EYES, ally, new Vec3(GREEN, 1, 0), 22);
        }
        if (owner == null || owner.level() != level || !owner.isAlive()) {
            return;
        }
        PotionPowers.order(level, owner, ally);
        double far = ally.distanceTo(owner);
        if (Spells.targetOf(ally) == null && far > LEASH) {
            ally.teleportTo(owner.getX(), owner.getY(), owner.getZ());
        } else if (Spells.targetOf(ally) == null && far > 6) {
            ally.getNavigation().moveTo(owner, 1.2);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDrops(LivingDropsEvent event) {
        if (isRisen(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onExperience(LivingExperienceDropEvent event) {
        if (isRisen(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    // Ticks

    @SubscribeEvent
    public void afterTick(ServerTickEvent.Post event) {
        SUNS.removeIf(sun -> !fly(sun));
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            GodSpells.sendTimers(player);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        CHARGES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        CHARGES.clear();
        SUNS.clear();
        GodSpells.clear();
    }
}
