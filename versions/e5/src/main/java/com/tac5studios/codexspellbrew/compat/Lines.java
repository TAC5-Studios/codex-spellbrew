package com.tac5studios.codexspellbrew.compat;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.function.Consumer;

/** The tooltip as a list, the way items used to get it. Every line added goes straight to the game. */
public final class Lines extends ArrayList<Component> {
    private final transient Consumer<Component> out;

    public Lines(Consumer<Component> out) {
        this.out = out;
    }

    @Override
    public boolean add(Component line) {
        out.accept(line);
        return super.add(line);
    }
}
