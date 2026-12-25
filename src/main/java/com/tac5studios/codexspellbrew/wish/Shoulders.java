package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.network.ShoulderPets;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Dragonlings on a player's shoulders. They stay there until they are set down, whatever happens. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Shoulders {
    private static final String LEFT = "codex_spellbrew.left_shoulder";
    private static final String RIGHT = "codex_spellbrew.right_shoulder";
    private static final int PURRS_EVERY = 900;

    /** Who carries whom, as this client was told. */
    private static final Map<UUID, ShoulderPets> CLIENT = new ConcurrentHashMap<>();

    public static void learn(ShoulderPets news) {
        CLIENT.put(news.player(), news);
    }

    /** The dragon on one shoulder, or null. */
    @Nullable
    public static Dragon on(Player player, boolean left) {
        if (player.level().isClientSide()) {
            ShoulderPets known = CLIENT.get(player.getUUID());
            int dragon = known == null ? -1 : left ? known.left() : known.right();
            return dragon < 0 ? null : Dragon.byNumber(dragon);
        }
        String key = left ? LEFT : RIGHT;
        return data(player).contains(key, Tag.TAG_COMPOUND) ? Dragonling.dragonIn(data(player).getCompound(key)) : null;
    }

    public static boolean any(Player player) {
        return on(player, true) != null || on(player, false) != null;
    }

    private static CompoundTag data(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void write(ServerPlayer player, String key, @Nullable CompoundTag pet) {
        CompoundTag data = data(player);
        if (pet == null) {
            data.remove(key);
        } else {
            data.put(key, pet);
        }
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, news(player));
    }

    /** Whether there was room for it. */
    static boolean climb(ServerPlayer player, Dragonling small) {
        boolean left = on(player, true) == null && player.getShoulderEntityLeft().isEmpty();
        if (!left && (on(player, false) != null || !player.getShoulderEntityRight().isEmpty())) {
            return false;
        }
        CompoundTag pet = new CompoundTag();
        small.setOrderedToSit(false);
        small.saveWithoutId(pet);
        small.discard();
        write(player, left ? LEFT : RIGHT, pet);
        return true;
    }

    /** The one that climbed up last comes down first. */
    public static void setDown(ServerPlayer player, @Nullable Vec3 at) {
        String key = on(player, false) != null ? RIGHT : on(player, true) != null ? LEFT : null;
        if (key == null || player.isSpectator()) {
            return;
        }
        Vec3 to = at != null ? at : player.position().add(player.getViewVector(1).multiply(0.9, 0, 0.9));
        if (Dragonling.wake(player, data(player).getCompound(key), to)) {
            write(player, key, null);
            player.level().playSound(null, player.blockPosition(), ModSounds.DRAGONLING_CHIRP.get(), SoundSource.NEUTRAL, 0.7F, 1);
        }
    }

    private static ShoulderPets news(Player player) {
        Dragon left = on(player, true);
        Dragon right = on(player, false);
        return new ShoulderPets(player.getUUID(), left == null ? -1 : left.ordinal(), right == null ? -1 : right.ordinal());
    }

    @SubscribeEvent
    public void onSeen(PlayerEvent.StartTracking event) {
        Entity seen = event.getTarget();
        if (event.getEntity() instanceof ServerPlayer viewer && seen instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(viewer, news(player));
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, news(player));
        }
    }

    /** Sneaking and using an empty hand on the ground sets one down right there. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onGround(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !event.getItemStack().isEmpty() || event.getFace() != Direction.UP
                || event.getLevel().getBlockEntity(event.getPos()) != null || !any(player)) {
            return;
        }
        if (player instanceof ServerPlayer owner) {
            setDown(owner, Vec3.atBottomCenterOf(event.getPos().above()));
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
    }

    @SubscribeEvent
    public void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getRandom().nextInt(PURRS_EVERY) == 0 && any(player)) {
            player.level().playSound(null, player.blockPosition(), player.getRandom().nextBoolean() ? ModSounds.DRAGONLING_PURR.get() : ModSounds.DRAGONLING_CHIRP.get(), SoundSource.NEUTRAL, 0.35F,
                    0.95F + player.getRandom().nextFloat() * 0.15F);
        }
    }
}
