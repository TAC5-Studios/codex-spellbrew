package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The keys of the game and our own. */
public final class Keys {
    /** One of ours, that works while playing. */
    public static KeyMapping make(String name, int key) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, "key.categories.codex_spellbrew");
    }

    public static void register(RegisterKeyMappingsEvent event, KeyMapping key) {
        event.register(key);
    }

    public static boolean is(KeyMapping mapping, int key, int scan) {
        return mapping.matches(key, scan);
    }

    /** With the keys held that belong to it. */
    public static boolean isActive(KeyMapping mapping, int key, int scan) {
        return mapping.isActiveAndMatches(InputConstants.getKey(key, scan));
    }

    public static boolean isMouse(KeyMapping mapping, int button) {
        return mapping.matchesMouse(button);
    }

    /** Hands a key on to a part of a screen. */
    public static boolean press(GuiEventListener part, int key, int scan, int modifiers) {
        return part.keyPressed(key, scan, modifiers);
    }

    private Keys() {
    }
}
