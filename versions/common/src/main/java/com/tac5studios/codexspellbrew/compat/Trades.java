package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.magus.MagusTrades;
import com.tac5studios.codexspellbrew.registry.ModVillagers;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

import java.util.function.Function;

/** The Magus's trades, where the game and other mods find them. */
public final class Trades {
    public static void register(IEventBus gameBus) {
        gameBus.addListener((VillagerTradesEvent event) -> {
            if (event.getType() == ModVillagers.MAGUS.get()) {
                event.getTrades().forEach((level, offers) -> {
                    for (Function<RandomSource, MerchantOffer> lesson : MagusTrades.lessons(level)) {
                        offers.add((magus, random) -> lesson.apply(random));
                    }
                });
            }
        });
    }

    /** Adds everything of this level to what he offers. */
    public static void learn(Villager magus, int level) {
        var trades = VillagerTrades.TRADES.get(ModVillagers.MAGUS.get());
        VillagerTrades.ItemListing[] lessons = trades == null ? null : trades.get(level);
        if (lessons != null) {
            for (VillagerTrades.ItemListing lesson : lessons) {
                MerchantOffer offer = lesson.getOffer(magus, magus.getRandom());
                if (offer != null) {
                    magus.getOffers().add(offer);
                }
            }
        }
    }

    private Trades() {
    }
}
