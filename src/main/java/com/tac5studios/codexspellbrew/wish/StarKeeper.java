package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.compat.WorldEdge;
import com.tac5studios.codexspellbrew.config.WishSettings;
import com.tac5studios.codexspellbrew.effect.SpellVisuals;
import com.tac5studios.codexspellbrew.network.SeekerBearing;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

/** Lays the hidden stars out as players come near, watches the carried ones and turns the seeker's needle. */
@SuppressWarnings("resource") // levels are the game's to close
public final class StarKeeper {
    private static final int EVERY = 20;
    private static final int NEEDLE_EVERY = 5;
    private static final int LOOKS = 90;
    /** Stars feel each other this far away. */
    static final double FEELS = 24;
    private static final double CLOSEST = 5;
    private static final double FARTHEST = 2000;

    /** The stars lying in loaded chunks right now. */
    private static final Map<Integer, StarEntity> LYING = new HashMap<>();

    public static void forget() {
        LYING.clear();
        Summoning.forget();
    }

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel here && here.dimension() == Level.OVERWORLD) {
            Summoning.tick(here);
        }
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD || level.getGameTime() % EVERY != 0 || !WishSettings.stars) {
            return;
        }
        StarHoard hoard = StarHoard.of(level.getServer());
        // Nobody holds them up there any more, as after a restart.
        if (!hoard.scattered() || hoard.inSky() && !Summoning.active()) {
            hoard.scatterAll(level);
        }
        WorldEdge edge = WishSettings.withinBorder ? WorldEdge.of(level).orElse(null) : null;
        for (int number = 1; number <= StarHoard.STARS; number++) {
            StarHoard.Star star = hoard.star(number);
            boolean outside = star.hidden && edge != null && !edge.holds(star.x, star.z);
            if (!hoard.inSky() && (outside || hoard.forgotten(number))) {
                hoard.scatter(level, number);
            }
            if (star.hidden && StarHoard.isNear(level, star)) {
                lay(level, hoard, star, number);
            }
        }
    }

    private static void lay(ServerLevel level, StarHoard hoard, StarHoard.Star star, int number) {
        StarEntity lying = LYING.get(number);
        if (lying != null && !lying.isRemoved() && lying.level() == level) {
            return;
        }
        if (star.spot == null || isTaken(level, star.spot)) {
            BlockPos spot = findSpot(level, star.x, star.z);
            if (spot == null) {
                // Nothing but water here after all.
                hoard.scatter(level, number);
                return;
            }
            hoard.settled(number, spot);
        }
        BlockPos spot = star.spot;
        if (spot != null && level.isPositionEntityTicking(spot)) {
            StarEntity entity = new StarEntity(level, number, hoard.stamp(number));
            entity.setPos(Vec3.atBottomCenterOf(spot).add(0, 0.15, 0));
            level.addFreshEntity(entity);
            LYING.put(number, entity);
        }
    }

    private static boolean isTaken(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.getFluidState().isEmpty() || !state.getCollisionShape(level, pos).isEmpty() || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** On the surface, but never in plain sight if it can be helped: under leaves, in tall plants or on a ledge. */
    private static BlockPos findSpot(ServerLevel level, int x, int z) {
        RandomSource random = level.random;
        BlockPos best = null;
        int bestHidden = -1;
        int west = x & ~15;
        int north = z & ~15;
        for (int i = 0; i < LOOKS; i++) {
            // Two blocks in, so the neighbours are loaded too.
            int px = west + 2 + random.nextInt(12);
            int pz = north + 2 + random.nextInt(12);
            BlockPos pos = new BlockPos(px, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px, pz), pz);
            if (isTaken(level, pos) || level.getBlockState(pos.below()).is(BlockTags.LOGS)) {
                continue;
            }
            int hidden = random.nextInt(2);
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, px, pz) > pos.getY() + 1) {
                hidden += 4;
            }
            BlockState inside = level.getBlockState(pos);
            if (!inside.isAir()) {
                hidden += level.getBlockState(pos.above()).is(inside.getBlock()) ? 4 : 2;
            }
            boolean drop = false;
            boolean wall = false;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int rise = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, px + side.getStepX() * 2, pz + side.getStepZ() * 2) - pos.getY();
                drop |= rise <= -4;
                wall |= rise >= 3;
            }
            hidden += drop && wall ? 5 : drop || wall ? 2 : 0;
            if (hidden > bestHidden) {
                bestHidden = hidden;
                best = pos;
            }
        }
        return best;
    }

    /** The one real item of a star that has just been found. */
    static ItemStack item(StarHoard hoard, int number) {
        ItemStack star = new ItemStack(ModItems.CELESTIAL_STARS.get(number).get());
        star.set(ModComponents.STAR_STAMP.get(), hoard.stamp(number));
        return star;
    }

    static void take(ServerPlayer player, StarEntity entity) {
        ServerLevel level = player.serverLevel();
        StarHoard hoard = StarHoard.of(level.getServer());
        int number = entity.number();
        entity.discard();
        LYING.remove(number);
        if (!hoard.star(number).hidden || hoard.stamp(number) != entity.stamp()) {
            return;
        }
        hoard.taken(number);
        ItemHandlerHelper.giveItemToPlayer(player, item(hoard, number));
        int color = StarItem.color(number);
        Vec3 at = entity.position().add(0, 0.2, 0);
        level.playSound(null, at.x, at.y, at.z, ModSounds.STAR_TAKE.get(), SoundSource.PLAYERS, 1, 0.9F + number * 0.03F);
        SpellVisuals.pulse(level, at, 1.6, 12, color);
        SpellVisuals.runes(level, at, 0x6FE8F2, number * 2, 0.1);
        player.displayClientMessage(Component.translatable("message.codex_spellbrew.star_taken", count(player), StarHoard.STARS).withStyle(ChatFormatting.AQUA), true);
    }

    /** A carried star leaves the world for good: it hides again somewhere else. */
    static void lost(ServerLevel level, int number, int stamp) {
        ServerLevel overworld = level.getServer().overworld();
        StarHoard hoard = StarHoard.of(level.getServer());
        if (hoard.isReal(number, stamp)) {
            hoard.scatter(overworld, number);
        }
    }

    static boolean carries(Player player, int number) {
        return (numbers(player) & 1 << number) != 0;
    }

    static int count(Player player) {
        return Integer.bitCount(numbers(player));
    }

    private static int numbers(Player player) {
        int bits = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).getItem() instanceof StarItem star) {
                bits |= 1 << star.number();
            }
        }
        return bits;
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % EVERY == 0) {
            checkCarried(player);
        }
        if (player.tickCount % NEEDLE_EVERY == 0 && (player.getMainHandItem().is(ModItems.STAR_SEEKER.get()) || player.getOffhandItem().is(ModItems.STAR_SEEKER.get()))) {
            point(player);
        }
    }

    /** Only the seven real stars stay in a pocket, each of them once. */
    private static void checkCarried(ServerPlayer player) {
        StarHoard hoard = StarHoard.of(player.server);
        int seen = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!(stack.getItem() instanceof StarItem star)) {
                continue;
            }
            int number = star.number();
            if (!hoard.isReal(number, stack.getOrDefault(ModComponents.STAR_STAMP.get(), -1)) || (seen & 1 << number) != 0) {
                player.getInventory().setItem(i, ItemStack.EMPTY);
                player.displayClientMessage(Component.translatable("message.codex_spellbrew.star_faded").withStyle(ChatFormatting.GRAY), true);
                continue;
            }
            seen |= 1 << number;
            hoard.carried(number);
        }
        int mine = Integer.bitCount(seen);
        if (mine > 0 && player.tickCount % (EVERY * 3) == 0) {
            int near = mine - 1 + lyingNear(player);
            if (near > 0) {
                hum(player.serverLevel(), player.position(), near);
            }
        }
    }

    private static int lyingNear(ServerPlayer player) {
        return (int) LYING.values().stream().filter(star -> !star.isRemoved() && star.level() == player.level() && star.distanceToSqr(player) < FEELS * FEELS).count();
    }

    /** Louder and higher the more of them are together. */
    static void hum(ServerLevel level, Vec3 at, int near) {
        level.playSound(null, at.x, at.y, at.z, ModSounds.STAR_HUM.get(), SoundSource.AMBIENT, 0.25F + near * 0.12F, 0.9F + near * 0.05F);
    }

    /** How many other stars a lying one feels, carried ones included. */
    static int feels(StarEntity star) {
        int near = 0;
        for (StarEntity other : LYING.values()) {
            near += other != star && !other.isRemoved() && other.level() == star.level() && other.distanceToSqr(star) < FEELS * FEELS ? 1 : 0;
        }
        for (Player player : star.level().players()) {
            near += player.distanceToSqr(star) < FEELS * FEELS ? count(player) : 0;
        }
        return Math.min(near, StarHoard.STARS - 1);
    }

    private static void point(ServerPlayer player) {
        double best = Double.MAX_VALUE;
        double bestX = 0;
        double bestZ = 0;
        if (player.level().dimension() == Level.OVERWORLD && WishSettings.stars) {
            StarHoard hoard = StarHoard.of(player.server);
            for (int number = 1; number <= StarHoard.STARS; number++) {
                StarHoard.Star star = hoard.star(number);
                if (!star.hidden) {
                    continue;
                }
                double x = (star.spot == null ? star.x : star.spot.getX()) + 0.5 - player.getX();
                double z = (star.spot == null ? star.z : star.spot.getZ()) + 0.5 - player.getZ();
                if (x * x + z * z < best) {
                    best = x * x + z * z;
                    bestX = x;
                    bestZ = z;
                }
            }
            if (WishSettings.findsCarried) {
                for (Player other : player.level().players()) {
                    double far = other.distanceToSqr(player);
                    if (other != player && far < best && count(other) > 0) {
                        best = far;
                        bestX = other.getX() - player.getX();
                        bestZ = other.getZ() - player.getZ();
                    }
                }
            }
        }
        if (best == Double.MAX_VALUE) {
            PacketDistributor.sendToPlayer(player, new SeekerBearing(0, -1));
            return;
        }
        double close = 1 - Mth.clamp(Math.log(Math.max(CLOSEST, Math.sqrt(best)) / CLOSEST) / Math.log(FARTHEST / CLOSEST), 0, 1);
        // Only the direction goes out, never the place.
        PacketDistributor.sendToPlayer(player, new SeekerBearing((float) Math.toDegrees(Math.atan2(-bestX, bestZ)), (float) close));
    }
}
