package com.tac5studios.codexspellbrew.magus;

import com.tac5studios.codexspellbrew.config.MagusSettings;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.entity.ai.gossip.GossipContainer;
import net.minecraft.world.entity.ai.gossip.GossipType;

/** A Magus who is well treated works faster. What counts is his best opinion of anybody. */
public final class Restocking {
    /** What every villager does. */
    private static final int USUAL_TIMES = 2;
    private static final int USUAL_WAIT = 2400;
    private static final int SHORTEST_WAIT = 600;

    private static double standing(GossipContainer gossips) {
        int best = 0;
        for (Object2IntMap<GossipType> about : gossips.getGossipEntries().values()) {
            int sum = 0;
            for (Object2IntMap.Entry<GossipType> one : about.object2IntEntrySet()) {
                sum += one.getIntValue() * one.getKey().weight;
            }
            best = Math.max(best, sum);
        }
        return Math.min(1, best / (double) MagusSettings.fullReputation);
    }

    /** How often he may restock in a day. */
    static int times(GossipContainer gossips) {
        return USUAL_TIMES + (int) Math.round((Math.max(USUAL_TIMES, MagusSettings.mostRestocks) - USUAL_TIMES) * standing(gossips));
    }

    static long pause(GossipContainer gossips) {
        return Math.round(USUAL_WAIT - (USUAL_WAIT - SHORTEST_WAIT) * standing(gossips));
    }

    public static boolean allowed(GossipContainer gossips, int today, long since) {
        return today == 0 || today < times(gossips) && since > pause(gossips);
    }

    private Restocking() {
    }
}
