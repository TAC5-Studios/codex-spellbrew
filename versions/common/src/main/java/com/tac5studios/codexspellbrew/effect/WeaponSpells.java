package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.compat.Era;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.drop.ShardRoller;
import com.tac5studios.codexspellbrew.item.ArcanePotionItem;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModEffects;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What the sword, axe and mace enchants do. */
@SuppressWarnings("resource") // levels are the game's to close
public final class WeaponSpells {
    private static final TagKey<DamageType> MELEE_HITS = TagKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "melee_hits"));
    private static final String BREW_KILLS = "codex_spellbrew.brewblade";
    private static final double GRUDGE_SIGHT = 48;
    private static final int YANK_PAUSE = 20;

    private record Brands(UUID target, UUID by) {
    }

    private record Hex(double percent, long until) {
    }

    private static final class Anchor {
        private final LivingEntity target;
        private final LivingEntity by;
        private final Vec3 at;
        private final double hearts;
        private final int color;
        private final long until;
        private long next;

        private Anchor(LivingEntity target, LivingEntity by, double hearts, int color, long until) {
            this.target = target;
            this.by = by;
            this.at = target.position();
            this.hearts = hearts;
            this.color = color;
            this.until = until;
        }
    }

    private static final Map<Brands, List<Long>> BRANDS = new HashMap<>();
    private static final Map<UUID, UUID> GRUDGES = new HashMap<>();
    private static final Map<UUID, Hex> HEXES = new HashMap<>();
    private static final Map<UUID, Anchor> ANCHORS = new HashMap<>();

    static boolean isMelee(DamageSource source) {
        return source.is(MELEE_HITS);
    }

    /** The weapon behind a hit: swung, or the one that fired the projectile. Empty for thorns, fire and the like. */
    static ItemStack weaponOf(DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        return weapon != null && (isMelee(source) || source.getDirectEntity() instanceof Projectile) ? weapon : ItemStack.EMPTY;
    }

    // Before the hit

    @SubscribeEvent
    public void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        double more = 0;
        Hex hex = HEXES.get(target.getUUID());
        if (hex != null && level.getGameTime() < hex.until && source.getEntity() != null) {
            more += hex.percent;
        }
        if (source.getEntity() instanceof LivingEntity attacker && attacker != target) {
            if (attacker.hasEffect(ModEffects.STUNNED) && isMelee(source)) {
                event.setCanceled(true);
                return;
            }
            ItemStack weapon = weaponOf(source);
            boolean lands = target.invulnerableTime <= 10;
            if (isMelee(source)) {
                more += beforeSwing(level, attacker, target, weapon, lands);
                int ward = Spells.level(attacker, weapon, "wardbreaker");
                if (ward > 0) {
                    float kept = (float) Math.max(0, 1 - SpellNumbers.get("wardbreaker.armor", ward) / 100);
                    event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> reduction * kept);
                    if (lands && target.getArmorValue() > 0) {
                        SpellVisuals.motes(level, SpellVisuals.middle(target), 0xC9D2DC, 6, 0.3, 0.08);
                        SpellVisuals.sound(level, target.position(), "wardbreaker", 0.7F, 1);
                    }
                }
                if (lands) {
                    event.setAmount(event.getAmount() + (float) (2 * ArmorSpells.spendGlyphs(level, attacker, target)));
                }
            }
        }
        if (more > 0) {
            event.setAmount((float) (event.getAmount() * (1 + more / 100)));
        }
    }

    /** Percent more damage for this swing. */
    private static double beforeSwing(ServerLevel level, LivingEntity attacker, LivingEntity target, ItemStack weapon, boolean lands) {
        double more = 0;
        int lvl = Spells.level(attacker, weapon, "grudgebearer");
        if (lvl > 0 && target.getUUID().equals(GRUDGES.get(attacker.getUUID()))) {
            more += SpellNumbers.get("grudgebearer.damage", lvl);
        }
        lvl = Spells.level(attacker, weapon, "guardians_oath");
        if (lvl > 0 && target instanceof Mob mob) {
            LivingEntity prey = Spells.targetOf(mob);
            if (prey instanceof AbstractVillager || prey instanceof OwnableEntity pet && attacker.getUUID().equals(Era.owner(pet))) {
                more += SpellNumbers.get("guardians_oath.damage", lvl);
                if (lands) {
                    SpellVisuals.mark(level, null, ModParticles.OATH_MARK.get(), prey, 30);
                    SpellVisuals.sound(level, prey.position(), "guardians_oath", 0.8F, 1);
                }
            }
        }
        return more;
    }

    // After the hit

    @SubscribeEvent
    public void onHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (event.getNewDamage() <= 0 || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        if (target instanceof Player && source.getEntity() instanceof Mob mob) {
            GRUDGES.put(target.getUUID(), mob.getUUID());
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == target) {
            return;
        }
        ItemStack weapon = weaponOf(source);
        if (weapon.isEmpty() || !weapon.isEnchanted()) {
            return;
        }
        boolean melee = isMelee(source);
        int lvl = Spells.level(attacker, weapon, "hexmark");
        if (lvl > 0 && target.isAlive() && Cooldowns.ready(attacker, "hexmark")) {
            Cooldowns.start(attacker, "hexmark", SpellNumbers.get("hexmark.cooldown"));
            int ticks = SpellNumbers.ticks("hexmark.seconds", lvl);
            HEXES.put(target.getUUID(), new Hex(SpellNumbers.get("hexmark.damage", lvl), level.getGameTime() + ticks));
            SpellVisuals.mark(level, null, ModParticles.HEX_MARK.get(), target, ticks);
            SpellVisuals.runes(level, SpellVisuals.middle(target), Spells.color(weapon, "hexmark"), 5, 0.06);
            SpellVisuals.sound(level, target.position(), "hexmark", 0.9F, 1);
        }
        if (!melee) {
            return;
        }
        lvl = Spells.level(attacker, weapon, "runebrand");
        if (lvl > 0 && target.isAlive()) {
            brand(level, attacker, target, lvl, Spells.color(weapon, "runebrand"));
        }
        lvl = Spells.level(attacker, weapon, "anchor_rune");
        if (lvl > 0 && target.isAlive() && !ANCHORS.containsKey(target.getUUID())) {
            int ticks = SpellNumbers.ticks("anchor_rune.seconds", lvl);
            int color = Spells.color(weapon, "anchor_rune");
            ANCHORS.put(target.getUUID(), new Anchor(target, attacker, SpellNumbers.get("anchor_rune.hearts", lvl), color, level.getGameTime() + ticks));
            SpellVisuals.circle(level, target.position(), SpellNumbers.get("anchor_rune.blocks"), ticks, color);
            SpellVisuals.sound(level, target.position(), "anchor_rune", 0.9F, 1);
        }
        lvl = Spells.level(attacker, weapon, "quakeheart");
        if (lvl > 0 && MaceItem.canSmashAttack(attacker) && Cooldowns.ready(attacker, "quakeheart")) {
            Cooldowns.start(attacker, "quakeheart", SpellNumbers.get("quakeheart.cooldown"));
            quake(level, attacker, target, lvl, Spells.color(weapon, "quakeheart"));
        }
    }

    private static void brand(ServerLevel level, LivingEntity attacker, LivingEntity target, int lvl, int color) {
        long now = level.getGameTime();
        Brands key = new Brands(target.getUUID(), attacker.getUUID());
        List<Long> brands = BRANDS.computeIfAbsent(key, k -> new ArrayList<>());
        brands.removeIf(at -> now - at > SpellNumbers.ticks("runebrand.seconds", 1));
        brands.add(now);
        int needed = (int) Math.max(1, SpellNumbers.get("runebrand.brands"));
        if (brands.size() < needed) {
            SpellVisuals.ringOfRunes(level, SpellVisuals.middle(target), target.getBbWidth() * 0.5 + 0.35, color, needed, brands.size(), now * 0.7);
            SpellVisuals.sound(level, target.position(), "runebrand", 0.7F, 0.9F + 0.15F * brands.size());
            return;
        }
        BRANDS.remove(key);
        Later.blow(attacker, target, SpellNumbers.get("runebrand.hearts", lvl), 0);
        double push = SpellNumbers.get("runebrand.knockback");
        if (push > 0) {
            // Half a block of strength per level, like the vanilla enchant.
            Later.run(0, () -> {
                target.knockback(push * 0.5, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
                target.hurtMarked = true;
            });
        }
        SpellVisuals.runes(level, SpellVisuals.middle(target), color, 14, 0.16);
        SpellVisuals.pulse(level, target.position(), 2.6, 10, color);
        SpellVisuals.sound(level, target.position(), "runebrand_burst", 1.6F, 1);
    }

    private static void quake(ServerLevel level, LivingEntity attacker, LivingEntity target, int lvl, int color) {
        double radius = SpellNumbers.get("quakeheart.blocks");
        int ticks = SpellNumbers.ticks("quakeheart.seconds", lvl);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && mob.distanceTo(target) <= radius + mob.getBbWidth() && !(mob instanceof OwnableEntity pet && Era.owner(pet) != null))) {
            if (mob.addEffect(new MobEffectInstance(ModEffects.STUNNED, ticks, 0, false, false, true), attacker)) {
                SpellVisuals.mark(level, null, ModParticles.STUN_MARK.get(), mob, ticks);
            }
        }
        SpellVisuals.pulse(level, target.position(), radius, 9, color);
        SpellVisuals.pulse(level, target.position(), radius * 0.65, 14, 0xB9A48A);
        SpellVisuals.sound(level, target.position(), "quakeheart", 1.3F, 1);
    }

    // Kills

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onKill(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        HEXES.remove(victim.getUUID());
        ANCHORS.remove(victim.getUUID());
        GRUDGES.values().removeIf(victim.getUUID()::equals);
        if (!(victim.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof Player player) || player == victim || !isMelee(event.getSource())) {
            return;
        }
        ItemStack weapon = weaponOf(event.getSource());
        int lvl = Spells.level(player, weapon, "brewblade");
        if (lvl > 0 && victim instanceof Mob) {
            brewKill(level, player, lvl);
        }
        lvl = Spells.level(player, weapon, "spellthief");
        if (lvl > 0) {
            borrow(level, player, victim, lvl, weapon);
        }
    }

    private static void brewKill(ServerLevel level, Player player, int lvl) {
        CompoundTag data = player.getPersistentData();
        int kills = data.getInt(BREW_KILLS) + 1;
        if (kills < SpellNumbers.get("brewblade.kills", lvl)) {
            data.putInt(BREW_KILLS, kills);
            return;
        }
        List<ItemStack> known = new ArrayList<>();
        for (String id : Discoveries.potions(player)) {
            ItemStack potion = potion(id);
            if (!potion.isEmpty()) {
                known.add(potion);
            }
        }
        if (known.isEmpty()) {
            return;
        }
        data.remove(BREW_KILLS);
        ItemStack potion = known.get(player.getRandom().nextInt(known.size()));
        PotionContents contents = potion.get(DataComponents.POTION_CONTENTS);
        int color = contents != null ? contents.getColor() & 0xFFFFFF : potion.getItem() instanceof ArcanePotionItem item ? item.potion().color() : 0xB56AFF;
        ItemHandlerHelper.giveItemToPlayer(player, potion);
        SpellVisuals.swirl(level, player, color, 16);
        SpellVisuals.sound(level, player.position(), "brewblade", 1, 1);
    }

    /** The potion behind a discovered id, or nothing when it is gone or not allowed. */
    private static ItemStack potion(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) {
            return ItemStack.EMPTY;
        }
        if (key.getNamespace().equals(CodexSpellbrew.MOD_ID)) {
            Item item = BuiltInRegistries.ITEM.getValue(key);
            return item instanceof ArcanePotionItem arcane && (arcane.tier() != Tier.GOD || SpellNumbers.get("brewblade.divine_potions") > 0) ? new ItemStack(item) : ItemStack.EMPTY;
        }
        return BuiltInRegistries.POTION.get(ResourceKey.create(Registries.POTION, key))
                .map(holder -> PotionContents.createItemStack(Items.POTION, holder)).orElse(ItemStack.EMPTY);
    }

    /** Shardseeker: an Essence Shard from this kill may be one tier higher. */
    public static ItemStack seek(Player killer, DamageSource source, ItemStack shard) {
        ItemStack weapon = weaponOf(source);
        int lvl = Spells.level(killer, weapon, "shardseeker");
        return lvl > 0 && Spells.rolls(killer, weapon, SpellNumbers.get("shardseeker.chance", lvl)) ? ShardRoller.raise(shard) : shard;
    }

    // Spellthief. The borrowed enchant is only a note on the item; the item's own enchants never change.

    private static void borrow(ServerLevel level, Player player, LivingEntity victim, int lvl, ItemStack sword) {
        List<Runnable> choices = new ArrayList<>();
        double seconds = SpellNumbers.get("spellthief.seconds", lvl);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack theirs = victim.getItemBySlot(slot);
            ItemStack mine = player.getItemBySlot(slot);
            if (mine.isEmpty() || !theirs.isEnchanted()) {
                continue;
            }
            for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(theirs).entrySet()) {
                Holder<Enchantment> enchant = entry.getKey();
                var own = EnchantmentHelper.getEnchantmentsForCrafting(mine);
                if (GearEnchants.of(enchant) != null || enchant.is(EnchantmentTags.CURSE) || !mine.supportsEnchantment(enchant) || own.getLevel(enchant) >= entry.getIntValue()
                        || own.keySet().stream().anyMatch(other -> !other.equals(enchant) && !Enchantment.areCompatible(enchant, other))) {
                    continue;
                }
                enchant.unwrapKey().ifPresent(key -> choices.add(() -> {
                    mine.set(ModComponents.LOAN.get(), new Loan(key.location(), entry.getIntValue(), System.currentTimeMillis() + (long) (seconds * 1000)));
                    player.displayClientMessage(Component.translatable("message.codex_spellbrew.borrowed", Enchantment.getFullname(enchant, entry.getIntValue()), (int) seconds).withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }));
            }
        }
        if (!choices.isEmpty()) {
            choices.get(player.getRandom().nextInt(choices.size())).run();
            SpellVisuals.stream(level, SpellVisuals.middle(victim), SpellVisuals.middle(player), 0xC46BFF, 18, 0.9);
            SpellVisuals.sound(level, player.position(), "spellthief", 1, 1);
        }
    }

    @SubscribeEvent
    public void onEnchantLevels(GetEnchantmentLevelEvent event) {
        Loan loan = event.getStack().get(ModComponents.LOAN.get());
        if (loan != null && !loan.over()) {
            event.getHolder(ResourceKey.create(Registries.ENCHANTMENT, loan.enchant())).ifPresent(holder -> event.getEnchantments().upgrade(holder, loan.level()));
        }
    }

    // Essence Surge

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack sword = event.getItemStack();
        int lvl = Spells.level(player, sword, "essence_surge");
        // Bahamut and something usable in the other hand, like a shield, go first unless you sneak.
        if (lvl <= 0 || DragonWeapons.wantsClick(player, sword) || player.getOffhandItem().getUseDuration(player) > 0 && !player.isShiftKeyDown()) {
            return;
        }
        if (!Cooldowns.ready(player, "essence_surge")) {
            tell(player, Component.translatable("message.codex_spellbrew.surge_wait", Cooldowns.secondsLeft(player, "essence_surge")));
            return;
        }
        if (!player.hasInfiniteMaterials() && player.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.ESSENCE_OF_MAGIC.get()), 1, player.inventoryMenu.getCraftSlots()) == 0) {
            tell(player, Component.translatable("message.codex_spellbrew.surge_essence"));
            return;
        }
        Cooldowns.start(player, "essence_surge", SpellNumbers.get("essence_surge.cooldown"));
        Spells.surge(player, SpellNumbers.ticks("essence_surge.seconds", lvl));
        ServerLevel level = player.serverLevel();
        int color = Spells.color(sword, "essence_surge");
        SpellVisuals.pulse(level, player.position(), 2.4, 12, color);
        SpellVisuals.runes(level, SpellVisuals.middle(player), color, 12, 0.10);
        SpellVisuals.swirl(level, player, 0x6FF2EE, 14);
        SpellVisuals.sound(level, player.position(), "essence_surge", 1, 1);
        tell(player, Component.translatable("message.codex_spellbrew.surge"));
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    private static void tell(ServerPlayer player, Component message) {
        player.displayClientMessage(message.copy().withStyle(ChatFormatting.AQUA), true);
    }

    // Ticks

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        long time = level.getGameTime();
        ItemStack held = player.getMainHandItem();
        if (held.isEnchanted()) {
            if (time % 20 == 0 && Spells.level(player, held, "grudgebearer") > 0 && GRUDGES.get(player.getUUID()) instanceof UUID id
                    && level.getEntity(id) instanceof LivingEntity foe && foe.isAlive() && foe.distanceTo(player) < GRUDGE_SIGHT) {
                SpellVisuals.mark(level, player, ModParticles.GRUDGE_MARK.get(), foe, 22);
            }
            if (time % 5 == 0 && Spells.surging(player) && Spells.level(player, held, "essence_surge") > 0) {
                SpellVisuals.motes(level, SpellVisuals.middle(player), 0x6FF2EE, 2, 0.35, 0.02);
            }
        }
        if (time % 20 == 0) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                Loan loan = stack.get(ModComponents.LOAN.get());
                if (loan != null && loan.over()) {
                    stack.remove(ModComponents.LOAN.get());
                }
            }
        }
    }

    @SubscribeEvent
    public void afterTick(ServerTickEvent.Post event) {
        Later.tick();
        ANCHORS.values().removeIf(anchor -> !hold(anchor));
        if (event.getServer().getTickCount() % 200 == 0) {
            long now = event.getServer().overworld().getGameTime();
            HEXES.values().removeIf(hex -> hex.until < now);
            BRANDS.values().removeIf(brands -> brands.isEmpty() || now - brands.getLast() > 1200);
        }
    }

    private static boolean hold(Anchor anchor) {
        LivingEntity target = anchor.target;
        if (!target.isAlive() || target.isRemoved() || !(target.level() instanceof ServerLevel level) || level.getGameTime() >= anchor.until) {
            return false;
        }
        Vec3 way = anchor.at.subtract(target.position());
        double distance = way.horizontalDistance();
        if (distance > SpellNumbers.get("anchor_rune.blocks") && level.getGameTime() >= anchor.next) {
            anchor.next = level.getGameTime() + YANK_PAUSE;
            Vec3 pull = new Vec3(way.x, 0, way.z).normalize().scale(Math.min(2.6, 0.32 * distance)).add(0, 0.32, 0);
            target.setDeltaMovement(pull);
            target.hurtMarked = true;
            Later.blow(anchor.by, target, anchor.hearts, 0);
            SpellVisuals.stream(level, SpellVisuals.middle(target), anchor.at.add(0, 0.2, 0), anchor.color, 14, 0.5);
            SpellVisuals.sound(level, target.position(), "anchor_yank", 1, 1);
        }
        return true;
    }

    @SubscribeEvent
    public void onStopped(ServerStoppedEvent event) {
        BRANDS.clear();
        GRUDGES.clear();
        HEXES.clear();
        ANCHORS.clear();
        Later.clear();
        Spells.clear();
    }
}
