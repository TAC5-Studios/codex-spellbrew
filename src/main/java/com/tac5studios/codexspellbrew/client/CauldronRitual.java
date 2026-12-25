package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.cauldron.ArcaneCauldronMenu;
import com.tac5studios.codexspellbrew.client.AnvilRitual.Canvas;
import com.tac5studios.codexspellbrew.client.AnvilRitual.Sprite;

import static com.tac5studios.codexspellbrew.client.AnvilRitual.clamp;
import static com.tac5studios.codexspellbrew.client.AnvilRitual.cos;
import static com.tac5studios.codexspellbrew.client.AnvilRitual.mix;
import static com.tac5studios.codexspellbrew.client.AnvilRitual.pop;
import static com.tac5studios.codexspellbrew.client.AnvilRitual.rnd;
import static com.tac5studios.codexspellbrew.client.AnvilRitual.sin;
import static com.tac5studios.codexspellbrew.client.AnvilRitual.smooth;
import static com.tac5studios.codexspellbrew.client.AnvilRitual.square;

/**
 * The Arcane Cauldron's show: nine ingredients leap into the brew one after another, fire climbs around the pot,
 * and the potion comes out in its tier's own way. Panel coordinates; the surface layer lies flat on the brew.
 */
final class CauldronRitual {
    private enum Phase { IDLE, BREW, DONE }

    // Places on the cauldron's own 512x512 sheet.
    private static final Sprite GLOW = new Sprite(0, 0, 64, 64);
    private static final Sprite BUBBLE = new Sprite(64, 0, 64, 64);
    private static final Sprite DROP = new Sprite(128, 0, 32, 48);
    private static final Sprite JET = new Sprite(192, 0, 32, 128);
    private static final Sprite RIPPLE = new Sprite(256, 0, 96, 96);
    private static final Sprite WYRM = new Sprite(384, 0, 64, 64);
    private static final Sprite SCALE = new Sprite(384, 64, 32, 32);
    private static final Sprite SPARK = new Sprite(416, 64, 32, 32);
    private static final Sprite STEAM = new Sprite(0, 64, 64, 64);
    private static final Sprite SPLASH = new Sprite(64, 64, 64, 64);
    private static final Sprite WHIRL = new Sprite(0, 256, 128, 128);

    static final float X = ArcaneCauldronMenu.CENTER_X;
    /** The brew lies a little below the rim. */
    static final float Y = ArcaneCauldronMenu.CENTER_Y + 4;
    static final float RADIUS = 55;
    /** How flat the round brew looks from where the player stands. */
    static final float TILT = 31.5F / RADIUS;
    private static final int COUNT = ArcaneCauldronMenu.INPUTS;
    private static final int WHITE = 0xFFFFFF;
    private static final float TAU = 6.2832F;

    // The leaps line up with the splashes in the brewing sound.
    private static final float FIRST_LEAP = 0.04F;
    private static final float LEAP_STEP = 0.075F;
    private static final float LEAP = 0.13F;

    private Phase phase = Phase.IDLE;
    private long start;
    private float brewSeconds = 3;
    private Tier tier = Tier.EPIC;
    private int color = WHITE;
    float effects = 1;
    float shake = 1;

    void brew(Tier tier, int ticks, long now) {
        this.tier = tier;
        color = tier.color().getValue();
        brewSeconds = Math.max(0.05F, ticks / 20F);
        phase = Phase.BREW;
        start = now;
    }

    void finish(Tier tier, long now) {
        this.tier = tier;
        color = tier.color().getValue();
        phase = Phase.DONE;
        start = now;
    }

    void stop() {
        phase = Phase.IDLE;
    }

    /** How long the ending shows, in seconds. */
    float length() {
        return switch (tier) {
            case GOD -> 5.2F;
            case S_CLASS -> 4F;
            case LEGENDARY -> 3.4F;
            default -> 2.8F;
        };
    }

    private float seconds(long now) {
        return (now - start) / 1000F;
    }

    private float brewing(long now) {
        return phase == Phase.BREW ? clamp(seconds(now) / brewSeconds) : 0;
    }

    private boolean showing(long now) {
        return phase == Phase.DONE && seconds(now) < length();
    }

    // What the screen asks for its own parts.

