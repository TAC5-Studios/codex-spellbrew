package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.compat.Nbt;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.network.BlessingList;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** The wishes that stay with a player for good. Kept with the player, through death too. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Blessings {
    private static final String KEY = "codex_spellbrew.blessings";
    private static final String LIST = "list";
    private static final String GAZE = "gaze";
    private static final String POCKETS = "pockets";
    private static final int POCKET_SLOTS = 9;
    private static final int REFRESH = 100;
    /** Longer than the last seconds in which Night Vision flickers. */
    private static final int EFFECT_TICKS = 700;
    private static final int LIGHT_EVERY = 4;
    private static final int LIGHT_LASTS = 14;

    /** What everyone near is known to have, on the server from their data, on the client from the server. */
    private static final Map<UUID, Set<Wish>> SERVER = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<Wish>> CLIENT = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CLIENT_GAZE = new ConcurrentHashMap<>();

    public static boolean has(Entity entity, Wish wish) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        if (player.level().isClientSide()) {
            Set<Wish> known = CLIENT.get(player.getUUID());
            return known != null && known.contains(wish);
        }
        return SERVER.computeIfAbsent(player.getUUID(), id -> read(player)).contains(wish);
    }

    /** The colour someone's eyes glow in on this client, or -1. */
    public static int gaze(Player player) {
        return CLIENT_GAZE.getOrDefault(player.getUUID(), -1);
    }

    public static void learn(UUID player, Set<Wish> wishes, int gaze) {
        CLIENT.put(player, wishes);
        if (gaze >= 0) {
            CLIENT_GAZE.put(player, gaze);
        } else {
            CLIENT_GAZE.remove(player);
        }
    }

    public static void forgetAll() {
        SERVER.clear();
    }

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
    }

    private static void save(Player player, CompoundTag data) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.put(KEY, data);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    private static Set<Wish> read(Player player) {
        Set<Wish> out = EnumSet.noneOf(Wish.class);
        ListTag list = data(player).getList(LIST, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            Wish wish = Wish.byId(list.getString(i));
            if (wish != null) {
                out.add(wish);
            }
        }
        return out;
    }

    static void give(ServerPlayer player, Wish wish, int color) {
        CompoundTag data = data(player);
        if (!has(player, wish)) {
            ListTag list = data.getList(LIST, Tag.TAG_STRING);
            list.add(StringTag.valueOf(wish.id()));
            data.put(LIST, list);
        }
        if (wish == Wish.GAZE) {
            data.putInt(GAZE, color & 0xFFFFFF);
        }
        save(player, data);
        SERVER.put(player.getUUID(), read(player));
        apply(player);
        if (wish == Wish.VIGOR) {
            player.heal(4);
        }
        tell(player);
    }

    /** Staff can take them all back. */
    public static void clear(ServerPlayer player) {
        CompoundTag data = data(player);
        data.remove(LIST);
        data.remove(GAZE);
        save(player, data);
        SERVER.put(player.getUUID(), read(player));
        apply(player);
        player.removeEffect(MobEffects.NIGHT_VISION);
        player.removeEffect(MobEffects.HERO_OF_THE_VILLAGE);
        tell(player);
    }

    private static BlessingList news(ServerPlayer player) {
        return new BlessingList(player.getUUID(), Set.copyOf(SERVER.computeIfAbsent(player.getUUID(), id -> read(player))), has(player, Wish.GAZE) ? data(player).getInt(GAZE) : -1);
    }

    private static void tell(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, news(player));
    }

    private static void attribute(Player player, Holder<Attribute> attribute, Wish wish, double amount, Operation how) {
        AttributeInstance on = player.getAttribute(attribute);
        if (on == null) {
            return;
        }
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "wish/" + wish.id());
        if (has(player, wish)) {
            on.addOrReplacePermanentModifier(new AttributeModifier(id, amount, how));
        } else {
            on.removeModifier(id);
        }
    }

    private static void apply(Player player) {
        attribute(player, Attributes.MAX_HEALTH, Wish.VIGOR, 4, Operation.ADD_VALUE);
        attribute(player, Attributes.MOVEMENT_SPEED, Wish.SWIFTNESS, 0.10, Operation.ADD_MULTIPLIED_BASE);
        attribute(player, Attributes.LUCK, Wish.LUCK, 5, Operation.ADD_VALUE);
        attribute(player, Attributes.BLOCK_BREAK_SPEED, Wish.GRIP, 0.15, Operation.ADD_MULTIPLIED_BASE);
        effects(player);
    }

    private static void effects(Player player) {
        effect(player, Wish.SIGHT, MobEffects.NIGHT_VISION);
        effect(player, Wish.VILLAGE_HERO, MobEffects.HERO_OF_THE_VILLAGE);
    }

    private static void effect(Player player, Wish wish, Holder<MobEffect> effect) {
        if (has(player, wish)) {
            player.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, 0, true, false, false));
        }
    }

    // Coming and going

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SERVER.put(player.getUUID(), read(player));
            apply(player);
            tell(player);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SERVER.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onSeen(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer) {
            PacketDistributor.sendToPlayer(viewer, news(seen));
        }
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            apply(player);
            tell(player);
            if (!event.isEndConquered() && has(player, Wish.VIGOR)) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    /** Soulkeeper: nothing drops, and it is all still there afterwards. Last, so no other mod's share of it comes on top. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && has(event.getOriginal(), Wish.SOULKEEPER)) {
            event.getEntity().experienceLevel = event.getOriginal().experienceLevel;
            event.getEntity().experienceProgress = event.getOriginal().experienceProgress;
            event.getEntity().totalExperience = event.getOriginal().totalExperience;
        }
    }

    @SubscribeEvent
    public void onExperienceDrop(LivingExperienceDropEvent event) {
        if (has(event.getEntity(), Wish.SOULKEEPER)) {
            event.setCanceled(true);
        }
    }

    // All the time

    @SubscribeEvent
    public void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % REFRESH == 0) {
            effects(player);
        }
        if (player.isOnFire() && has(player, Wish.DRAGONHIDE)) {
            player.clearFire();
        }
        if (player.getTicksFrozen() > 0 && has(player, Wish.FROSTBORN)) {
            player.setTicksFrozen(0);
        }
        if (player.tickCount % LIGHT_EVERY == 0 && !player.isSpectator() && has(player, Wish.LIGHTBEARER)) {
            shine(player);
        }
    }

    /** A light of his own at his head. It goes out by itself soon after he has moved on. */
    private static void shine(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos at = BlockPos.containing(player.getEyePosition());
        BlockState there = level.getBlockState(at);
        Block light = ModBlocks.WISH_LIGHT.get();
        if (there.isAir() || there.is(light)) {
            if (!there.is(light)) {
                level.setBlock(at, light.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            if (!level.getBlockTicks().hasScheduledTick(at, light)) {
                level.scheduleTick(at, light, LIGHT_LASTS);
            }
        }
    }

    // Harm

    @SubscribeEvent
    public void onInvulnerable(EntityInvulnerabilityCheckEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && has(event.getEntity(), Wish.DRAGONHIDE)
                || event.getSource().is(DamageTypeTags.IS_FREEZING) && has(event.getEntity(), Wish.FROSTBORN)) {
            event.setInvulnerable(true);
        }
    }

    @SubscribeEvent
    public void onDamage(LivingDamageEvent.Pre event) {
        if (has(event.getEntity(), Wish.IRON_WILL) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setNewDamage(event.getNewDamage() * 0.9F);
        }
    }

    @SubscribeEvent
    public void onBreathe(LivingBreatheEvent event) {
        if (!event.canBreathe() && has(event.getEntity(), Wish.GILLS)) {
            event.setCanBreathe(true);
        }
    }

    @SubscribeEvent
    public void onEffect(MobEffectEvent.Applicable event) {
        Holder<MobEffect> effect = event.getEffectInstance().getEffect();
        LivingEntity entity = event.getEntity();
        if (effect.equals(MobEffects.POISON) && has(entity, Wish.VENOMBLOOD) || effect.equals(MobEffects.WITHER) && has(entity, Wish.WITHERPROOF)
                || effect.equals(MobEffects.DIG_SLOWDOWN) && has(entity, Wish.TIDEWARD)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    @SubscribeEvent
    public void onArmorWear(ArmorHurtEvent event) {
        if (has(event.getEntity(), Wish.WYRMSCALE)) {
            for (EquipmentSlot slot : event.getArmorMap().keySet()) {
                float wear = event.getNewDamage(slot) * 0.75F;
                // Durability only goes in whole points, so the rest is a matter of luck.
                int whole = (int) wear;
                event.setNewDamage(slot, whole + (event.getEntity().getRandom().nextFloat() < wear - whole ? 1 : 0));
            }
        }
    }

    // Mobs

    @SubscribeEvent
    public void onStare(EnderManAngerEvent event) {
        if (has(event.getPlayer(), Wish.ENDERKIN)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Creeper && event.getNewAboutToBeSetTarget() != null && has(event.getNewAboutToBeSetTarget(), Wish.CREEPERS_RESPECT)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onTame(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof Animal animal) || !has(player, Wish.BEASTMASTER)) {
            return;
        }
        ItemStack food = event.getItemStack();
        boolean tamed = false;
        if (animal instanceof TamableAnimal pet && !pet.isTame() && (pet.isFood(food) || food.is(Items.BONE) || pet instanceof Parrot && food.is(ItemTags.PARROT_FOOD))) {
            pet.tame(player);
            pet.setOrderedToSit(true);
            pet.setTarget(null);
            food.consume(1, player);
            tamed = true;
        } else if (animal instanceof AbstractHorse horse && !horse.isTamed() && !horse.isBaby() && food.isEmpty() && !player.isSecondaryUseActive()) {
            tamed = horse.tameWithName(player);
        }
        if (tamed) {
            // The hearts of a pet that has just been tamed.
            animal.level().broadcastEntityEvent(animal, (byte) 7);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    // Work

    @SubscribeEvent
    public void onExperience(PlayerXpEvent.XpChange event) {
        if (event.getAmount() > 0 && has(event.getEntity(), Wish.SCHOLAR)) {
            float more = event.getAmount() * 0.25F;
            int whole = (int) more;
            event.setAmount(event.getAmount() + whole + (event.getEntity().getRandom().nextFloat() < more - whole ? 1 : 0));
        }
    }

    @SubscribeEvent
    public void onAnvil(AnvilRepairEvent event) {
        if (has(event.getEntity(), Wish.SMITHS_BLESSING)) {
            event.setBreakChance(0);
        }
    }

    // Deep pockets

    private static void savePockets(ServerPlayer player, SimpleContainer pockets) {
        CompoundTag data = data(player);
        ListTag list = new ListTag();
        for (int i = 0; i < pockets.getContainerSize(); i++) {
            if (!pockets.getItem(i).isEmpty()) {
                CompoundTag one = new CompoundTag();
                one.putByte("Slot", (byte) i);
                one.put("Item", Nbt.save(pockets.getItem(i), player.registryAccess()));
                list.add(one);
            }
        }
        data.put(POCKETS, list);
        save(player, data);
    }

    private static final class Pockets extends SimpleContainer {
        private final ServerPlayer owner;

        Pockets(ServerPlayer owner) {
            super(POCKET_SLOTS);
            this.owner = owner;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            savePockets(owner, this);
        }

        @Override
        public boolean stillValid(@NotNull Player player) {
            return player == owner && has(owner, Wish.DEEP_POCKETS);
        }
    }

    public static void openPockets(ServerPlayer player) {
        if (!has(player, Wish.DEEP_POCKETS) || player.isSpectator()) {
            return;
        }
        Pockets pockets = new Pockets(player);
        ListTag list = data(player).getList(POCKETS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag one = list.getCompound(i);
            int slot = one.getByte("Slot");
            if (slot >= 0 && slot < POCKET_SLOTS) {
                pockets.getItems().set(slot, Nbt.item(one.getCompound("Item"), player.registryAccess()));
            }
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new ChestMenu(MenuType.GENERIC_9x1, id, inventory, pockets, 1), Component.translatable("container.codex_spellbrew.deep_pockets")));
    }

    /** They drop like everything else someone carries. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        ListTag list = data(player).getList(POCKETS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack stack = Nbt.item(list.getCompound(i).getCompound("Item"), player.registryAccess());
            if (!stack.isEmpty()) {
                event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
            }
        }
        if (!list.isEmpty()) {
            savePockets(player, new SimpleContainer(POCKET_SLOTS));
        }
    }
}
