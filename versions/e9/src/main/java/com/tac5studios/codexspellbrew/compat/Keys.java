package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.platform.InputConstants;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The keys of the game and our own. */
public final class Keys {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "main"));

    /** One of ours, that works while playing. */
    public static KeyMapping make(String name, int key) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, key, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event, KeyMapping key) {
        event.registerCategory(CATEGORY);
        event.register(key);
    }

    public static boolean is(KeyMapping mapping, int key, int scan) {
        return mapping.matches(new KeyEvent(key, scan, 0));
    }

    /** With the keys held that belong to it. */
    public static boolean isActive(KeyMapping mapping, int key, int scan) {
        return mapping.isActiveAndMatches(InputConstants.getKey(new KeyEvent(key, scan, 0)));
    }

    public static boolean isMouse(KeyMapping mapping, int button) {
        return mapping.matchesMouse(new MouseButtonEvent(0, 0, new MouseButtonInfo(button, 0)));
    }

    /** Hands a key on to a part of a screen. */
    public static boolean press(GuiEventListener part, int key, int scan, int modifiers) {
        return part.keyPressed(new KeyEvent(key, scan, modifiers));
    }

    private Keys() {
    }
}