    /** How far ingredient i is on its way into the brew: 0 in its socket, 1 under the surface. */
    private float leap(int i, float p) {
        return clamp((p - FIRST_LEAP - i * LEAP_STEP) / LEAP);
    }

    float inputX(int i, long now) {
        float k = leap(i, brewing(now));
        return (X + 0.32F * (ArcaneCauldronMenu.socketX(i) - X) - ArcaneCauldronMenu.socketX(i)) * k;
    }

    float inputY(int i, long now) {
        float k = leap(i, brewing(now));
        return (Y + 0.32F * (ArcaneCauldronMenu.socketY(i) - Y) - ArcaneCauldronMenu.socketY(i)) * k - 26 * sin(k * 3.1416F);
    }

    float inputScale(int i, long now) {
        float k = leap(i, brewing(now));
        return k >= 1 ? 0 : 1 + 0.25F * sin(k * 3.1416F) - 0.45F * k * k;
    }

    /** When the bottle comes out, in seconds. */
    private float reveal() {
        return switch (tier) {
            case GOD -> 2.1F;
            case S_CLASS -> 1.15F;
            case LEGENDARY -> 0.5F;
            default -> 0.95F;
        };
    }

    float bottleScale(long now) {
        if (phase != Phase.DONE) {
            return 1;
        }
        float t = seconds(now) - reveal();
        return t <= 0 ? 0 : pop(clamp(t / 0.35F)) + 0.7F * (float) Math.exp(-t * 3.5F) * clamp(t / 0.1F);
    }

    /** The bottle hangs over the brew, and flies up first when a whirlpool or a jet throws it out. */
    float bottleLift(long now) {
        float hover = -4 + 1.6F * sin(now / 480F);
        if (phase != Phase.DONE || tier == Tier.EPIC) {
            return hover;
        }
        float t = (seconds(now) - reveal()) / 1.1F;
        return t <= 0 || t >= 1 ? hover : hover - 30 * sin(t * 3.1416F);
    }

    /** Degrees a second. */
    float spin(long now) {
        float t = seconds(now);
        return switch (phase) {
            case BREW -> 20 + 420 * square(brewing(now));
            case DONE -> 20 + (tier == Tier.S_CLASS ? 900 * (1 - smooth(t, 1.2F, 2.6F)) : 420 * (float) Math.exp(-t * 2));
            default -> 20;
        };
    }

    /** 0 is the rainbow, 1 the tier's own color. */
    float tinted(long now, boolean ready) {
        return switch (phase) {
            case BREW -> 0.35F + 0.65F * smooth(brewing(now), 0.1F, 0.85F);
            case DONE -> 1 - smooth(seconds(now), length() - 1, length());
            default -> ready ? 0.35F + 0.15F * sin(now / 260F) : 0;
        };
    }

    int color() {
        return color;
    }

    /** How far the menu jumps, in pixels. */
    float shake(long now) {
        float t = seconds(now);
        if (phase == Phase.BREW) {
            return shake * 0.5F * square(brewing(now)) * sin(t * 60);
        }
        if (phase != Phase.DONE) {
            return 0;
        }
        return shake * switch (tier) {
            case S_CLASS -> (1.2F * (1 - smooth(t, 0.9F, 1.2F)) + 3 * after(t, 1.15F, 4)) * sin(t * 75);
            case GOD -> (0.8F * smooth(t, 0.2F, 2) * (1 - smooth(t, 2, 2.2F)) + 3.2F * after(t, 2.1F, 3.5F)) * sin(t * 66);
            default -> 0;
        };
    }

    private static float after(float t, float at, float fade) {
        return t < at ? 0 : (float) Math.exp(-(t - at) * fade);
    }

    // Flat on the brew: the middle is 0, 0 and the edge is RADIUS away.

