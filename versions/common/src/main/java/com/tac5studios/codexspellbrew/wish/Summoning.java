package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.effect.Milestones;
import com.tac5studios.codexspellbrew.config.WishSettings;
import com.tac5studios.codexspellbrew.network.DragonInSky;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Calling Aurelios: the seven stars rise from the caller's pockets, he takes shape, stays until he is told farewell and leaves with them. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Summoning {
    /** Ticks after the call at which he starts to take shape and opens his eyes. */
    public static final int FORM = 130;
    public static final int WAKE = 236;
    /** How long he then flies round the caller before he comes to rest. */
    public static final int FLIGHT = 320;
    /** Ticks after he starts to leave at which the stars shoot off, and when it is all over. */
    public static final int SCATTER = 58;
    public static final int GONE = 130;
    /** When he has come to rest and speaks. */
    public static final int RESTS = WAKE + FLIGHT + 25;
    private static final int LINGERS = 100;
    private static final int REMINDS_EVERY = 100;
    private static final int TELL_EVERY = 40;
    private static final int BREATHES_EVERY = 130;
    /** Sounds carry 16 blocks for each step of volume. */
    private static final float LOUD = 6;

    @Nullable
    private static Summoning now;

    private final UUID caller;
    private final Vec3 at;
    private final float yaw;
    private int age;
    /** Ticks since he started to leave, -1 while he stays. */
    private int leaving = -1;
    private boolean asked;
    /** When he goes, once he was told farewell. */
    private int until = Integer.MAX_VALUE;
    /** Ticks the caller has been gone, or there but doing nothing. */
    private int alone;
    /** What the caller last did, to tell whether they did anything since. */
    private long acted;
    private float turned;
    private float looked;
    private Vec3 stood = Vec3.ZERO;
    private boolean spoke;

    private Summoning(UUID caller, Vec3 at, float yaw) {
        this.caller = caller;
        this.at = at;
        this.yaw = yaw;
    }

    static boolean active() {
        return now != null;
    }

    static void forget() {
        WishTalk.forget();
        now = null;
    }

    static void call(ServerPlayer player) {
        if (!WishSettings.stars || !WishSettings.summoning) {
            return;
        }
        ServerLevel level = player.serverLevel();
        String why = level.dimension() != Level.OVERWORLD ? "stars_far"
                : now != null ? "stars_busy"
                : StarKeeper.count(player) < StarHoard.STARS ? "stars_missing"
                : !level.canSeeSky(BlockPos.containing(player.getEyePosition())) ? "stars_sky" : null;
        if (why != null) {
            player.displayClientMessage(Component.translatable("message.codex_spellbrew." + why).withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC), true);
            return;
        }
        StarHoard hoard = StarHoard.of(level.getServer());
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof StarItem) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        hoard.rise();
        Milestones.reach(player, Milestones.AURELIOS);
        now = new Summoning(player.getUUID(), player.position(), player.getYRot());
        now.tell(level);
        now.sound(level, ModSounds.AURELIOS_RISE.get(), 0);
    }

    static void tick(ServerLevel level) {
        if (now != null) {
            now.next(level);
        }
    }

    private void next(ServerLevel level) {
        age++;
        if (leaving < 0) {
            if (age == FORM) {
                sound(level, ModSounds.AURELIOS_FORM.get(), 18);
            } else if (age == WAKE) {
                sound(level, ModSounds.AURELIOS_VOICE.get(), 14);
                name(level);
            } else if (age == WAKE + 30) {
                sound(level, ModSounds.AURELIOS_FLIGHT.get(), 16);
            } else if (age > WAKE && (age - WAKE) % BREATHES_EVERY == 20 && age > WAKE + FLIGHT) {
                sound(level, ModSounds.AURELIOS_PRESENCE.get(), 14);
            }
            talk(level);
            alone = age < RESTS || near(level) ? 0 : alone + 1;
            if (age >= until || alone >= WishSettings.stays * 20) {
                leaving = 0;
                WishTalk.close(caller, level.getServer().getPlayerList().getPlayer(caller));
                tell(level);
                sound(level, ModSounds.AURELIOS_LEAVE.get(), 16);
            }
        } else {
            leaving++;
            if (leaving == SCATTER) {
                sound(level, ModSounds.AURELIOS_SCATTER.get(), 20);
            } else if (leaving >= GONE) {
                StarHoard.of(level.getServer()).scatterAll(level);
                now = null;
                return;
            }
        }
        // Again and again, for whoever comes near later.
        if (age % TELL_EVERY == 0) {
            tell(level);
        }
    }

    /** Whether the caller is around and awake. As long as they are, he only goes when they tell him to. */
    private boolean near(ServerLevel level) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(caller);
        return player != null && player.isAlive() && player.level() == level && player.position().distanceTo(at) <= WishSettings.seenFrom && awake(player);
    }

    /** Whether the player did anything since the last tick: used something, looked around, walked or touched his menu. */
    private boolean awake(ServerPlayer player) {
        Vec3 stands = player.position();
        // Water, minecarts and the like move people who aren't there.
        boolean walked = player.onGround() && !player.isInWater() && !player.isPassenger() && stands.subtract(stood).horizontalDistanceSqr() > 1.0E-4;
        boolean awake = spoke || walked || player.getLastActionTime() != acted || player.getYRot() != turned || player.getXRot() != looked;
        spoke = false;
        acted = player.getLastActionTime();
        turned = player.getYRot();
        looked = player.getXRot();
        stood = stands;
        return awake;
    }

    /** The caller did something in his menu, which the server can't see for itself. */
    static void here(ServerPlayer player) {
        if (now != null && now.caller.equals(player.getUUID())) {
            now.spoke = true;
        }
    }

    /** Once he rests he speaks to whoever called him, and only to them. */
    private void talk(ServerLevel level) {
        if (age < RESTS || until < Integer.MAX_VALUE || !(level.getServer().getPlayerList().getPlayer(caller) instanceof ServerPlayer player) || player.level() != level) {
            return;
        }
        if (age == RESTS || !asked) {
            asked = true;
            WishTalk.open(player, WishTalk.pick(player));
        } else if (age % REMINDS_EVERY == 0) {
            WishTalk.remind(player);
        }
    }

    /** The caller said farewell: a last moment, then he goes. */
    static void done(ServerPlayer player) {
        if (now != null && now.caller.equals(player.getUUID()) && now.until == Integer.MAX_VALUE) {
            now.until = now.age + LINGERS;
        }
    }

    private void tell(ServerLevel level) {
        PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, WishSettings.seenFrom, new DragonInSky(at, yaw, age, leaving, WishSettings.seenFrom));
    }

    private void sound(ServerLevel level, SoundEvent what, double up) {
        level.playSound(null, at.x, at.y + up, at.z, what, SoundSource.NEUTRAL, LOUD, 1);
    }

    private void name(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < 96 * 96) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 70, 30));
                player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("title.codex_spellbrew.aurelios.sub").withStyle(s -> s.withColor(0x8FE9FF))));
                player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("title.codex_spellbrew.aurelios").withStyle(s -> s.withColor(0xC9D6FF))));
            }
        }
    }
}
