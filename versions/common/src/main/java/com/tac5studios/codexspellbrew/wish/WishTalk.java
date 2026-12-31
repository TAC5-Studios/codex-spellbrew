package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.config.WishSettings;
import com.tac5studios.codexspellbrew.network.WishAnswer;
import com.tac5studios.codexspellbrew.network.WishOffer;
import com.tac5studios.codexspellbrew.network.WishSpoken;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The talk between Aurelios and whoever called him. The server only trusts what it offered itself. */
public final class WishTalk {
    /** No wishes: one was granted, only the farewell is left. */
    private record Offer(int number, List<Wish> wishes) {
    }

    private static final Map<UUID, Offer> OPEN = new HashMap<>();
    private static int last;

    /** Five wishes picked at random from everything this player could get something out of. */
    public static List<Wish> pick(ServerPlayer player) {
        List<Wish> pool = new ArrayList<>();
        for (Wish wish : Wish.values()) {
            if (!WishSettings.without.contains(wish.id()) && Granting.possible(player, wish)) {
                pool.add(wish);
            }
        }
        RandomSource random = player.getRandom();
        List<Wish> out = new ArrayList<>();
        while (out.size() < WishSettings.offers && !pool.isEmpty()) {
            out.add(pool.remove(random.nextInt(pool.size())));
        }
        return out;
    }

    public static void open(ServerPlayer player, List<Wish> wishes) {
        OPEN.put(player.getUUID(), new Offer(++last, wishes));
        remind(player);
    }

    /** Sent again and again, so that someone who lost the connection can still wish. */
    static void remind(ServerPlayer player) {
        Offer offer = OPEN.get(player.getUUID());
        if (offer != null) {
            PacketDistributor.sendToPlayer(player, new WishOffer(offer.number, offer.wishes.isEmpty() ? List.of(WishSpoken.FAREWELL) : offer.wishes.stream().map(Wish::id).toList()));
        }
    }

    static void close(UUID id, ServerPlayer player) {
        if (OPEN.remove(id) != null && player != null) {
            PacketDistributor.sendToPlayer(player, new WishOffer(0, List.of()));
        }
    }

    static void forget() {
        OPEN.clear();
    }

    public static void hear(ServerPlayer player, WishSpoken spoken) {
        Summoning.here(player);
        Offer offer = OPEN.get(player.getUUID());
        if (offer == null) {
            return;
        }
        if (spoken.wish().equals(WishSpoken.FAREWELL)) {
            OPEN.remove(player.getUUID());
            Summoning.done(player);
            return;
        }
        Wish wish = Wish.byId(spoken.wish());
        if (wish == null || !offer.wishes.contains(wish)) {
            return;
        }
        Component problem = Granting.grant(player, wish, spoken);
        if (problem != null) {
            PacketDistributor.sendToPlayer(player, new WishAnswer(false, problem));
            return;
        }
        OPEN.put(player.getUUID(), new Offer(offer.number, List.of()));
        PacketDistributor.sendToPlayer(player, new WishAnswer(true, Component.translatable("wish.codex_spellbrew." + wish.id() + ".granted")));
    }

    private WishTalk() {
    }
}
