package com.tac5studios.codexspellbrew.compat;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/** A screen that takes keys and clicks as plain numbers. */
public abstract class SpellScreen extends Screen {
    /** What the click at hand came with. */
    private int held;
    private boolean doubled;

    protected SpellScreen(Component title) {
        super(title);
    }

    protected boolean clicked(double x, double y, int button) {
        return super.mouseClicked(mouse(x, y, button), doubled);
    }

    protected boolean letGo(double x, double y, int button) {
        return super.mouseReleased(mouse(x, y, button));
    }

    protected boolean pressed(int key, int scan, int modifiers) {
        return super.keyPressed(new KeyEvent(key, scan, modifiers));
    }

    protected boolean released(int key, int scan, int modifiers) {
        return super.keyReleased(new KeyEvent(key, scan, modifiers));
    }

    private MouseButtonEvent mouse(double x, double y, int button) {
        return new MouseButtonEvent(x, y, new MouseButtonInfo(button, held));
    }

    @Override
    public final boolean mouseClicked(@NotNull MouseButtonEvent event, boolean twice) {
        held = event.modifiers();
        doubled = twice;
        return clicked(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean mouseReleased(@NotNull MouseButtonEvent event) {
        held = event.modifiers();
        return letGo(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean keyPressed(@NotNull KeyEvent event) {
        return pressed(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public final boolean keyReleased(@NotNull KeyEvent event) {
        return released(event.key(), event.scancode(), event.modifiers());
    }
}