    void drawSurface(Canvas c, long now) {
        float p = brewing(now);
        for (int i = 0; i < 7; i++) {
            // It never stops simmering.
            float k = (now / 1900F + rnd(i, 1)) % 1;
            int turn = (int) (now / 1900F + rnd(i, 1));
            float a = rnd(i + 31 * turn, 2) * TAU;
            float r = 46 * (float) Math.sqrt(rnd(i + 31 * turn, 3));
            ring(c, r * cos(a), r * sin(a), 4 + 12 * k, WHITE, 0.4F * (1 - k));
        }
        if (phase == Phase.BREW) {
            for (int i = 0; i < COUNT; i++) {
                float t = (p - FIRST_LEAP - i * LEAP_STEP - LEAP) * brewSeconds;
                for (int j = 0; j < 2; j++) {
                    float k = (t - j * 0.14F) / 0.8F;
                    if (k > 0 && k < 1) {
                        ring(c, dropX(i), dropY(i), 60 * (1 - square(1 - k)), WHITE, 0.8F * square(1 - k));
                    }
                }
            }
            glow(c, 0, 0, 110, color, 0.7F * square(p));
        } else if (showing(now)) {
            float t = seconds(now);
            switch (tier) {
                case S_CLASS -> whirlpool(c, t);
                case GOD -> stillWater(c, t);
                default -> {
                    for (int i = 0; i < 4; i++) {
                        float k = (t - (tier == Tier.LEGENDARY ? 0 : reveal()) - i * 0.2F) / 1.1F;
                        if (k > 0 && k < 1) {
                            ring(c, 0, 0, 108 * k, mix(color, WHITE, 0.5F), 0.9F * (1 - k));
                        }
                    }
                }
            }
        }
    }

    private static float dropX(int i) {
        return 0.32F * (ArcaneCauldronMenu.socketX(i) - X);
    }

    private static float dropY(int i) {
        return 0.32F * (ArcaneCauldronMenu.socketY(i) - Y) / TILT;
    }

    /** S Class: the brew turns into a whirlpool with a black throat, until it throws the potion out. */
    private void whirlpool(Canvas c, float t) {
        float in = smooth(t, 0, 0.45F) * (1 - smooth(t, 1.5F, 2.4F));
        for (int i = 0; i < 2; i++) {
            c.sprite(GLOW, 0, 0, 104 * in, 104 * in, 0, 0x0A0004, 0.95F * in, false);
        }
        c.sprite(WHIRL, 0, 0, 112, 112, t * 620, 0xFF2A40, effects * in, true);
        c.sprite(WHIRL, 0, 0, 76, 76, t * 860 + 40, 0xFFB070, effects * 0.8F * in, true);
        for (int i = 0; i < 26; i++) {
            float k = (t * 1.3F + rnd(i, 5)) % 1;
            float a = rnd(i, 6) * TAU + t * 5 + 7 * k;
            float r = 54 * (1 - k);
            c.sprite(SPARK, r * cos(a), r * sin(a), 7, 7, 0, 0xFFD0A0, effects * in * sin(k * 3.1416F), true);
        }
    }

    /** God: the boiling stops at once, the brew turns to light and rings of it roll out. */
    private void stillWater(Canvas c, float t) {
        float in = smooth(t, 0, 0.25F) * (1 - smooth(t, 3.8F, 5));
        // Holds back while the wyrms climb, so they stand out against it.
        float light = in * (0.25F + 0.75F * smooth(t, 2, 2.2F));
        glow(c, 0, 0, 150, 0x55FFFF, 0.8F * light);
        glow(c, 0, 0, 80, WHITE, 0.8F * light);
        for (int i = 0; i < 5; i++) {
            float k = (t * 0.55F + i / 5F) % 1;
            ring(c, 0, 0, 108 * k, i % 2 == 0 ? 0xFFE9A0 : 0xBFFFFF, 0.9F * in * (1 - k));
        }
    }

    // In front of the pot, under the bottle and the ingredients.

