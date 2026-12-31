package com.tac5studios.codexspellbrew.compat;

import com.tac5studios.codexspellbrew.magus.MagusTrades;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.IEventBus;

import java.util.function.Function;

/** The Magus's trades. The game keeps trades in data packs now, but his follow magus.toml. */
public final class Trades {
    @SuppressWarnings("unused") // the versions before 26.1 need it
    public static void register(IEventBus gameBus) {
    }

    /** Adds everything of this level to what he offers. */
    public static void learn(Villager magus, int level) {
        for (Function<RandomSource, MerchantOffer> lesson : MagusTrades.lessons(level)) {
            MerchantOffer offer = lesson.apply(magus.getRandom());
            if (offer != null) {
                magus.getOffers().add(offer);
            }
        }
    }

    private Trades() {
    }
}
