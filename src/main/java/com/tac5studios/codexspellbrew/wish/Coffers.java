package com.tac5studios.codexspellbrew.wish;

import com.tac5studios.codexspellbrew.compat.ServerMoney;
import com.tac5studios.codexspellbrew.config.WishSettings;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** The wish that pays in the server's money. */
final class Coffers {
    static boolean open() {
        return WishSettings.coffers > 0 && ServerMoney.open();
    }

    /** What was paid, or null if it didn't work. */
    @Nullable
    static Component pay(ServerPlayer player) {
        return ServerMoney.pay(player, WishSettings.coffers) ? ServerMoney.shown(WishSettings.coffers) : null;
    }

    private Coffers() {
    }
}
