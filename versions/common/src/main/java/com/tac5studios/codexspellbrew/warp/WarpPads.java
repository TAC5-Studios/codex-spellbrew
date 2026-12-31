package com.tac5studios.codexspellbrew.warp;

import java.util.Set;
import com.tac5studios.codexspellbrew.config.TowerSettings;
import com.tac5studios.codexspellbrew.effect.SpellVisuals;
import com.tac5studios.codexspellbrew.network.PadList;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Every warp pad reaches the others around it that the same player placed. */
@SuppressWarnings("resource") // levels are the game's to close
public final class WarpPads {
    private static final int AQUA = 0x6FE8F2;
    private static final int VIOLET = 0xB56AFF;
    /** Only walking across a pad doesn't open it. */
    private static final int STAND_TICKS = 6;
    private static final int LONGEST_NAME = 32;
    private static final double THICKNESS = 0.125;

    private static final class Stand {
        private BlockPos pad = BlockPos.ZERO;
        private long last;
        private int ticks;
    }

    private static final Map<Player, Stand> STANDING = new WeakHashMap<>();

    /** A pad is too thin for the game's own stepping check, which looks at the block below it. */
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.onGround() && !player.isSpectator() && !player.isPassenger()
                && player.level().getBlockState(player.blockPosition()).getBlock() instanceof WarpPadBlock) {
            standing(player, player.blockPosition());
        }
    }

    private static void standing(ServerPlayer player, BlockPos pos) {
        Stand stand = STANDING.computeIfAbsent(player, p -> new Stand());
        long now = player.level().getGameTime();
        if (!stand.pad.equals(pos) || now - stand.last > 2) {
            stand.pad = pos.immutable();
            stand.ticks = 0;
        }
        stand.last = now;
        if (!player.isShiftKeyDown() && ++stand.ticks == STAND_TICKS) {
            open(player, pos);
        }
    }

    static void open(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (!(level.getBlockEntity(pos) instanceof WarpPadBlockEntity here)) {
            return;
        }
        List<PadList.Pad> others = new ArrayList<>();
        for (WarpPadBlockEntity pad : around(level, here)) {
            others.add(new PadList.Pad(pad.getBlockPos(), pad.name()));
        }
        others.sort(Comparator.comparingInt((PadList.Pad pad) -> -pad.pos().getY()).thenComparingDouble(pad -> pad.pos().distSqr(pos)));
        PacketDistributor.sendToPlayer(player, new PadList(pos, here.name(), mayRename(player, pos), others));
        level.playSound(null, pos, ModSounds.WARP_OPEN.get(), SoundSource.BLOCKS, 0.6F, 1);
    }

    private static boolean mayRename(ServerPlayer player, BlockPos pos) {
        return player.mayBuild() && player.level().mayInteract(player, pos)
                && player.level().getBlockEntity(pos) instanceof WarpPadBlockEntity pad && pad.ownedBy(player.getUUID());
    }

    static List<WarpPadBlockEntity> around(ServerLevel level, WarpPadBlockEntity here) {
        BlockPos pos = here.getBlockPos();
        int range = TowerSettings.padRange;
        List<WarpPadBlockEntity> out = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(pos.getX() - range); x <= SectionPos.blockToSectionCoord(pos.getX() + range); x++) {
            for (int z = SectionPos.blockToSectionCoord(pos.getZ() - range); z <= SectionPos.blockToSectionCoord(pos.getZ() + range); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity block : chunk.getBlockEntities().values()) {
                    if (block instanceof WarpPadBlockEntity pad && !pad.isRemoved() && !pad.getBlockPos().equals(pos) && pad.linkedTo(here)
                            && pad.getBlockPos().closerThan(pos, range + 0.5)) {
                        out.add(pad);
                    }
                }
            }
        }
        return out;
    }

    private static boolean on(ServerPlayer player, BlockPos pos) {
        return player.isAlive() && !player.isSpectator() && player.level().getBlockEntity(pos) instanceof WarpPadBlockEntity && Vec3.atBottomCenterOf(pos).distanceToSqr(player.position()) < 36;
    }

    /** What the player picked; none of it is trusted. */
    public static void warp(ServerPlayer player, BlockPos from, BlockPos to) {
        ServerLevel level = player.serverLevel();
        if (!on(player, from) || !to.closerThan(from, TowerSettings.padRange + 0.5) || !level.isLoaded(to) || !(level.getBlockEntity(to) instanceof WarpPadBlockEntity pad)
                || !(level.getBlockEntity(from) instanceof WarpPadBlockEntity here) || !pad.linkedTo(here)) {
            return;
        }
        Vec3 there = Vec3.atBottomCenterOf(to).add(0, THICKNESS, 0);
        if (!level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(there).deflate(0.01))) {
            player.displayClientMessage(Component.translatable("message.codex_spellbrew.pad_blocked", pad.name()).withStyle(ChatFormatting.RED), true);
            return;
        }
        player.stopRiding();
        depart(level, player.position());
        // Arriving isn't stepping on: the list stays closed until the player steps off and on again.
        Stand stand = STANDING.computeIfAbsent(player, p -> new Stand());
        stand.pad = to.immutable();
        stand.ticks = STAND_TICKS;
        stand.last = level.getGameTime();
        player.teleportTo(level, there.x, there.y, there.z, Set.of(), player.getYRot(), player.getXRot(), false);
        player.resetFallDistance();
        depart(level, there);
    }

    private static void depart(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, ModSounds.WARP.get(), SoundSource.PLAYERS, 0.9F, 0.96F + level.random.nextFloat() * 0.08F);
        SpellVisuals.pulse(level, at, 1.8, 10, AQUA);
        SpellVisuals.ringOfRunes(level, at.add(0, 0.4, 0), 0.7, AQUA, 6, 6, 0);
        SpellVisuals.ringOfRunes(level, at.add(0, 1.2, 0), 0.7, VIOLET, 6, 6, 0.5);
        SpellVisuals.runes(level, at.add(0, 0.9, 0), AQUA, 10, 0.12);
    }

    public static void rename(ServerPlayer player, BlockPos pos, String name) {
        if (on(player, pos) && mayRename(player, pos) && player.level().getBlockEntity(pos) instanceof WarpPadBlockEntity pad) {
            String clean = StringUtil.filterText(name).strip();
            pad.rename(clean.length() > LONGEST_NAME ? clean.substring(0, LONGEST_NAME) : clean);
        }
    }

    private WarpPads() {
    }
}
