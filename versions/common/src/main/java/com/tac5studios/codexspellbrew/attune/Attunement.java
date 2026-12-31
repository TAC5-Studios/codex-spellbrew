package com.tac5studios.codexspellbrew.attune;

import com.tac5studios.codexspellbrew.config.Features;
import com.tac5studios.codexspellbrew.command.Permissions;
import com.tac5studios.codexspellbrew.effect.SpellVisuals;
import com.tac5studios.codexspellbrew.network.Vision;
import com.tac5studios.codexspellbrew.registry.ModBlocks;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;
import java.util.UUID;

/** The Arcane Table, Anvil and Cauldron answer only to whoever placed them. A tower's belong to its Magus. */
@SuppressWarnings("resource") // levels are the game's to close
public final class Attunement {
    private static final int AQUA = 0x6FE8F2;
    private static final int VIOLET = 0xB56AFF;
    private static final int GOLD = 0xFFC45A;
    private static final int BIND_TICKS = 72;
    /** The flash of the binding, when the block takes in the last of the light. */
    private static final int WAKE_TICKS = 54;
    private static final double PUSH = 1.05;
    private static final double LIFT = 0.38;

    /** False from the moment a player places it until the binding is done: its runes are dark that long. */
    public static final BooleanProperty AWAKE = BooleanProperty.create("awake");

    public static boolean placedAwake(BlockPlaceContext context) {
        return !Features.attunement || context.getPlayer() == null || context.getPlayer() instanceof FakePlayer;
    }

    /** The state with its runes lit, once it is time. Until then it asks to be called again. */
    public static BlockState wake(BlockState state, ServerLevel level, BlockPos pos) {
        if (state.getValue(AWAKE)) {
            return state;
        }
        long left = level.getBlockEntity(pos) instanceof AttunedBlockEntity block ? block.wakesAt() - level.getGameTime() : 0;
        if (left <= 0) {
            return state.setValue(AWAKE, true);
        }
        level.scheduleTick(pos, state.getBlock(), (int) Math.min(left, BIND_TICKS));
        return state;
    }

    private static boolean repels(BlockGetter level, BlockPos pos, Player player) {
        return Features.attunement && level.getBlockEntity(pos) instanceof AttunedBlockEntity block && block.owner() instanceof UUID owner && !owner.equals(player.getUUID());
    }

    /** Staff can still take one away in creative mode. */
    private static boolean overrules(ServerPlayer player) {
        return player.isCreative() && Permissions.has(player, Permissions.UNATTUNE);
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        // A machine that places blocks has no one to attune to.
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && event.getLevel().getBlockEntity(event.getPos()) instanceof AttunedBlockEntity block) {
            block.attune(player.getUUID());
            if (Features.attunement) {
                block.wakeAt(player.level().getGameTime() + WAKE_TICKS);
                player.level().scheduleTick(event.getPos(), event.getPlacedBlock().getBlock(), WAKE_TICKS);
                bind(player, event.getPos());
            }
        }
    }

    @SubscribeEvent
    public void onStrike(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && event.getEntity() instanceof ServerPlayer player
                && repels(event.getLevel(), event.getPos(), player) && !overrules(player)) {
            event.setCanceled(true);
            repel(player, event.getPos());
        }
    }

    /** On both sides, so the block shows no cracks. */
    @SubscribeEvent
    public void onDig(PlayerEvent.BreakSpeed event) {
        event.getPosition().ifPresent(pos -> {
            if (repels(event.getEntity().level(), pos, event.getEntity())) {
                event.setCanceled(true);
            }
        });
    }

    /** Whatever got past the first strike, like mods that break several blocks at once. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onBreak(BlockEvent.BreakEvent event) {
        if (repels(event.getLevel(), event.getPos(), event.getPlayer()) && !(event.getPlayer() instanceof ServerPlayer player && overrules(player))) {
            event.setCanceled(true);
        }
    }

    /** The scene that shows whose block it is now. It already is: breaking off the scene changes nothing. */
    private static void bind(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        int color = state.is(ModBlocks.ARCANE_TABLE.get()) ? AQUA : state.is(ModBlocks.ARCANE_ANVIL.get()) ? VIOLET : GOLD;
        Vision.at(level, Vision.Kind.ATTUNE, Vec3.atBottomCenterOf(pos), new Vec3(color, 0, 0), BIND_TICKS, List.of(player.getId()));
        level.playSound(null, pos, ModSounds.ATTUNE.get(), SoundSource.BLOCKS, 1, 1);
        player.displayClientMessage(Component.translatable("message.codex_spellbrew.attuned", state.getBlock().getName()).withStyle(ChatFormatting.AQUA), true);
    }

    private static void repel(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = Vec3.atCenterOf(pos);
        Vec3 away = player.position().subtract(middle).multiply(1, 0, 1);
        away = away.lengthSqr() < 0.01 ? player.getLookAngle().multiply(-1, 0, -1) : away;
        away = away.normalize();
        player.setDeltaMovement(away.x * PUSH, LIFT, away.z * PUSH);
        player.hurtMarked = true;
        Vec3 face = middle.add(away.scale(0.75));
        SpellVisuals.ringOfRunes(level, face, 0.55, AQUA, 6, 6, 0);
        SpellVisuals.runes(level, face, VIOLET, 9, 0.16);
        SpellVisuals.pulse(level, Vec3.atBottomCenterOf(pos), 2.6, 9, AQUA);
        SpellVisuals.stream(level, face, SpellVisuals.middle(player), AQUA, 12, 0.8);
        level.playSound(null, pos, ModSounds.MAGUS_REPEL.get(), SoundSource.BLOCKS, 1, 0.95F + level.random.nextFloat() * 0.1F);
        player.displayClientMessage(Component.translatable("message.codex_spellbrew.not_attuned", level.getBlockState(pos).getBlock().getName()).withStyle(ChatFormatting.AQUA), true);
    }
}
