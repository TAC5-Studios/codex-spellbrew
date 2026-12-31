package com.tac5studios.codexspellbrew.wish;

import net.minecraft.server.level.ServerLevel;
import com.tac5studios.codexspellbrew.config.WishSettings;
import com.tac5studios.codexspellbrew.network.WingsWorn;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Dragon wings on someone's back, or on an armor stand's. They have a place of their own, so armor stays on. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Wings {
    private static final String KEY = "codex_spellbrew.wings";

    /** Who wears what, as this client was told. */
    private static final Map<UUID, Dragon> CLIENT = new ConcurrentHashMap<>();

    private static volatile boolean clientFlies = true;

    @Nullable
    public static Dragon on(Entity entity) {
        if (entity.level().isClientSide()) {
            return CLIENT.get(entity.getUUID());
        }
        CompoundTag data = data(entity);
        return data.contains(KEY, Tag.TAG_STRING) ? Dragon.byId(data.getString(KEY)) : null;
    }

    /** Whether wings on this back let it glide. */
    public static boolean carry(LivingEntity entity) {
        return (entity.level().isClientSide() ? clientFlies : WishSettings.wingsFly) && entity instanceof Player && on(entity) != null;
    }

    public static void learn(UUID wearer, @Nullable Dragon dragon, boolean fly) {
        clientFlies = fly;
        if (dragon == null) {
            CLIENT.remove(wearer);
        } else {
            CLIENT.put(wearer, dragon);
        }
    }

    /** What belongs to a player survives death. */
    private static CompoundTag data(Entity entity) {
        return entity instanceof Player ? entity.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG) : entity.getPersistentData();
    }

    /** Puts them on and gives back the pair that was there before. */
    static ItemStack swap(LivingEntity wearer, @Nullable Dragon dragon) {
        Dragon before = on(wearer);
        CompoundTag data = data(wearer);
        if (dragon == null) {
            data.remove(KEY);
        } else {
            data.putString(KEY, dragon.id());
        }
        if (wearer instanceof Player) {
            wearer.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(wearer, news(wearer));
        wearer.level().playSound(null, wearer.blockPosition(), ModSounds.WINGS_UNFOLD.get(), SoundSource.PLAYERS, 0.8F, dragon == null ? 0.85F : 1);
        return before == null ? ItemStack.EMPTY : new ItemStack(ModItems.DRAGON_WINGS.get(before).get());
    }

    public static void takeOff(ServerPlayer player) {
        if (on(player) != null && !player.isSpectator()) {
            ItemHandlerHelper.giveItemToPlayer(player, swap(player, null));
        }
    }

    private static WingsWorn news(Entity wearer) {
        Dragon dragon = on(wearer);
        return new WingsWorn(wearer.getUUID(), dragon == null ? -1 : dragon.ordinal(), WishSettings.wingsFly);
    }

    /** After the settings have changed. */
    public static void tellAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, news(player)));
    }

    @SubscribeEvent
    public void onSeen(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && (event.getTarget() instanceof ServerPlayer || event.getTarget() instanceof ArmorStand)) {
            PacketDistributor.sendToPlayer(viewer, news(event.getTarget()));
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, news(player));
        }
    }

    /** Wings in hand go onto the stand. Sneaking with an empty hand takes them off again. */
    @SubscribeEvent
    public void onStand(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getTarget() instanceof ArmorStand stand) || stand.isMarker() || event.getEntity().isSpectator()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        boolean gives = held.getItem() instanceof DragonWingsItem;
        boolean takes = held.isEmpty() && event.getHand() == InteractionHand.MAIN_HAND && player.isShiftKeyDown() && on(stand) != null;
        if (!gives && !takes) {
            return;
        }
        if (!player.level().isClientSide()) {
            Dragon dragon = held.getItem() instanceof DragonWingsItem wings ? wings.dragon() : null;
            ItemStack before = swap(stand, dragon);
            if (gives) {
                held.consume(1, player);
            }
            if (!before.isEmpty()) {
                ItemHandlerHelper.giveItemToPlayer(player, before);
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    @SubscribeEvent
    public void onGone(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof ArmorStand stand && !event.getLevel().isClientSide() && stand.getRemovalReason() == Entity.RemovalReason.KILLED && on(stand) != null) {
            ItemStack wings = new ItemStack(ModItems.DRAGON_WINGS.get(on(stand)).get());
            stand.getPersistentData().remove(KEY);
            stand.spawnAtLocation((ServerLevel) stand.level(), wings, 1);
        }
    }
}
