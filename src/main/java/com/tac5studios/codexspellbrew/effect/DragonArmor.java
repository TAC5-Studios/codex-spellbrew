package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.network.Vision;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** Tiamat, Fafnir, Quetzalcoatl, Jormungandr and Apophis: the God enchants the key calls. */
@SuppressWarnings("resource") // levels are the game's to close
public final class DragonArmor {
    /** The order the heads sit in: left low, left, middle, right, right low. */
    private static final int[] HEADS = {0xFF7A1E, 0x7FD8FF, 0x1F9A44, 0xF4F8FF, 0xC8D23A};
    private static final String[] BREATHS = {"fire", "frost", "venom", "storm", "acid"};
    /** The middle head breathes first, then outward. TiamatArt draws by the same clock. */
    public static final int[] BREATH_ORDER = {2, 1, 3, 0, 4};
    public static final int FIRST_BREATH = 34;
    public static final int NEXT_BREATH = 9;
    private static final int BREATH_REACHES = 5;
    static final int TIAMAT_TICKS = 116;
    private static final double FAFNIR_BACK = -0.45;
    private static final int EYE_TICKS = 22;

    /** Something that stays in the world for a while. False when it is over. */
    private interface Presence {
        boolean tick(long age);
    }

    private static final Map<Presence, Long> PRESENCES = new HashMap<>();
    /** Mobs under Apophis, until when. */
    private static final Map<UUID, Long> MAD = new HashMap<>();
    private static final Set<UUID> BITTEN = new HashSet<>();

    // Tiamat

    static void tiamat(ServerPlayer caster) {
        ServerLevel level = caster.serverLevel();
        List<LivingEntity> foes = GodSpells.foes(level, caster, caster.position(), SpellNumbers.get("tiamat.blocks"));
        List<Integer> targets = new ArrayList<>(Collections.nCopies(HEADS.length, -1));
        for (int i = 0; i < Math.min(HEADS.length, foes.size()); i++) {
            LivingEntity foe = foes.get(i);
            int head = BREATH_ORDER[i];
            targets.set(head, foe.getId());
            Later.run(FIRST_BREATH + i * NEXT_BREATH, () -> SpellVisuals.sound(level, caster.position().add(0, 3, 0), "tiamat_" + BREATHS[head], 1.6F, 1));
            Later.run(FIRST_BREATH + i * NEXT_BREATH + BREATH_REACHES, () -> bite(level, caster, foe, head));
        }
        Vision.on(level, Vision.Kind.TIAMAT, caster, Vec3.ZERO, TIAMAT_TICKS, targets);
        SpellVisuals.sound(level, caster.position(), "tiamat", 2.2F, 1);
    }

