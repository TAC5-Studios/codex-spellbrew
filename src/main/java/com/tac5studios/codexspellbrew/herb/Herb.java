package com.tac5studios.codexspellbrew.herb;

import java.util.Locale;

/** Every potion herb, in the order of the potions that use them. The number is the light a grown one gives. */
public enum Herb {
    IRONROOT(0), FERROBLOOM(0), HUSHPETAL(0), FROSTFERN(0), GALEFERN(0), HEARTHCLOVER(0), GILDWEED(0), ECHOMOSS(7), GLINTMOSS(5), SALTBLOOM(0),
    RUNELEAF(5), AGEMOSS(0), SOULVINE(6), DRAGONBLOOM(3), SUNROOT(0), GIANTCAP(0), EMBERROOT(6), ELDERBLOOM(4), HOLLOWROOT(8), CROWNTHORN(0);

    private final int light;

    Herb(int light) {
        this.light = light;
    }

    public int light() {
        return light;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