    void drawBehind(Canvas c, boolean[] filled, long now) {
        float p = brewing(now);
        if (phase != Phase.BREW) {
            for (int i = 0; i < COUNT; i++) {
                if (filled[i]) {
                    // A filled socket feeds the brew.
                    for (int j = 0; j < 3; j++) {
                        float k = (now / 1300F + j / 3F + i * 0.13F) % 1;
                        float x = ArcaneCauldronMenu.socketX(i) + (X - ArcaneCauldronMenu.socketX(i)) * (0.14F + 0.36F * k);
                        float y = ArcaneCauldronMenu.socketY(i) + (Y - ArcaneCauldronMenu.socketY(i)) * (0.18F + 0.32F * k);
                        c.sprite(SPARK, x, y, 5, 5, 0, 0x7DF4FF, effects * sin(k * 3.1416F), true);
                    }
                    glow(c, ArcaneCauldronMenu.socketX(i), ArcaneCauldronMenu.socketY(i), 30, 0x2FB9C9, 0.45F);
                }
            }
        }
        float fire = phase == Phase.BREW ? smooth(p, 0.1F, 0.9F) : showing(now) ? dyingFire(seconds(now)) : 0;
        if (fire > 0) {
            flames(c, fire, now);
        }
        if (showing(now)) {
            float t = seconds(now);
            // Something dark for the bottle to stand out against.
            float a = smooth(t, reveal() - 0.1F, reveal() + 0.2F) * (1 - smooth(t, length() - 0.6F, length()));
            c.sprite(GLOW, X, Y - 4, 44, 40, 0, 0x08040F, 0.8F * a, false);
            if (tier == Tier.LEGENDARY) {
                fountain(c, t);
            } else if (tier == Tier.GOD) {
                wyrms(c, t, false);
            }
        }
    }

    private float dyingFire(float t) {
        return switch (tier) {
            case S_CLASS -> 1.5F * (1 - smooth(t, 2.4F, 3.6F));
            case GOD -> 1 - smooth(t, 0, 0.2F);
            default -> 1 - smooth(t, 0, 0.8F);
        };
    }

    /** Tongues of fire standing around the rim. */
    private void flames(Canvas c, float fire, long now) {
        for (int i = 0; i < 40; i++) {
            float a = i * TAU / 40;
            float x = X + 66 * cos(a);
            float y = Y - 4 + 41 * sin(a);
            float wave = 0.65F + 0.35F * sin(now / 90F + i * 2.1F) * cos(now / 210F + i);
            float height = 21 * fire * wave * (0.8F + 0.4F * rnd(i, 8));
            int frame = (int) ((now / 90 + i) & 3);
            c.sprite(new Sprite(frame * 48, 128, 48, 64), x, y - height * 0.42F, 10, height, 0, color, effects * 0.85F * Math.min(1, fire), true);
            c.sprite(new Sprite(frame * 48, 128, 48, 64), x, y - height * 0.24F, 5, height * 0.55F, 0, mix(color, WHITE, 0.7F), effects * 0.8F * Math.min(1, fire), true);
        }
    }

    /** Legendary: a golden jet lifts the bottle while nine arcs of brew fall back into the sockets. */
    private void fountain(Canvas c, float t) {
        float up = smooth(t, 0, 0.3F) * (1 - smooth(t, 1.7F, 2.5F));
        float height = 78 * up * (0.95F + 0.05F * sin(t * 30));
        c.sprite(JET, X, Y - height / 2, 34, height, 0, 0xFFB52E, effects * up, true);
        c.sprite(JET, X, Y - height / 2, 16, height * 0.92F, 0, 0xFFF3C4, effects * up, true);
        for (int i = 0; i < COUNT; i++) {
            float tx = ArcaneCauldronMenu.socketX(i);
            float ty = ArcaneCauldronMenu.socketY(i);
            for (int j = 0; j < 22; j++) {
                float k = (t - 0.18F - j * 0.055F) / 0.62F;
                if (k > 0 && k < 1) {
                    float x = X + (tx - X) * k;
                    float y = Y - 14 + (ty - Y + 14) * k - 62 * k * (1 - k) * 2;
                    float size = 6 + 3 * rnd(j, 11);
                    c.sprite(DROP, x, y, size * 0.7F, size, (float) Math.toDegrees(Math.atan2(tx - X, 60 * (1 - 2 * k))), j % 3 == 0 ? 0xFFF3C4 : 0xFFB52E, effects, true);
                }
            }
            float hit = t - 0.8F;
            if (hit > 0 && hit < 1.6F) {
                glow(c, tx, ty, 34, 0xFFB52E, (1 - hit / 1.6F) * (0.75F + 0.25F * sin(t * 22 + i)));
            }
        }
        for (int i = 0; i < 34; i++) {
            float k = (t - 0.2F - 1.6F * rnd(i, 12)) / 1.1F;
            if (k > 0 && k < 1) {
                float a = -1.5708F + (rnd(i, 13) - 0.5F) * 1.5F;
                c.sprite(SPARK, X + 60 * k * cos(a), Y - 40 + 46 * k * sin(a) + 70 * k * k, 7, 7, 0, 0xFFE08A, effects * (1 - k), true);
            }
        }
    }

