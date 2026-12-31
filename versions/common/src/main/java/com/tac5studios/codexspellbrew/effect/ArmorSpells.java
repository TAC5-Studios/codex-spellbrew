package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.compat.Era;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.item.ArcanePotionItem;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What the armor and shield enchants do. */
@SuppressWarnings("resource") // levels are the game's to close
public final class ArmorSpells {
    private static final ResourceLocation DEPTH = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "depthforged");
    private static final String STOPPED = "codex_spellbrew.stopped";
    private static final Map<Holder<MobEffect>, Holder<MobEffect>> OPPOSITES = Map.of(
            MobEffects.POISON, MobEffects.REGENERATION,
            MobEffects.MOVEMENT_SLOWDOWN, MobEffects.MOVEMENT_SPEED,
            MobEffects.WEAKNESS, MobEffects.DAMAGE_BOOST,
            MobEffects.DIG_SLOWDOWN, MobEffects.DIG_SPEED,
            MobEffects.BLINDNESS, MobEffects.NIGHT_VISION);
    private static final int GRAY = 0x5A5F6B;
    private static final int DOUBLE_TAP = 8;
    private static final int FIGHT_TICKS = 600;
    private static final double GHOST_SIGHT = 48;
    private static final int LAMP_CLEANUP = 1200;

    private record Pair(UUID one, UUID two) {
        static Pair of(UUID a, UUID b) {
            return a.compareTo(b) < 0 ? new Pair(a, b) : new Pair(b, a);
        }
    }

    private static final class Feet {
        private boolean down;
        private long pressed = Long.MIN_VALUE / 2;
        private BlockPos stood = BlockPos.ZERO;
    }

    private static final Map<Pair, Long> FIGHTS = new HashMap<>();
    private static final Map<UUID, Map<Holder<MobEffect>, MobEffectInstance>> DRUNK = new HashMap<>();
    private static final Map<UUID, Feet> FEET = new HashMap<>();
    private static final Map<ResourceKey<Level>, Long2LongOpenHashMap> LIT = new HashMap<>();
    private static boolean sharing;

    /** True when these two players hurt each other in the last half minute. */
    static boolean fighting(LivingEntity one, LivingEntity two) {
        Long until = FIGHTS.get(Pair.of(one.getUUID(), two.getUUID()));
        return until != null && until > one.level().getGameTime();
    }

    private static int worn(LivingEntity wearer, EquipmentSlot slot, String enchant) {
        ItemStack stack = wearer.getItemBySlot(slot);
        return wearer.getEquipmentSlotForItem(stack) == slot ? Spells.level(wearer, stack, enchant) : 0;
    }

    // Hits

    /** Rune Mirror. Before Second Skin, which would otherwise use up its block on a hit that bounces. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        DamageSource source = event.getSource();
        if (event.getAmount() <= 0 || !(wearer.level() instanceof ServerLevel level) || !(source.getEntity() instanceof LivingEntity attacker) || attacker == wearer
                || source.is(DamageTypes.THORNS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || wearer.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN) || Era.blocks(wearer, source, event.getAmount())) {
            return;
        }
        int lvl = worn(wearer, EquipmentSlot.CHEST, "rune_mirror");
        ItemStack chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        if (lvl > 0 && Spells.rolls(wearer, chest, SpellNumbers.get("rune_mirror.chance", lvl))) {
            event.setCanceled(true);
            Later.blow(wearer, attacker, DamageTypes.THORNS, event.getAmount() / 2, 0);
            Vec3 way = SpellVisuals.middle(attacker).subtract(SpellVisuals.middle(wearer));
            Vec3 pane = SpellVisuals.middle(wearer).add(way.normalize().scale(0.9));
            int color = Spells.color(chest, "rune_mirror");
            SpellVisuals.ringOfRunes(level, pane, 0.45, color, 6, 6, 0);
            SpellVisuals.stream(level, pane, SpellVisuals.middle(attacker), color, 12, 0.6);
            SpellVisuals.sound(level, pane, "rune_mirror", 1, 1);
        }
    }

    @SubscribeEvent
    public void onHit(LivingDamageEvent.Post event) {
        LivingEntity wearer = event.getEntity();
        if (!(wearer.level() instanceof ServerLevel level) || event.getNewDamage() <= 0) {
            return;
        }
        if (wearer instanceof Player && event.getSource().getEntity() instanceof Player other && other != wearer) {
            FIGHTS.put(Pair.of(wearer.getUUID(), other.getUUID()), level.getGameTime() + FIGHT_TICKS);
        }
        int lvl = worn(wearer, EquipmentSlot.FEET, "wraithstep");
        if (lvl > 0 && wearer.isAlive() && wearer.getHealth() < SpellNumbers.get("wraithstep.hearts") * 2 && Cooldowns.ready(wearer, "wraithstep")) {
            Cooldowns.start(wearer, "wraithstep", SpellNumbers.get("wraithstep.cooldown"));
            wearer.addEffect(new MobEffectInstance(ModEffects.WRAITH, SpellNumbers.ticks("wraithstep.seconds", lvl), 0, false, false, true));
            for (Mob mob : level.getEntitiesOfClass(Mob.class, wearer.getBoundingBox().inflate(GHOST_SIGHT), mob -> Spells.targetOf(mob) == wearer)) {
                PotionPowers.forget(mob);
            }
            for (int i = 0; i < 12; i++) {
                SpellVisuals.one(level, ModParticles.GHOST.get(), wearer.position().add(wearer.getRandom().nextGaussian() * 0.35, wearer.getRandom().nextDouble() * wearer.getBbHeight(),
                        wearer.getRandom().nextGaussian() * 0.35), new Vec3(0, 0.03, 0));
            }
            SpellVisuals.sound(level, wearer.position(), "wraithstep", 1, 1);
        }
    }

    // Spellguard

    @SubscribeEvent
    public void onProjectile(ProjectileImpactEvent event) {
        Projectile projectile = event.getProjectile();
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)
                || !(projectile.level() instanceof ServerLevel level) || projectile.getOwner() == target || event.isCanceled()) {
            return;
        }
        if (projectile.getPersistentData().getBoolean(STOPPED)) {
            event.setCanceled(true);
            return;
        }
        int lvl = worn(target, EquipmentSlot.CHEST, "spellguard");
        ItemStack chest = target.getItemBySlot(EquipmentSlot.CHEST);
        if (lvl <= 0 || !Spells.rolls(target, chest, SpellNumbers.get("spellguard.chance", lvl))) {
            return;
        }
        event.setCanceled(true);
        Vec3 at = projectile.position();
        int color = Spells.color(chest, "spellguard");
        SpellVisuals.ringOfRunes(level, at, 0.3, color, 4, 4, 0.4);
        SpellVisuals.motes(level, at, color, 10, 0.1, 0.06);
        SpellVisuals.sound(level, at, "spellguard", 1, 1);
        if (projectile instanceof AbstractArrow) {
            Vec3 out = at.subtract(target.position()).multiply(1, 0, 1).normalize().scale(target.getBbWidth() * 0.5 + 0.35);
            projectile.getPersistentData().putBoolean(STOPPED, true);
            projectile.setPos(target.position().add(out).add(0, 0.6, 0));
            projectile.setDeltaMovement(0, -0.1, 0);
            projectile.hasImpulse = true;
        } else {
            projectile.discard();
        }
    }

    // Counterglyph

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBlock(LivingShieldBlockEvent event) {
        LivingEntity holder = event.getEntity();
        ItemStack shield = holder.getUseItem();
        int lvl = Spells.level(holder, shield, "counterglyph");
        if (event.isCanceled() || !event.getBlocked() || event.getBlockedDamage() <= 0 || lvl <= 0 || !(holder.level() instanceof ServerLevel level)) {
            return;
        }
        int needed = glyphsNeeded();
        int before = shield.getOrDefault(ModComponents.GLYPHS.get(), 0);
        int glyphs = Math.min(needed, before + 1);
        shield.set(ModComponents.GLYPHS.get(), glyphs);
        SpellVisuals.ringOfRunes(level, holder.position().add(0, holder.getBbHeight() * 0.6, 0), 1.1, Spells.color(shield, "counterglyph"), needed, glyphs, 0);
        SpellVisuals.sound(level, holder.position(), glyphs == needed && before < needed ? "counterglyph_full" : "counterglyph", 0.8F, 0.8F + 0.6F * glyphs / needed);
    }

    public static int glyphsNeeded() {
        return (int) Math.max(1, SpellNumbers.get("counterglyph.blocks"));
    }

    /** Extra hearts from a full shield; empties it. */
    static double spendGlyphs(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack shield = attacker.getItemInHand(hand);
            int lvl = Spells.level(attacker, shield, "counterglyph");
            if (lvl > 0 && shield.getOrDefault(ModComponents.GLYPHS.get(), 0) >= glyphsNeeded()) {
                shield.remove(ModComponents.GLYPHS.get());
                int color = Spells.color(shield, "counterglyph");
                SpellVisuals.runes(level, SpellVisuals.middle(target), color, glyphsNeeded(), 0.15);
                SpellVisuals.pulse(level, target.position(), 2.4, 9, color);
                SpellVisuals.sound(level, target.position(), "counterglyph_spend", 1.1F, 1);
                return SpellNumbers.get("counterglyph.hearts", lvl);
            }
        }
        return 0;
    }

    // Concord

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onHeal(LivingHealEvent event) {
        LivingEntity wearer = event.getEntity();
        if (sharing || event.isCanceled() || !(wearer.level() instanceof ServerLevel level)) {
            return;
        }
        int lvl = worn(wearer, EquipmentSlot.CHEST, "concord");
        float healed = Math.min(event.getAmount(), wearer.getMaxHealth() - wearer.getHealth());
        if (lvl <= 0 || healed <= 0) {
            return;
        }
        double range = SpellNumbers.get("concord.blocks");
        sharing = true;
        try {
            for (ServerPlayer other : level.players()) {
                Long fight = FIGHTS.get(Pair.of(wearer.getUUID(), other.getUUID()));
                if (other == wearer || !other.isAlive() || other.distanceTo(wearer) > range || other.getHealth() >= other.getMaxHealth() || fighting(wearer, other)) {
                    continue;
                }
                other.heal((float) (healed * SpellNumbers.get("concord.heal", lvl) / 100));
                SpellVisuals.stream(level, SpellVisuals.middle(wearer), SpellVisuals.middle(other), 0x9CF58A, 4, 0.5);
                SpellVisuals.pulse(level, other.position(), 1.1, 12, 0x9CF58A);
            }
        } finally {
            sharing = false;
        }
    }

    // Transmute

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onApplicable(MobEffectEvent.Applicable event) {
        LivingEntity wearer = event.getEntity();
        MobEffectInstance effect = event.getEffectInstance();
        if (!event.getApplicationResult() || !(wearer.level() instanceof ServerLevel level) || !(OPPOSITES.get(effect.getEffect()) instanceof Holder<MobEffect> good)) {
            return;
        }
        int lvl = worn(wearer, EquipmentSlot.HEAD, "transmute");
        if (lvl > 0 && Spells.rolls(wearer, wearer.getItemBySlot(EquipmentSlot.HEAD), SpellNumbers.get("transmute.chance", lvl))) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            Later.run(0, () -> wearer.addEffect(new MobEffectInstance(good, effect.getDuration(), effect.getAmplifier())));
            SpellVisuals.swirl(level, wearer, good.value().getColor(), 12);
            SpellVisuals.sound(level, wearer.position(), "transmute", 0.9F, 1);
        }
    }

    // Aftertaste

    @SubscribeEvent
    public void onDrunk(LivingEntityUseItemEvent.Finish event) {
        LivingEntity drinker = event.getEntity();
        if (drinker.level().isClientSide()) {
            return;
        }
        ItemStack potion = event.getItem();
        if (potion.getItem() instanceof ArcanePotionItem item && item.potion().seconds() != null) {
            remember(drinker, List.of(new MobEffectInstance(ModEffects.POTIONS.get(item.potion()), 20 * item.potion().seconds().get())));
        } else if (potion.has(DataComponents.POTION_CONTENTS)) {
            potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects().forEach(effect -> remember(drinker, List.of(effect)));
        }
    }

    private static void remember(LivingEntity drinker, List<MobEffectInstance> effects) {
        for (MobEffectInstance effect : effects) {
            if (!effect.getEffect().value().isInstantenous() && !effect.isInfiniteDuration()) {
                DRUNK.computeIfAbsent(drinker.getUUID(), id -> new HashMap<>()).put(effect.getEffect(), new MobEffectInstance(effect));
            }
        }
    }

    @SubscribeEvent
    public void onExpired(MobEffectEvent.Expired event) {
        LivingEntity drinker = event.getEntity();
        MobEffectInstance over = event.getEffectInstance();
        if (over == null || !(drinker.level() instanceof ServerLevel level)) {
            return;
        }
        ghostGone(level, drinker, over);
        Map<Holder<MobEffect>, MobEffectInstance> drunk = DRUNK.get(drinker.getUUID());
        MobEffectInstance first = drunk == null ? null : drunk.remove(over.getEffect());
        int lvl = first == null ? 0 : worn(drinker, EquipmentSlot.LEGS, "aftertaste");
        if (lvl > 0) {
            int ticks = (int) (first.getDuration() * SpellNumbers.get("aftertaste.duration", lvl) / 100);
            // Effects are being counted down right now, so it waits for the end of the tick.
            Later.run(0, () -> {
                if (drinker.isAlive() && ticks > 0 && drinker.addEffect(new MobEffectInstance(first.getEffect(), ticks, first.getAmplifier()))) {
                    SpellVisuals.swirl(level, drinker, first.getEffect().value().getColor(), 14);
                    SpellVisuals.sound(level, drinker.position(), "aftertaste", 0.8F, 1);
                }
            });
        }
    }

    // Wraithstep. Other players only learn about effects when they are told.

    @SubscribeEvent
    public void onAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().is(ModEffects.WRAITH) && event.getEntity().level() instanceof ServerLevel level) {
            level.getChunkSource().broadcast(event.getEntity(), new ClientboundUpdateMobEffectPacket(event.getEntity().getId(), event.getEffectInstance(), false));
        }
    }

    @SubscribeEvent
    public void onRemoved(MobEffectEvent.Remove event) {
        if (event.getEffectInstance() != null && event.getEntity().level() instanceof ServerLevel level) {
            ghostGone(level, event.getEntity(), event.getEffectInstance());
        }
    }

    private static void ghostGone(ServerLevel level, LivingEntity entity, MobEffectInstance effect) {
        if (effect.is(ModEffects.WRAITH)) {
            level.getChunkSource().broadcast(entity, new ClientboundRemoveMobEffectPacket(entity.getId(), ModEffects.WRAITH));
        }
    }

    @SubscribeEvent
    public void onTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && target.hasEffect(ModEffects.WRAITH)) {
            event.setCanceled(true);
        }
    }

    // Ticks

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long time = level.getGameTime();
        Feet feet = FEET.computeIfAbsent(player.getUUID(), id -> new Feet());
        boolean down = player.isShiftKeyDown();
        if (down && !feet.down) {
            int lvl = time - feet.pressed <= DOUBLE_TAP ? worn(player, EquipmentSlot.FEET, "rune_step") : 0;
            feet.pressed = time;
            if (lvl > 0 && Cooldowns.ready(player, "rune_step") && !player.isPassenger() && !player.isSleeping() && !player.isSpectator()) {
                blink(level, player, lvl);
            }
        }
        feet.down = down;
        if (player.onGround() && !player.isSpectator() && !player.getOnPos().equals(feet.stood)) {
            feet.stood = player.getOnPos();
            int lvl = worn(player, EquipmentSlot.FEET, "lanternstep");
            if (lvl > 0) {
                LIT.computeIfAbsent(level.dimension(), key -> new Long2LongOpenHashMap()).put(feet.stood.asLong(), time + (long) (SpellNumbers.get("lanternstep.minutes", lvl) * 1200));
                level.sendParticles(ModParticles.EMBER.get(), player.getX(), player.getY() + 0.1, player.getZ(), 2, 0.25, 0.05, 0.25, 0.01);
            }
        }
        if (time % 10 == 0) {
            deepen(level, player, time);
        }
        if (player.hasEffect(ModEffects.WRAITH) && time % 2 == 0) {
            SpellVisuals.one(level, ModParticles.GHOST.get(), player.position().add(player.getRandom().nextGaussian() * 0.25, 0.2 + player.getRandom().nextDouble() * 1.4,
                    player.getRandom().nextGaussian() * 0.25), new Vec3(0, 0.015, 0));
        }
        if (time % LAMP_CLEANUP == 0) {
            LIT.values().forEach(lit -> lit.values().removeIf(until -> until < time));
            FIGHTS.values().removeIf(until -> until < time);
        }
    }

    /** Depthforged: the best piece decides. */
    private static void deepen(ServerLevel level, ServerPlayer player, long time) {
        int lvl = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                lvl = Math.max(lvl, worn(player, slot, "depthforged"));
            }
        }
        double more = lvl == 0 ? 0 : Mth.clamp(Math.floor(-player.getY() / Math.max(1, SpellNumbers.get("depthforged.blocks"))), 0, SpellNumbers.get("depthforged.cap", lvl));
        AttributeInstance toughness = player.getAttribute(Attributes.ARMOR_TOUGHNESS);
        if (toughness == null) {
            return;
        }
        if (more <= 0) {
            toughness.removeModifier(DEPTH);
        } else {
            toughness.addOrUpdateTransientModifier(new AttributeModifier(DEPTH, more, AttributeModifier.Operation.ADD_VALUE));
            if (time % 20 == 0) {
                SpellVisuals.motes(level, SpellVisuals.middle(player), GRAY, (int) more, 0.35, 0.01);
            }
        }
    }

    // Rune Step

    /** Where a blink ends: straight ahead, up steps of one block, stopping at the first wall. */
    static Vec3 landing(ServerLevel level, ServerPlayer player, double blocks) {
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 start = player.position();
        Vec3 end = start;
        for (double d = 0.5; d <= blocks; d += 0.5) {
            Vec3 next = new Vec3(start.x + look.x * d, end.y, start.z + look.z * d);
            if (!free(level, player, next)) {
                // One block up is a step, more is a wall.
                next = next.add(0, 1, 0);
                if (!free(level, player, next) || !free(level, player, end.add(0, 1, 0))) {
                    break;
                }
            }
            end = next;
        }
        return end;
    }

    private static void blink(ServerLevel level, ServerPlayer player, int lvl) {
        Vec3 start = player.position();
        Vec3 end = landing(level, player, SpellNumbers.get("rune_step.blocks", lvl));
        if (end.distanceTo(start) < 1) {
            return;
        }
        Cooldowns.start(player, "rune_step", SpellNumbers.get("rune_step.cooldown"));
        int color = Spells.color(player.getItemBySlot(EquipmentSlot.FEET), "rune_step");
        flash(level, start, color);
        player.teleportTo(end.x, end.y, end.z);
        flash(level, end, color);
        SpellVisuals.stream(level, start.add(0, 0.9, 0), end.add(0, 0.9, 0), color, 16, 0.8);
        SpellVisuals.sound(level, end, "rune_step", 1, 1);
    }

    private static boolean free(ServerLevel level, ServerPlayer player, Vec3 at) {
        return level.isLoaded(BlockPos.containing(at)) && level.getWorldBorder().isWithinBounds(at.x, at.z) && level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(at).deflate(1.0E-4));
    }

    private static void flash(ServerLevel level, Vec3 at, int color) {
        SpellVisuals.runes(level, at.add(0, 0.9, 0), color, 9, 0.09);
        SpellVisuals.pulse(level, at, 1.4, 9, color);
    }

    // Lanternstep

    @SubscribeEvent
    public void onSpawn(MobSpawnEvent.PositionCheck event) {
        Long2LongOpenHashMap lit = LIT.get(event.getLevel().getLevel().dimension());
        if (lit != null && event.getEntity() instanceof Enemy && !byHand(event.getSpawnType())
                && lit.get(BlockPos.containing(event.getX(), event.getY() - 0.5, event.getZ()).asLong()) > event.getLevel().getLevel().getGameTime()) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    /** Spawners, eggs and commands still work. */
    private static boolean byHand(EntitySpawnReason type) {
        return type == EntitySpawnReason.SPAWNER || type == EntitySpawnReason.TRIAL_SPAWNER || type == EntitySpawnReason.SPAWN_ITEM_USE || type == EntitySpawnReason.COMMAND || type == EntitySpawnReason.DISPENSER;
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        FIGHTS.clear();
        DRUNK.clear();
        FEET.clear();
        LIT.clear();
    }
}
