package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.compat.Nbt;
import net.minecraft.world.entity.EntitySpawnReason;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.mixin.ArrowInvoker;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What the bow and crossbow enchants do. */
@SuppressWarnings("resource") // levels are the game's to close
public final class BowSpells {
    private static final String ECHO = "codex_spellbrew.echo";
    private static final int FULL_DRAW = 20;
    private static final int LIGHT = 0xFFF0B8;
    private static final double ECHO_SPEED = 2.4;
    private static final double WARD_HEIGHT = 3;

    private record Ward(ServerLevel level, Vec3 at, double radius, int color, long until) {
    }

    private static final List<Ward> WARDS = new ArrayList<>();
    /** Players whose next arrow is a charged one, and the tick they let go. */
    private static final Map<UUID, Long> CHARGED = new HashMap<>();
    private static final List<AbstractArrow> BOLTS = new ArrayList<>();

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onImpact(ProjectileImpactEvent event) {
        HitResult hit = event.getRayTraceResult();
        if (event.isCanceled() || hit.getType() == HitResult.Type.MISS || !(event.getProjectile() instanceof AbstractArrow arrow) || !(arrow.level() instanceof ServerLevel level)) {
            return;
        }
        if (hit instanceof EntityHitResult entity && arrow.getPersistentData().getBoolean(ECHO)) {
            // Arrows of one volley land close together; each of them counts.
            entity.getEntity().invulnerableTime = 0;
        }
        if (arrow.getOwner() instanceof LivingEntity archer && Spells.firedFrom(arrow) instanceof ItemStack bow) {
            int lvl = Spells.level(archer, bow, "glyphshot");
            if (lvl > 0 && Cooldowns.ready(archer, "glyphshot")) {
                Cooldowns.start(archer, "glyphshot", SpellNumbers.get("glyphshot.cooldown"));
                plantWard(level, hit instanceof EntityHitResult entity ? entity.getEntity().position() : hit.getLocation(), lvl, Spells.color(bow, "glyphshot"));
            }
        }
    }

    private static void plantWard(ServerLevel level, Vec3 at, int lvl, int color) {
        double radius = SpellNumbers.get("glyphshot.blocks");
        int ticks = SpellNumbers.ticks("glyphshot.seconds", lvl);
        WARDS.add(new Ward(level, at, radius, color, level.getGameTime() + ticks));
        SpellVisuals.circle(level, at, radius, ticks, color);
        SpellVisuals.pulse(level, at, radius, 8, color);
        SpellVisuals.sound(level, at, "ward", 1, 1);
    }