    /** God: two wyrms of light climb around each other out of the brew and meet above the potion. */
    private void wyrms(Canvas c, float t, boolean front) {
        float climb = smooth(t, 0.1F, 2.05F);
        float gone = 1 - smooth(t, 2.05F, 2.35F);
        if (gone <= 0) {
            return;
        }
        for (int w = 0; w < 2; w++) {
            int rgb = w == 0 ? 0x55FFFF : 0xFFD75A;
            for (int j = 76; j >= 0; j--) {
                float k = climb * 1.02F - j * 0.0078F;
                if (k <= 0) {
                    continue;
                }
                float a = w * 3.1416F + k * 13;
                boolean near = sin(a) > 0;
                if (near != front) {
                    continue;
                }
                float r = 48 * (1 - 0.86F * square(k));
                float x = X + r * cos(a);
                float y = Y + r * TILT * sin(a) - 66 * k;
                float size = (j == 0 ? 31 : 15 * (1 - j / 92F) * (j < 5 ? 0.72F + 0.06F * j : 1)) * (near ? 1.12F : 0.85F);
                float alpha = effects * gone * (near ? 1 : 0.8F) * clamp(k * 14);
                if (j == 0) {
                    // The head looks where it is going.
                    float dx = -r * sin(a) * 13;
                    float dy = r * TILT * cos(a) * 13 - 66;
                    glow(c, x, y, 40, rgb, 0.45F * gone);
                    c.sprite(WYRM, x, y, size * 1.22F, size * 1.22F, (float) Math.toDegrees(Math.atan2(dx, -dy)), 0x06121C, alpha, false);
                    c.sprite(WYRM, x, y, size, size, (float) Math.toDegrees(Math.atan2(dx, -dy)), mix(rgb, WHITE, 0.3F), alpha, false);
                } else {
                    c.sprite(SCALE, x, y, size * 1.2F, size * 1.2F, 0, 0x06121C, 0.5F * alpha, false);
                    c.sprite(SCALE, x, y, size, size, 0, mix(rgb, j % 6 < 2 ? WHITE : 0x103050, j % 6 < 2 ? 0.45F : 0.08F), alpha, false);
                }
            }
        }
    }

    // Over everything but the tooltip.

    void drawFront(Canvas c, long now) {
        steam(c, now);
        if (phase == Phase.BREW) {
            splashes(c, brewing(now));
            boil(c, brewing(now), now);
        } else if (showing(now)) {
            float t = seconds(now);
            switch (tier) {
                case GOD -> {
                    wyrms(c, t, true);
                    ascension(c, t);
                }
                case S_CLASS -> eruption(c, t);
                case LEGENDARY -> {
                }
                default -> bubbles(c, t);
            }
        }
    }

    private void steam(Canvas c, long now) {
        float p = brewing(now);
        float much = phase == Phase.BREW ? 0.25F + 0.5F * p : showing(now) ? 0.55F - 0.3F * smooth(seconds(now), 1, length()) : 0.25F;
        int rgb = mix(mix(color, 0xD8CCF0, 1 - tinted(now, false)), WHITE, 0.25F);
        for (int i = 0; i < 9; i++) {
            float k = (now / 3400F + rnd(i, 14)) % 1;
            float x = X + (rnd(i, 15) - 0.5F) * 78 + 5 * sin(k * 5 + i);
            float size = 18 + 20 * k;
            c.sprite(STEAM, x, Y - 6 - 52 * k, size * (i % 2 == 0 ? 1 : 0.8F), size * 1.3F, 14 * sin(k * 4 + i), rgb, effects * much * sin(k * 3.1416F), false);
        }
    }

