package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A screen that takes keys and clicks as plain numbers. */
public abstract class SpellScreen extends Screen {
    protected SpellScreen(Component title) {
        super(title);
    }

    protected boolean clicked(double x, double y, int button) {
        return super.mouseClicked(x, y, button);
    }

    protected boolean letGo(double x, double y, int button) {
        return super.mouseReleased(x, y, button);
    }

    protected boolean pressed(int key, int scan, int modifiers) {
        return super.keyPressed(key, scan, modifiers);
    }

    protected boolean released(int key, int scan, int modifiers) {
        return super.keyReleased(key, scan, modifiers);
    }

    @Override
    public final boolean mouseClicked(double x, double y, int button) {
        return clicked(x, y, button);
    }

    @Override
    public final boolean mouseReleased(double x, double y, int button) {
        return letGo(x, y, button);
    }

    @Override
    public final boolean keyPressed(int key, int scan, int modifiers) {
        return pressed(key, scan, modifiers);
    }

    @Override
    public final boolean keyReleased(int key, int scan, int modifiers) {
        return released(key, scan, modifiers);
    }
}
