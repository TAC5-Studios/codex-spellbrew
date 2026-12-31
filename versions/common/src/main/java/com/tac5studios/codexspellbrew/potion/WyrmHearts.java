package com.tac5studios.codexspellbrew.potion;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Wyrmheart's extra hearts. The number of drinks stays with the player through death. */
public final class WyrmHearts {
    private static final String DRINKS = "codex_spellbrew.wyrmheart";
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "wyrmheart");

    public static int drinks(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(DRINKS);
    }

    static void drink(Player player) {
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putInt(DRINKS, drinks(player) + 1);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        apply(player);
        player.heal(2F * Stat.WYRMHEART_HEARTS.get());
    }

    private static void apply(Player player) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        int drinks = drinks(player);
        if (health == null) {
            return;
        }
        if (drinks == 0) {
            health.removeModifier(ID);
        } else {
            health.addOrReplacePermanentModifier(new AttributeModifier(ID, 2.0 * Stat.WYRMHEART_HEARTS.get() * drinks, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        apply(event.getEntity());
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        apply(player);
        if (!event.isEndConquered() && drinks(player) > 0) {
            player.setHealth(player.getMaxHealth());
        }
    }
}