    private void splashes(Canvas c, float p) {
        for (int i = 0; i < COUNT; i++) {
            float t = (p - FIRST_LEAP - i * LEAP_STEP - LEAP) * brewSeconds;
            if (t <= 0 || t > 0.6F) {
                continue;
            }
            float x = X + dropX(i);
            float y = Y + dropY(i) * TILT;
            float k = clamp(t / 0.3F);
            float size = 10 + 16 * k;
            c.sprite(SPLASH, x, y - 5 * sin(k * 3.1416F) - 2, size, size * (1.1F - 0.7F * k), 0, mix(color, WHITE, 0.6F), effects * (1 - k), true);
            for (int j = 0; j < 9; j++) {
                float a = -1.5708F + (rnd(i * 9 + j, 16) - 0.5F) * 2.2F;
                float v = 34 + 30 * rnd(i * 9 + j, 17);
                float q = t / 0.6F;
                c.sprite(DROP, x + v * q * cos(a) * 0.7F, y + v * q * sin(a) + 52 * q * q, 3.4F, 5, 0, mix(color, WHITE, 0.55F), effects * (1 - q), true);
            }
        }
    }

    /** Bubbles crowd the surface as the brew comes to a boil. */
    private void boil(Canvas c, float p, long now) {
        int count = (int) (6 + 30 * p);
        for (int i = 0; i < count; i++) {
            float speed = 1.1F + 1.2F * p;
            float at = now / 1000F * speed + rnd(i, 18);
            float k = at % 1;
            int turn = i + 41 * ((int) at % 97);
            float a = rnd(turn, 19) * TAU;
            float r = 48 * (float) Math.sqrt(rnd(turn, 20));
            float size = (4 + 9 * rnd(turn, 21)) * (float) Math.sqrt(k) * (0.8F + 0.6F * p);
            float x = X + r * cos(a);
            float y = Y + r * TILT * sin(a) - size * 0.3F;
            if (k < 0.88F) {
                c.sprite(BUBBLE, x, y, size, size, 0, mix(color, WHITE, 0.6F), effects * 0.9F, true);
            } else {
                float q = (k - 0.88F) / 0.12F;
                c.sprite(RIPPLE, x, y, size * (1 + q), size * (1 + q), 0, WHITE, effects * 0.7F * (1 - q), true);
            }
        }
        glow(c, X, Y, 40 + 90 * square(p), mix(color, WHITE, 0.4F), 0.5F * p * p * p);
    }

    /** Epic: great bubbles swell out of the brew. The biggest one carries the potion and bursts around it. */
    private void bubbles(Canvas c, float t) {
        float at = reveal();
        if (t < at) {
            float k = smooth(t, 0, at);
            float size = 54 * k;
            float wobble = 1 + 0.06F * sin(t * 17);
            float y = Y - 4 - 10 * k;
            glow(c, X, y, size * 1.5F, 0xAA55FF, 0.6F * k);
            c.sprite(BUBBLE, X, y, size * wobble, size / wobble, 0, 0xD9B0FF, effects, true);
        } else {
            burst(c, X, Y - 14, t - at, 54, 26, 3);
        }
        for (int i = 0; i < 9; i++) {
            float life = 0.8F + 0.7F * rnd(i, 22);
            float k = (t - 0.15F - 0.9F * rnd(i, 23)) / life;
            float a = i * 0.698F + 0.4F;
            float x = X + 44 * cos(a) + 5 * sin(k * 7 + i);
            float top = 26 + 30 * rnd(i, 24);
            float size = 12 + 12 * rnd(i, 25);
            if (k > 0 && k < 1) {
                float y = Y + 24 * sin(a) - top * k;
                float s = size * (0.35F + 0.65F * smooth(k, 0, 0.35F));
                c.sprite(BUBBLE, x, y, s, s, 0, 0xC58CFF, effects, true);
            } else if (k >= 1) {
                burst(c, x, Y + 24 * sin(a) - top, (k - 1) * life, size, 7, 30 + i);
            }
        }
    }

    private void burst(Canvas c, float x, float y, float t, float size, int drops, int seed) {
        float k = t / 0.35F;
        if (k < 1) {
            c.sprite(RIPPLE, x, y, size * (1 + 0.9F * k), size * (1 + 0.9F * k), 0, 0xE6CCFF, effects * (1 - k), true);
        }
        float q = t / 0.75F;
        for (int i = 0; i < drops && q < 1; i++) {
            float a = (i + rnd(i + seed, 26)) * TAU / drops;
            float r = size * (0.5F + (0.5F + rnd(i + seed, 27)) * (1 - square(1 - q)));
            c.sprite(DROP, x + r * cos(a), y + r * sin(a) + 34 * q * q, 4, 6, (float) Math.toDegrees(a) + 90, 0xD9B0FF, effects * (1 - q), true);
        }
    }

