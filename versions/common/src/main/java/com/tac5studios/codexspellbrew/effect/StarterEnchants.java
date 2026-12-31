package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.compat.Era;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.book.GearType;
import com.tac5studios.codexspellbrew.config.EnchantSettings;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

/** The six starter enchants: Nightshade, Bloodwake, Second Skin, Rimefang, Tempest Edge and Featherstep. */
@SuppressWarnings("resource") // levels are the game's to close
public final class StarterEnchants {
    /** Damage that counts as swinging a weapon. Projectiles are recognised on their own. */
    private static final TagKey<DamageType> MELEE_HITS = TagKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "melee_hits"));

    private record Strike(LivingEntity attacker, LivingEntity target, int rgb) {
    }

    private final List<Strike> strikes = new ArrayList<>();
    private LivingEntity hitTarget;
    private float hitHealth;

    // A killing blow reports more damage than the target had left, so its health is noted before it lands.
    @SubscribeEvent
    public void beforeDamage(LivingDamageEvent.Pre event) {
        hitTarget = event.getEntity();
        hitHealth = event.getEntity().getHealth();
    }

    @SubscribeEvent
    public void onHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        float dealt = target == hitTarget ? Math.min(event.getNewDamage(), hitHealth) : event.getNewDamage();
        hitTarget = null;
        if (dealt <= 0 || !(target.level() instanceof ServerLevel level) || !(source.getEntity() instanceof LivingEntity attacker) || attacker == target) {
            return;
        }
        boolean melee = source.is(MELEE_HITS);
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty() || !weapon.isEnchanted() || !melee && !(source.getDirectEntity() instanceof Projectile)) {
            return;
        }
        for (GearEnchants.Applied applied : GearEnchants.on(weapon)) {
            int lvl = Spells.boosted(attacker, weapon, applied);
            switch (applied.enchant().id().getPath()) {
                case "bloodwake" -> {
                    if (melee && EnchantSettings.bloodwake) {
                        bloodwake(level, attacker, target, dealt, lvl);
                    }
                }
                case "nightshade" -> {
                    if (melee && EnchantSettings.nightshade && target.isAlive()) {
                        nightshade(level, attacker, target, lvl);
                    }
                }
                case "rimefang" -> {
                    if (EnchantSettings.rimefang && target.isAlive()) {
                        rimefang(level, attacker, target, weapon, lvl);
                    }
                }
                case "tempest_edge" -> {
                    if (melee && EnchantSettings.tempestEdge && target.isAlive()) {
                        tempestEdge(attacker, target, weapon, lvl, applied.tier());
                    }
                }
                default -> {
                }
            }
        }
    }

    private static void bloodwake(ServerLevel level, LivingEntity attacker, LivingEntity target, float dealt, int lvl) {
        float heal = (float) (dealt * EnchantSettings.at(EnchantSettings.bloodwakeHeal, lvl) / 100);
        if (heal <= 0 || !attacker.isAlive() || cannotHeal(attacker)) {
            return;
        }
        float missing = attacker.getMaxHealth() - attacker.getHealth();
        if (missing > 0) {
            attacker.heal(Math.min(heal, missing));
        }
        if (heal > missing) {
            BloodWard.add(attacker, heal - Math.max(0, missing));
        }
        EffectVisuals.drain(level, target, attacker, heal);
    }

    private static void nightshade(ServerLevel level, LivingEntity attacker, LivingEntity target, int lvl) {
        int ticks = ticks(EnchantSettings.at(EnchantSettings.nightshadeSeconds, lvl));
        int amplifier = Math.max(0, (int) EnchantSettings.at(EnchantSettings.nightshadeStrength, lvl) - 1);
        if (ticks <= 0) {
            return;
        }
        // Poison's own bubbles stay off; the spores come from the second effect. Mobs immune to poison get neither.
        target.addEffect(new MobEffectInstance(MobEffects.POISON, ticks, amplifier, false, false, true), attacker);
        if (target.hasEffect(MobEffects.POISON)) {
            target.addEffect(new MobEffectInstance(ModEffects.NIGHTSHADE, ticks, 0, false, true, true), attacker);
            EffectVisuals.spores(level, target);
        }
    }

    private static void rimefang(ServerLevel level, LivingEntity attacker, LivingEntity target, ItemStack weapon, int lvl) {
        if (target.hasEffect(ModEffects.FROZEN) || !target.canFreeze() || !Spells.rolls(attacker, weapon, EnchantSettings.at(EnchantSettings.rimefangChance, lvl))) {
            return;
        }
        int ticks = ticks(EnchantSettings.at(EnchantSettings.rimefangSeconds, lvl));
        if (ticks > 0 && target.addEffect(new MobEffectInstance(ModEffects.FROZEN, ticks, 0, false, true, true), attacker)) {
            // Frost on a player's screen, just short of the point where it starts to hurt.
            target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() - 1));
            EffectVisuals.freeze(level, target, ticks);
        }
    }

    private void tempestEdge(LivingEntity attacker, LivingEntity target, ItemStack weapon, int lvl, Tier tier) {
        if (Cooldowns.ready(attacker, "tempest_edge") && Spells.rolls(attacker, weapon, EnchantSettings.at(EnchantSettings.tempestEdgeChance, lvl))) {
            Cooldowns.start(attacker, "tempest_edge", EnchantSettings.tempestEdgeCooldown);
            strikes.add(new Strike(attacker, target, tier.color().getValue()));
        }
    }

    // The bolt lands at the end of the tick, once the hit that called it is over and done.
    @SubscribeEvent
    public void afterTick(ServerTickEvent.Post event) {
        if (!strikes.isEmpty()) {
            List<Strike> now = List.copyOf(strikes);
            strikes.clear();
            for (Strike strike : now) {
                LivingEntity target = strike.target();
                if (target.isAlive() && target.level() instanceof ServerLevel level) {
                    EffectVisuals.lightning(level, target, strike.rgb());
                    target.invulnerableTime = 0;
                    target.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.LIGHTNING_BOLT),
                            null, strike.attacker()), (float) (EnchantSettings.tempestEdgeHearts * 2));
                }
            }
        }
        BloodWard.tick();
    }

    // Last in line, so a hit another mod already stopped doesn't use the block up.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity wearer = event.getEntity();
        DamageSource source = event.getSource();
        if (!EnchantSettings.secondSkin || event.getAmount() <= 0 || !(wearer.level() instanceof ServerLevel level) || !isHit(source)) {
            return;
        }
        // Hits that wouldn't have hurt anyway: right after another hit, or into a raised shield.
        if (wearer.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN) || Era.blocks(wearer, source, event.getAmount())) {
            return;
        }
        int lvl = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = wearer.getItemBySlot(slot);
            // Armor counts when worn, shields when held.
            if (slot.isArmor() ? wearer.getEquipmentSlotForItem(stack) == slot : GearType.SHIELDS.fits(stack)) {
                lvl = Math.max(lvl, GearEnchants.level(stack, "second_skin"));
            }
        }
        if (lvl > 0 && Cooldowns.ready(wearer, "second_skin")) {
            Cooldowns.start(wearer, "second_skin", EnchantSettings.at(EnchantSettings.secondSkinSeconds, lvl));
            event.setCanceled(true);
            EffectVisuals.secondSkin(level, wearer);
        }
    }

    /** Someone or something hitting you, not burning, falling, drowning, poison or the void. */
    private static boolean isHit(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (source.getEntity() != null || source.getDirectEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION));
    }

    @SubscribeEvent
    public void onFall(LivingFallEvent event) {
        LivingEntity wearer = event.getEntity();
        if (!EnchantSettings.featherstep || !(wearer.level() instanceof ServerLevel level)
                || GearEnchants.level(wearer.getItemBySlot(EquipmentSlot.FEET), "featherstep") <= 0) {
            return;
        }
        double distance = event.getDistance();
        boolean wouldHurt = distance > wearer.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) && event.getDamageMultiplier() > 0;
        event.setDamageMultiplier(distance <= EnchantSettings.featherstepBlocks ? 0
                : event.getDamageMultiplier() * (float) (1 - EnchantSettings.featherstepReduction / 100));
        if (wouldHurt) {
            EffectVisuals.feathers(level, wearer, (float) distance);
        }
    }

    @SubscribeEvent
    public void onHeal(LivingHealEvent event) {
        if (cannotHeal(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BloodWard.remove(event.getEntity());
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        strikes.clear();
        Cooldowns.clear();
        BloodWard.clear();
    }

    private static boolean cannotHeal(LivingEntity entity) {
        return entity.hasEffect(ModEffects.NIGHTSHADE) && entity.hasEffect(MobEffects.POISON);
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }
}
