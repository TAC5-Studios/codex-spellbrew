package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.compat.Keys;
import com.tac5studios.codexspellbrew.compat.ToServer;
import com.tac5studios.codexspellbrew.effect.GodSpells;
import com.tac5studios.codexspellbrew.network.GodCall;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The key that calls a worn God enchant. With more than one on, holding it opens a wheel to pick from. */
public final class GodKey {
    static final KeyMapping KEY = Keys.make("key.codex_spellbrew.god", GLFW.GLFW_KEY_Z);
    private static final Map<String, Long> READY_AT = new HashMap<>();

    static void register(RegisterKeyMappingsEvent event) {
        Keys.register(event, KEY);
    }

    static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        boolean pressed = false;
        while (KEY.consumeClick()) {
            pressed = true;
        }
        if (!pressed || game.player == null || game.screen != null) {
            return;
        }
        List<String> callable = GodSpells.callable(game.player);
        if (callable.size() == 1) {
            call(callable.getFirst());
        } else if (callable.size() > 1) {
            game.setScreen(new GodWheel(callable));
        }
    }

    static void call(String enchant) {
        ToServer.send(new GodCall(enchant));
    }

    public static void remember(String enchant, int seconds) {
        READY_AT.put(enchant, Util.getMillis() + seconds * 1000L);
    }

    static int secondsLeft(String enchant) {
        return (int) Math.max(0, (READY_AT.getOrDefault(enchant, 0L) - Util.getMillis() + 999) / 1000);
    }

    private GodKey() {
    }
}