    /** S Class: the whirlpool lets go, a pillar of red fire goes up and embers rain back down. */
    private void eruption(Canvas c, float t) {
        float s = t - reveal();
        if (s < 0) {
            return;
        }
        glow(c, X, Y - 10, 230, 0xFF2030, (float) Math.exp(-s * 3.5F));
        glow(c, X, Y - 10, 90, WHITE, (float) Math.exp(-s * 7));
        float up = smooth(s, 0, 0.12F) * (1 - smooth(s, 0.35F, 1.1F));
        c.sprite(JET, X, Y - 48 * up, 54, 96 * up, 0, 0xDC143C, effects * up, true);
        c.sprite(JET, X, Y - 42 * up, 24, 84 * up, 0, 0xFFC09A, effects * 0.9F * up, true);
        for (int i = 0; i < 2; i++) {
            float k = (s - i * 0.13F) / 0.8F;
            if (k > 0 && k < 1) {
                float size = 250 * (1 - square(1 - k));
                c.sprite(RIPPLE, X, Y, size, size * TILT, 0, i == 0 ? 0xFF5060 : 0xFFC09A, effects * square(1 - k), true);
            }
        }
        for (int i = 0; i < 60; i++) {
            float k = (s - 0.3F * rnd(i, 28)) / (1 + 1.2F * rnd(i, 29));
            if (k > 0 && k < 1) {
                float a = -1.5708F + (rnd(i, 30) - 0.5F) * 2.7F;
                float v = 60 + 80 * rnd(i, 31);
                float size = 4 + 5 * rnd(i, 32);
                c.sprite(SPARK, X + v * k * cos(a), Y + v * k * sin(a) + 95 * k * k, size, size, 0, i % 3 == 0 ? 0xFFD08A : 0xFF3A30, effects * (1 - k), true);
            }
        }
    }

    /** God: where the wyrms meet the light breaks open, and what is left of them drifts down as motes. */
    private void ascension(Canvas c, float t) {
        float s = t - reveal();
        if (s < 0) {
            return;
        }
        float y = Y - 34;
        glow(c, X, y, 300, 0x55FFFF, 0.85F * (float) Math.exp(-s * 2.2F));
        glow(c, X, y, 150, WHITE, (float) Math.exp(-s * 4));
        float a = smooth(s, 0, 0.1F) * (1 - smooth(s, 1, 2.6F));
        // A shaft of light down into the brew.
        c.sprite(JET, X, Y - 40, 70, 110, 0, 0x55FFFF, effects * 0.7F * a, true);
        c.sprite(JET, X, Y - 40, 30, 104, 0, 0xFFF3C4, effects * 0.7F * a, true);
        for (int i = 0; i < 3; i++) {
            float k = (s - i * 0.22F) / 1.3F;
            if (k > 0 && k < 1) {
                float size = 300 * (1 - square(1 - k));
                c.sprite(RIPPLE, X, y, size, size, 0, i == 1 ? 0xFFD75A : 0x9FFFFF, effects * square(1 - k), true);
            }
        }
        for (int i = 0; i < 70; i++) {
            float k = (s - 0.25F * rnd(i, 33)) / (1.8F + rnd(i, 34));
            if (k > 0 && k < 1) {
                float angle = rnd(i, 35) * TAU;
                float r = (30 + 80 * rnd(i, 36)) * (1 - square(1 - k));
                float size = 4 + 5 * rnd(i, 37);
                c.sprite(SPARK, X + r * cos(angle) + 4 * sin(k * 9 + i), y + 0.75F * r * sin(angle) + 46 * k * k, size, size, 0,
                        i % 2 == 0 ? 0x8FFFFF : 0xFFE08A, effects * (1 - k) * (0.7F + 0.3F * sin(t * 14 + i)), true);
            }
        }
    }

    private void ring(Canvas c, float x, float y, float size, int rgb, float alpha) {
        c.sprite(RIPPLE, x, y, size, size, 0, rgb, effects * alpha, true);
    }

    private void glow(Canvas c, float x, float y, float size, int rgb, float alpha) {
        c.sprite(GLOW, x, y, size, size, 0, rgb, effects * alpha, true);
    }
}