    private static void bite(ServerLevel level, ServerPlayer caster, LivingEntity foe, int head) {
        if (!foe.isAlive() || foe.level() != level) {
            return;
        }
        SpellVisuals.motes(level, SpellVisuals.middle(foe), HEADS[head], 18, 0.4, 0.12);
        BITTEN.add(foe.getUUID());
        GodSpells.hurt(level, caster, foe, GodSpells.DRAGON, SpellNumbers.get("tiamat.hearts"));
        BITTEN.remove(foe.getUUID());
        if (!foe.isAlive()) {
            return;
        }
        switch (head) {
            case 0 -> foe.igniteForSeconds((float) SpellNumbers.get("tiamat.burn"));
            case 1 -> {
                int ticks = SpellNumbers.ticks("tiamat.frost", 1);
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 2), caster);
                foe.setTicksFrozen(Math.max(foe.getTicksFrozen(), foe.getTicksRequiredToFreeze() - 1));
            }
            case 2 -> {
                // Spread over six seconds, and it works on the undead too.
                for (int i = 1; i <= 6; i++) {
                    Later.blow(caster, foe, SpellNumbers.get("tiamat.poison_hearts") / 6, i * 20);
                    Later.run(i * 20, () -> SpellVisuals.motes(level, SpellVisuals.middle(foe), HEADS[2], 6, 0.3, 0.03));
                }
            }
            case 3 -> foe.addEffect(new MobEffectInstance(ModEffects.STUNNED, SpellNumbers.ticks("tiamat.stun", 1), 0, false, false, true), caster);
            default -> foe.addEffect(new MobEffectInstance(ModEffects.CORRODED, SpellNumbers.ticks("tiamat.acid_seconds", 1), 0, false, false, true), caster);
        }
    }

    // Fafnir

    static void fafnir(ServerPlayer caster) {
        int ticks = SpellNumbers.ticks("fafnir.seconds", 1);
        caster.addEffect(new MobEffectInstance(ModEffects.FAFNIR, ticks, 0, false, false, true));
        Vision.on(caster.serverLevel(), Vision.Kind.FAFNIR, caster, Vec3.ZERO, ticks);
        SpellVisuals.sound(caster.serverLevel(), caster.position(), "fafnir", 1.3F, 1);
    }

    private static boolean fromBehind(LivingEntity wearer, DamageSource source) {
        Vec3 from = source.getSourcePosition();
        if (from == null) {
            return false;
        }
        Vec3 way = from.subtract(wearer.position()).multiply(1, 0, 1);
        return way.lengthSqr() > 0.01 && way.normalize().dot(Vec3.directionFromRotation(0, wearer.getYRot())) < FAFNIR_BACK;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }
        if (BITTEN.contains(target.getUUID()) && event.getSource().is(GodSpells.DRAGON)) {
            event.setAmount((float) Math.min(event.getAmount(), SpellNumbers.get("tiamat.most_hearts") * 2));
        }
        if (target.hasEffect(ModEffects.FAFNIR) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && target.level() instanceof ServerLevel level) {
            if (fromBehind(target, event.getSource())) {
                SpellVisuals.sound(level, target.position(), "wardbreaker", 0.8F, 0.7F);
            } else {
                event.setAmount((float) (event.getAmount() * Math.max(0, 1 - SpellNumbers.get("fafnir.protection") / 100)));
                SpellVisuals.motes(level, SpellVisuals.middle(target), 0xFFC83A, 8, 0.35, 0.08);
                SpellVisuals.sound(level, target.position(), "fafnir_block", 0.7F, 1);
            }
        }
    }

    // Quetzalcoatl

    static void quetzalcoatl(ServerPlayer caster) {
        ServerLevel level = caster.serverLevel();
        int ticks = SpellNumbers.ticks("quetzalcoatl.seconds", 1);
        double radius = SpellNumbers.get("quetzalcoatl.blocks");
        double height = SpellNumbers.get("quetzalcoatl.height");
        Vec3 eye = caster.position();
        caster.addEffect(new MobEffectInstance(ModEffects.CYCLONE_EYE, ticks, 0, false, false, true));
        Vision.at(level, Vision.Kind.CYCLONE, eye, new Vec3(radius, height, 0), ticks + 14);
        SpellVisuals.sound(level, eye, "quetzalcoatl", 2, 1);
        Map<LivingEntity, Double> risen = new HashMap<>();
        int calm = Math.min(30, ticks / 4);
        present(level, age -> {
            if (age >= ticks || !caster.isAlive()) {
                // Thrown out and dropped.
                risen.forEach((foe, up) -> {
                    if (foe.isAlive()) {
                        Vec3 out = foe.position().subtract(eye).multiply(1, 0, 1).normalize();
                        push(foe, new Vec3(out.x * 0.9, -0.2, out.z * 0.9));
                        foe.fallDistance = 0;
                    }
                });
                return false;
            }
            if (age < calm) {
                return true;
            }
            for (LivingEntity foe : GodSpells.foes(level, caster, eye.add(0, 1, 0), radius)) {
                if (!GodSpells.isBoss(foe)) {
                    risen.putIfAbsent(foe, foe.getY() - eye.y);
                }
            }
            risen.keySet().removeIf(foe -> !foe.isAlive() || foe.level() != level);
            int i = 0;
            for (Map.Entry<LivingEntity, Double> entry : risen.entrySet()) {
                LivingEntity foe = entry.getKey();
                double up = Math.min(height, entry.getValue() + 0.35);
                entry.setValue(up);
                double angle = age * 0.16 + i++ * 2.4;
                double wide = 2.5 + radius * 0.35 * up / Math.max(1, height);
                Vec3 to = eye.add(Math.cos(angle) * wide, up, Math.sin(angle) * wide);
                Vec3 way = to.subtract(foe.position());
                push(foe, way.length() > 1.1 ? way.normalize().scale(1.1) : way);
                foe.fallDistance = 0;
            }
            return true;
        });
    }

    private static void push(LivingEntity foe, Vec3 motion) {
        foe.setDeltaMovement(motion);
        foe.hasImpulse = true;
        if (foe instanceof Player) {
            foe.hurtMarked = true;
        }
    }

    // Jormungandr

    static void jormungandr(ServerPlayer caster) {
        ServerLevel level = caster.serverLevel();
        int ticks = SpellNumbers.ticks("jormungandr.seconds", 1);
        double radius = SpellNumbers.get("jormungandr.size") / 2;
        Vec3 middle = caster.position();
        Vision.at(level, Vision.Kind.SERPENT_RING, middle, new Vec3(radius, caster.getYRot(), 0), ticks);
        SpellVisuals.sound(level, middle, "jormungandr", 1.6F, 1);
        present(level, age -> {
            guard(level, caster, middle, radius);
            return age < ticks;
        });
    }

    private static void guard(ServerLevel level, ServerPlayer caster, Vec3 middle, double radius) {
        AABB box = AABB.ofSize(middle.add(0, 2, 0), radius * 2 + 4, 9, radius * 2 + 4);
        for (LivingEntity foe : level.getEntitiesOfClass(LivingEntity.class, box, e -> GodSpells.isFoe(caster, e))) {
            Vec3 out = foe.position().subtract(middle).multiply(1, 0, 1);
            double distance = out.length();
            double edge = radius + foe.getBbWidth() / 2 + 0.2;
            if (distance >= edge + 0.25 || GodSpells.isBoss(foe)) {
                continue;
            }
            Vec3 way = distance < 0.01 ? new Vec3(1, 0, 0) : out.scale(1 / distance);
            if (distance < edge) {
                push(foe, new Vec3(way.x * 0.5, Math.min(0.1, foe.getDeltaMovement().y), way.z * 0.5));
            }
            int venom = SpellNumbers.ticks("jormungandr.venom", 1);
            if (venom > 0 && (!foe.hasEffect(MobEffects.POISON) || foe.tickCount % 40 == 0)) {
                foe.addEffect(new MobEffectInstance(MobEffects.POISON, venom, 1), caster);
                SpellVisuals.motes(level, SpellVisuals.middle(foe), 0x3FD6A0, 6, 0.3, 0.03);
            }
        }
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, box.inflate(2), p -> p.getOwner() != caster && !p.onGround())) {
            Vec3 out = shot.position().subtract(middle).multiply(1, 0, 1);
            Vec3 motion = shot.getDeltaMovement();
            // Anything that would be inside next tick and is on its way in.
            Vec3 next = out.add(motion.x, 0, motion.z);
            if (motion.lengthSqr() < 0.01 || next.length() > radius + 0.3 || out.dot(motion) >= 0) {
                continue;
            }
            Vec3 normal = out.length() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
            double into = motion.dot(normal);
            shot.setDeltaMovement(motion.subtract(normal.scale(1.8 * into)));
            shot.hasImpulse = true;
            Vec3 at = shot.position();
            SpellVisuals.ringOfRunes(level, at, 0.35, 0x3FD6A0, 5, 5, 0);
            SpellVisuals.sound(level, at, "spellguard", 0.9F, 1.2F);
        }
    }

    // Apophis

    static void apophis(ServerPlayer caster) {
        ServerLevel level = caster.serverLevel();
        int ticks = SpellNumbers.ticks("apophis.seconds", 1);
        double radius = SpellNumbers.get("apophis.blocks");
        Vision.on(level, Vision.Kind.ECLIPSE, caster, Vec3.ZERO, ticks);
        SpellVisuals.pulse(level, caster.position(), radius, 20, 0xE02030);
        SpellVisuals.sound(level, caster.position(), "apophis", 1.8F, 1);
        List<Mob> mad = new ArrayList<>(level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(radius),
                mob -> mob instanceof Enemy && mob.isAlive() && !GodSpells.isBoss(mob) && !PotionPowers.sameSide(mob, caster) && mob.distanceTo(caster) <= radius));
        long until = level.getGameTime() + ticks;
        for (Mob mob : mad) {
            MAD.put(mob.getUUID(), until);
            PotionPowers.forget(mob);
        }
        for (ServerPlayer other : level.players()) {
            if (other != caster && !other.isSpectator() && other.isAlive() && other.distanceTo(caster) <= radius && caster.canHarmPlayer(other)) {
                other.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks), caster);
                scramble(other);
            }
        }
        present(level, age -> {
            if (age % 10 == 0) {
                mad.removeIf(mob -> !mob.isAlive() || mob.level() != level);
                for (Mob mob : mad) {
                    LivingEntity target = Spells.targetOf(mob);
                    if (target == null || !target.isAlive() || !(target instanceof Enemy)) {
                        mad.stream().filter(other -> other != mob).min(Comparator.comparingDouble(mob::distanceToSqr)).ifPresent(other -> PotionPowers.attack(mob, other));
                    }
                    if (age % 20 == 0) {
                        Vision.on(level, Vision.Kind.EYES, mob, new Vec3(0xFF2020, 0, 0), EYE_TICKS);
                    }
                }
            }
            if (age >= ticks) {
                for (Mob mob : mad) {
                    MAD.remove(mob.getUUID());
                    PotionPowers.forget(mob);
                }
                return false;
            }
            return true;
        });
    }

    private static void scramble(ServerPlayer player) {
        List<ItemStack> bar = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            bar.add(player.getInventory().getItem(i));
        }
        Collections.shuffle(bar, new Random(player.getRandom().nextLong()));
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, bar.get(i));
        }
        player.inventoryMenu.broadcastChanges();
    }

    @SubscribeEvent
    public void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        Long until = MAD.get(event.getEntity().getUUID());
        if (target != null && until != null && until > event.getEntity().level().getGameTime() && !(target instanceof Enemy)) {
            event.setCanceled(true);
        }
    }

    // Presences

    private static void present(ServerLevel level, Presence presence) {
        PRESENCES.put(presence, level.getGameTime());
    }

    @SubscribeEvent
    public void afterTick(ServerTickEvent.Post event) {
        if (!PRESENCES.isEmpty()) {
            long now = event.getServer().overworld().getGameTime();
            PRESENCES.entrySet().removeIf(entry -> !entry.getKey().tick(now - entry.getValue()));
        }
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        PRESENCES.clear();
        MAD.clear();
        BITTEN.clear();
    }
}
