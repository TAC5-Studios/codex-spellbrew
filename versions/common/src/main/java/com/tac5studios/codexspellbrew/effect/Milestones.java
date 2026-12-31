package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.grimoire.MissingPageItem;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The advancements no vanilla trigger can see. */
public final class Milestones {
    public static final String APPLIED = "applied";
    public static final String DIVINE = "divine";
    public static final String ASCENDED = "ascended";
    public static final String BREWED = "brewed";
    public static final String EVERY_POTION = "every_potion";
    public static final String MISSING_PAGE = "missing_page";
    public static final String WHOLE_AGAIN = "whole_again";
    public static final String AURELIOS = "aurelios";

    @SuppressWarnings("resource") // levels are the game's to close
    public static void reach(Player player, String milestone) {
        if (!(player instanceof ServerPlayer server) || server instanceof FakePlayer) {
            return;
        }
        // A datapack may have taken it out.
        AdvancementHolder advancement = server.serverLevel().getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, milestone));
        if (advancement != null) {
            for (String criterion : server.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) {
                server.getAdvancements().award(advancement, criterion);
            }
        }
    }

    /** Everything the Grimoire already knows, also for players who got there before there were advancements. */
    public static void check(Player player) {
        int pages = Discoveries.pages(player).size();
        if (pages > 0) {
            reach(player, MISSING_PAGE);
        }
        if (pages >= MissingPageItem.PAGES) {
            reach(player, WHOLE_AGAIN);
        }
        if (Discoveries.knowsEveryPotion(player)) {
            reach(player, EVERY_POTION);
        }
    }

    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        check(event.getEntity());
    }

    private Milestones() {
    }
}