    @SubscribeEvent
    public void onHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (event.getNewDamage() <= 0 || !(target.level() instanceof ServerLevel level) || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow)
                || !(event.getSource().getEntity() instanceof LivingEntity archer) || archer == target) {
            return;
        }
        ItemStack bow = WeaponSpells.weaponOf(event.getSource());
        int lvl = Spells.level(archer, bow, "echo_volley");
        if (lvl > 0 && target.isAlive() && !arrow.getPersistentData().getBoolean(ECHO) && Cooldowns.ready(archer, "echo_volley")) {
            echo(level, archer, target, lvl);
        }
        lvl = Spells.level(archer, bow, "runefuse");
        if (lvl > 0) {
            fuse(level, archer, target, lvl, Spells.color(bow, "runefuse"));
        }
        lvl = Spells.level(archer, bow, "wayshot");
        if (lvl > 0 && target.isAlive() && Cooldowns.ready(archer, "wayshot")) {
            int ticks = SpellNumbers.ticks("wayshot.seconds", lvl);
            if (target.addEffect(new MobEffectInstance(ModEffects.ROOTED, ticks, 0, false, false, true), archer)) {
                Cooldowns.start(archer, "wayshot", SpellNumbers.get("wayshot.cooldown"));
                int color = Spells.color(bow, "wayshot");
                SpellVisuals.circle(level, target.position(), target.getBbWidth() * 0.6 + 0.8, ticks, color);
                SpellVisuals.runes(level, target.position().add(0, 0.2, 0), color, 8, 0.05);
                SpellVisuals.sound(level, target.position(), "wayshot", 1, 1);
            }
        }
    }

    // Echo Volley

    private static void echo(ServerLevel level, LivingEntity archer, LivingEntity target, int lvl) {
        List<AbstractArrow> stuck = new ArrayList<>();
        Vec3 aim = SpellVisuals.middle(target);
        double range = SpellNumbers.get("echo_volley.blocks");
        for (AbstractArrow arrow : level.getEntitiesOfClass(AbstractArrow.class, target.getBoundingBox().inflate(range), a -> a.getOwner() == archer && a.distanceTo(target) <= range)) {
            CompoundTag tag = Nbt.save(arrow);
            if (tag.getBoolean("inGround") && level.clip(new ClipContext(arrow.position(), aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, arrow)).getType() == HitResult.Type.MISS) {
                stuck.add(arrow);
            }
        }
        if (stuck.isEmpty()) {
            return;
        }
        Cooldowns.start(archer, "echo_volley", SpellNumbers.get("echo_volley.cooldown"));
        stuck.sort(Comparator.comparingDouble(target::distanceToSqr));
        int count = Math.min(stuck.size(), (int) SpellNumbers.get("echo_volley.arrows", lvl));
        for (int i = 0; i < count; i++) {
            AbstractArrow arrow = stuck.get(i);
            Later.run(4 + i * 2, () -> loose(level, archer, arrow, target));
        }
        SpellVisuals.sound(level, target.position(), "echo_volley", 1, 1);
    }

    /** A stuck arrow can't be freed without its clients missing it, so a copy takes its place. */
    private static void loose(ServerLevel level, LivingEntity archer, AbstractArrow stuck, LivingEntity target) {
        if (stuck.isRemoved() || !target.isAlive() || !(stuck.getType().create(level, EntitySpawnReason.TRIGGERED) instanceof AbstractArrow flying)) {
            return;
        }
        CompoundTag tag = Nbt.save(stuck);
        tag.remove("UUID");
        tag.putBoolean("inGround", false);
        Nbt.load(flying, tag);
        flying.setOwner(archer);
        flying.getPersistentData().putBoolean(ECHO, true);
        Vec3 way = SpellVisuals.middle(target).subtract(flying.position());
        flying.setPos(flying.position().add(way.normalize().scale(0.3)));
        flying.shoot(way.x, way.y + way.horizontalDistance() * 0.02, way.z, (float) ECHO_SPEED, 0);
        stuck.discard();
        level.addFreshEntity(flying);
        SpellVisuals.one(level, ModParticles.GHOST.get(), flying.position(), Vec3.ZERO);
        SpellVisuals.sound(level, flying.position(), "echo_shot", 0.6F, 1);
    }

    // Runefuse

    private static void fuse(ServerLevel level, LivingEntity archer, LivingEntity target, int lvl, int color) {
        int fuse = SpellNumbers.ticks("runefuse.fuse", 1);
        double hearts = SpellNumbers.get("runefuse.hearts", lvl) * (target.getArmorValue() > 0 ? 1 + SpellNumbers.get("runefuse.armored") / 100 : 1);
        for (int at = 0; at < fuse; at += 8) {
            int step = at;
            Later.run(at, () -> {
                if (target.isAlive()) {
                    SpellVisuals.ringOfRunes(level, SpellVisuals.middle(target), target.getBbWidth() * 0.5 + 0.55 - 0.4 * step / fuse, color, 4, 4, step * 0.25);
                }
            });
        }
        SpellVisuals.sound(level, target.position(), "runefuse", 0.8F, 1);
        Later.run(fuse, () -> {
            if (target.isAlive()) {
                Vec3 at = SpellVisuals.middle(target);
                SpellVisuals.runes(level, at, color, 14, 0.18);
                SpellVisuals.motes(level, at, 0xFFD9A0, 16, 0.2, 0.16);
                SpellVisuals.sound(level, at, "runefuse_burst", 1.1F, 1);
            }
        });
        Later.blow(archer, target, hearts, fuse);
    }

    // Essence Draw

    private static int charge() {
        return FULL_DRAW + SpellNumbers.ticks("essence_draw.hold", 1);
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isUsingItem() || !(player.getUseItem().getItem() instanceof BowItem)
                || Spells.level(player, player.getUseItem(), "essence_draw") <= 0 || !Cooldowns.ready(player, "essence_draw")) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int drawn = player.getTicksUsingItem();
        Vec3 look = player.getLookAngle();
        Vec3 tip = player.getEyePosition().add(look.scale(1.1)).add(0, -0.15, 0);
        if (drawn > FULL_DRAW && drawn < charge() && drawn % 2 == 0) {
            SpellVisuals.stream(level, tip, tip.add(look.scale(0.1)), LIGHT, 1 + 3 * (drawn - FULL_DRAW) / Math.max(1, charge() - FULL_DRAW), 1.8);
        } else if (drawn == charge()) {
            SpellVisuals.runes(level, tip, LIGHT, 8, 0.07);
            SpellVisuals.sound(level, tip, "essence_draw", 1, 1);
        } else if (drawn > charge() && drawn % 3 == 0) {
            SpellVisuals.motes(level, tip, LIGHT, 2, 0.05, 0.01);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLoose(ArrowLooseEvent event) {
        Player player = event.getEntity();
        if (!event.isCanceled() && !player.level().isClientSide() && event.hasAmmo() && player.getTicksUsingItem() >= charge()
                && Spells.level(player, event.getBow(), "essence_draw") > 0 && Cooldowns.ready(player, "essence_draw")) {
            CHARGED.put(player.getUUID(), player.level().getGameTime());
        }
    }

    @SubscribeEvent
    public void onJoin(EntityJoinLevelEvent event) {
        if (CHARGED.isEmpty() || !(event.getEntity() instanceof AbstractArrow arrow) || !(event.getLevel() instanceof ServerLevel level) || !(arrow.getOwner() instanceof Player player)) {
            return;
        }
        Long at = CHARGED.remove(player.getUUID());
        if (at == null || at != level.getGameTime()) {
            return;
        }
        Cooldowns.start(player, "essence_draw", SpellNumbers.get("essence_draw.cooldown"));
        ((ArrowInvoker) arrow).spellbrew$pierce(Byte.MAX_VALUE);
        arrow.setBaseDamage(((ArrowInvoker) arrow).spellbrew$damage() * (1 + SpellNumbers.get("essence_draw.damage") / 100));
        BOLTS.add(arrow);
        SpellVisuals.sound(level, player.getEyePosition(), "essence_shot", 1.1F, 1);
    }

    // Ticks

    @SubscribeEvent
    public void afterTick(ServerTickEvent.Post event) {
        BOLTS.removeIf(bolt -> {
            if (bolt.isRemoved() || bolt.getDeltaMovement().lengthSqr() < 0.05 || !(bolt.level() instanceof ServerLevel level)) {
                return true;
            }
            for (int i = 0; i < 4; i++) {
                SpellVisuals.motes(level, bolt.position().subtract(bolt.getDeltaMovement().scale(i / 4.0)), i % 2 == 0 ? LIGHT : 0xFFFFFF, 2, 0.04, 0.01);
            }
            return false;
        });
        WARDS.removeIf(ward -> {
            if (ward.level.getGameTime() >= ward.until) {
                return true;
            }
            keepOut(ward);
            return false;
        });
    }

    private static void keepOut(Ward ward) {
        AABB box = AABB.ofSize(ward.at, ward.radius * 2 + 2, WARD_HEIGHT * 2, ward.radius * 2 + 2);
        for (Mob mob : ward.level.getEntitiesOfClass(Mob.class, box, mob -> mob instanceof Enemy && mob.isAlive() && !mob.getType().is(Tags.EntityTypes.BOSSES))) {
            Vec3 out = mob.position().subtract(ward.at).multiply(1, 0, 1);
            double distance = out.length();
            double reach = ward.radius + mob.getBbWidth() / 2;
            if (distance >= reach) {
                continue;
            }
            Vec3 way = distance < 0.01 ? new Vec3(1, 0, 0) : out.scale(1 / distance);
            Vec3 old = mob.getDeltaMovement();
            mob.setDeltaMovement(way.x * 0.42, old.y, way.z * 0.42);
            mob.hasImpulse = true;
            if (ward.level.getGameTime() % 6 == 0) {
                SpellVisuals.runes(ward.level, ward.at.add(way.scale(ward.radius)).add(0, 0.8, 0), ward.color, 1, 0.02);
            }
        }
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        WARDS.clear();
        CHARGED.clear();
        BOLTS.clear();
    }
}
