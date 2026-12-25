package com.tac5studios.codexspellbrew.wish;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** What staff can do with the stars. */
public final class StarStaff {
    public static String list(MinecraftServer server) {
        StarHoard hoard = StarHoard.of(server);
        if (hoard.inSky()) {
            return "The seven Celestial Stars are in the sky with Aurelios.";
        }
        StringBuilder out = new StringBuilder("Celestial Stars:");
        for (int number = 1; number <= StarHoard.STARS; number++) {
            int wanted = number;
            StarHoard.Star star = hoard.star(number);
            out.append("\n").append(number).append(": ");
            if (!star.hidden) {
                out.append("found, ").append(server.getPlayerList().getPlayers().stream().filter(player -> StarKeeper.carries(player, wanted)).map(player -> "carried by " + player.getGameProfile().getName()).findFirst().orElse("not carried by anyone online"));
            } else if (star.spot != null) {
                out.append("hidden at ").append(star.spot.toShortString());
            } else {
                out.append("hidden around ").append(star.x).append(", ").append(star.z);
            }
        }
        return out.toString();
    }

    public static String scatter(MinecraftServer server) {
        StarHoard.of(server).scatterAll(server.overworld());
        return "The seven Celestial Stars hide again.";
    }

    /** All seven into one pocket; the ones lying or carried elsewhere fade. */
    public static String gather(ServerPlayer player) {
        StarHoard hoard = StarHoard.of(player.server);
        hoard.scatterAll(player.server.overworld());
        for (int number = 1; number <= StarHoard.STARS; number++) {
            hoard.taken(number);
            ItemHandlerHelper.giveItemToPlayer(player, StarKeeper.item(hoard, number));
        }
        return player.getGameProfile().getName() + " now carries all seven Celestial Stars.";
    }

    private StarStaff() {
    }
}
