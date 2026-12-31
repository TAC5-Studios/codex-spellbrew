package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.compat.Era;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.config.ShardSettings;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import com.tac5studios.codexspellbrew.network.GodTimer;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What all God enchants share: their cooldown, the key that calls them, and who counts as an enemy. */
@SuppressWarnings("resource") // levels are the game's to close
public final class GodSpells {
    /** The dragons' own damage: armor and resistance count, enchants on held weapons don't. */
    static final ResourceKey<DamageType> DRAGON = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "dragon"));
    private static final int GOD_LEVEL = 1;

    /** A God enchant the key can call, and the slot it has to be in. Jormungandr works from either hand. */
    public record Callable(String enchant, EquipmentSlot slot) {
    }

    public static final List<Callable> CALLABLE = List.of(
            new Callable("apophis", EquipmentSlot.HEAD),
            new Callable("tiamat", EquipmentSlot.CHEST),
            new Callable("fafnir", EquipmentSlot.LEGS),
            new Callable("quetzalcoatl", EquipmentSlot.FEET),
            new Callable("jormungandr", EquipmentSlot.MAINHAND),
            new Callable("jormungandr", EquipmentSlot.OFFHAND));

    private record Active(String enchant, long until) {
    }

    /** The God enchant each player has at work. */
    private static final Map<UUID, Active> ACTIVE = new HashMap<>();
    /** The ones that strike once still take a moment to play out. */
    private static final int STRIKE_TICKS = 70;

    /** The God enchants this player could call right now, ready or not. Works on both sides. */
    public static List<String> callable(Player player) {
        return CALLABLE.stream().filter(c -> GearEnchants.level(player.getItemBySlot(c.slot), c.enchant) >= GOD_LEVEL).map(Callable::enchant).distinct().toList();
    }

    public static void call(ServerPlayer player, String enchant) {
        if (!player.isAlive() || player.isSpectator() || !callable(player).contains(enchant) || !SpellNumbers.on(enchant) || !ready(player, enchant)) {
            return;
        }
        switch (enchant) {
            case "apophis" -> DragonArmor.apophis(player);
            case "tiamat" -> DragonArmor.tiamat(player);
            case "fafnir" -> DragonArmor.fafnir(player);
            case "quetzalcoatl" -> DragonArmor.quetzalcoatl(player);
            case "jormungandr" -> DragonArmor.jormungandr(player);
            default -> {
                return;
            }
        }
        start(player, enchant);
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    private static int activeTicks(String enchant) {
        return switch (enchant) {
            case "fafnir", "quetzalcoatl", "jormungandr", "apophis", "nidhoggr" -> SpellNumbers.ticks(enchant + ".seconds", 1);
            case "tiamat" -> DragonArmor.TIAMAT_TICKS;
            default -> STRIKE_TICKS;
        };
    }

    /** The other God enchant this player has at work, or null. Ouroboros never counts. */
    static String busyWith(LivingEntity caster, String wanted) {
        if (SpellNumbers.get("divine.one_at_a_time") == 0) {
            return null;
        }
        if (DragonWeapons.isCharging(caster)) {
            return wanted.equals("bahamut") ? null : "bahamut";
        }
        Active active = ACTIVE.get(caster.getUUID());
        return active == null || active.enchant.equals(wanted) || caster.level().getGameTime() >= active.until ? null : active.enchant;
    }

    static void clear() {
        ACTIVE.clear();
    }

    /** Says why above the hotbar when it isn't. */
    static boolean ready(ServerPlayer player, String enchant) {
        String busy = busyWith(player, enchant);
        if (busy != null) {
            player.displayClientMessage(Component.translatable("message.codex_spellbrew.god_busy", name(busy)).withStyle(ChatFormatting.AQUA), true);
            return false;
        }
        if (Cooldowns.ready(player, enchant)) {
            return true;
        }
        int left = Cooldowns.secondsLeft(player, enchant);
        player.displayClientMessage(Component.translatable("message.codex_spellbrew.god_wait", name(enchant), String.format("%d:%02d", left / 60, left % 60)).withStyle(ChatFormatting.AQUA), true);
        return false;
    }

    static void start(LivingEntity caster, String enchant) {
        double seconds = SpellNumbers.get("divine.cooldown") * 60;
        Cooldowns.start(caster, enchant, seconds);
        if (!enchant.equals("ouroboros")) {
            ACTIVE.put(caster.getUUID(), new Active(enchant, caster.level().getGameTime() + activeTicks(enchant)));
        }
        if (caster instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new GodTimer(enchant, (int) seconds));
            player.displayClientMessage(name(enchant).copy().withStyle(ChatFormatting.AQUA), true);
        }
    }

    /** After joining, and when Renewal cleared one. */
    static void sendTimers(ServerPlayer player) {
        for (SpellEnchant enchant : SpellEnchant.ofTier(Tier.GOD)) {
            String id = enchant.id().getPath();
            PacketDistributor.sendToPlayer(player, new GodTimer(id, Cooldowns.secondsLeft(player, id)));
        }
    }

    static Component name(String enchant) {
        return Component.translatable("enchantment.codex_spellbrew." + enchant);
    }

    /** A God enchant on this item, switched on in the settings. */
    static boolean has(ItemStack stack, String enchant) {
        return SpellNumbers.on(enchant) && GearEnchants.level(stack, enchant) >= GOD_LEVEL;
    }

    static DamageSource damage(ServerLevel level, LivingEntity caster, ResourceKey<DamageType> type) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), null, caster);
    }

    static void hurt(ServerLevel level, LivingEntity caster, LivingEntity target, ResourceKey<DamageType> type, double hearts) {
        int guard = target.invulnerableTime;
        target.invulnerableTime = 0;
        target.hurtServer(level, damage(level, caster, type), (float) (hearts * 2));
        target.invulnerableTime = guard;
    }

    static boolean isBoss(LivingEntity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES);
    }

    /** Bosses and the minibosses from shards.toml. */
    static boolean isStrong(LivingEntity entity) {
        return isBoss(entity) || ShardSettings.MINIBOSSES.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    /** Hostile mobs, anything hunting the caster, and players the caster is fighting. Never allies or pets. */
    static boolean isFoe(LivingEntity caster, LivingEntity other) {
        if (other == caster || !other.isAlive() || other.isSpectator() || PotionPowers.sameSide(other, caster)
                || other instanceof OwnableEntity pet && caster.getUUID().equals(Era.owner(pet))) {
            return false;
        }
        if (other instanceof Player player) {
            return !player.isCreative() && ArmorSpells.fighting(caster, player);
        }
        return other instanceof Enemy || other instanceof Mob mob && Spells.targetOf(mob) == caster;
    }

    static List<LivingEntity> foes(ServerLevel level, LivingEntity caster, Vec3 middle, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(middle, radius * 2, radius * 2, radius * 2),
                        e -> isFoe(caster, e) && e.position().distanceTo(middle) <= radius).stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(middle))).toList();
    }

    private GodSpells() {
    }
}
