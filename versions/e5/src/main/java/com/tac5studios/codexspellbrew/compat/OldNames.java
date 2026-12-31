package com.tac5studios.codexspellbrew.compat;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.world.entity.Entity;

/** Names were saved as JSON before 1.21.5. The game converts them for its own creatures only; others get the quotes too. */
public final class OldNames {
    public static void mend(Entity entity) {
        Component name = entity.getCustomName();
        if (name == null || !name.getSiblings().isEmpty() || !(name.getContents() instanceof PlainTextContents)) {
            return;
        }
        String text = name.getString();
        if (text.length() < 2 || !text.startsWith("\"") || !text.endsWith("\"")) {
            return;
        }
        try {
            entity.setCustomName(Component.literal(new Gson().fromJson(text, String.class)));
        } catch (JsonParseException e) {
            // not one of those, so it stays as it is
        }
    }

    private OldNames() {
    }
}
