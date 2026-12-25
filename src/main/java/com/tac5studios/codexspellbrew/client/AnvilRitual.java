package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.anvil.ArcaneAnvilMenu;

/**
 * The Arcane Anvil's light show: book and Essence stream into the gear, then lightning in the book's own style or a shattered circle.
 * Works in panel coordinates and only decides what goes where; the Canvas does the drawing.
 */
final class AnvilRitual {
    interface Canvas {
        /** Centered on x, y. Glow adds light, otherwise the sprite covers what is below it. */
        void sprite(Sprite sprite, float x, float y, float width, float height, float degrees, int rgb, float alpha, boolean glow);
    }

    /** Places on the 512x512 ritual sheet. */
    record Sprite(int u, int v, int width, int height) {
        static final Sprite GLOW = new Sprite(0, 0, 64, 64);
        static final Sprite STAR = new Sprite(64, 0, 64, 64);
        static final Sprite BEAM = new Sprite(128, 0, 32, 128);
        static final Sprite SMOKE = new Sprite(0, 64, 64, 64);
        static final Sprite LINE = new Sprite(64, 64, 64, 32);
        static final Sprite SOLID = new Sprite(66, 102, 12, 12);
        static final Sprite RING = new Sprite(160, 160, 96, 96);
        static final Sprite SUN = new Sprite(0, 352, 96, 96);
        static final Sprite FLAME = new Sprite(96, 352, 64, 64);

        static Sprite page(int i) {
            return new Sprite(160 + (i & 1) * 32, 0, 32, 32);
        }

        static Sprite rune(int i) {
            return new Sprite((i & 7) * 32, 128, 32, 32);
        }

        static Sprite eye(int frame) {
            return new Sprite(frame * 96, 256, 96, 96);
        }
    }

    private enum Phase { IDLE, CHARGE, SUCCESS, FAILED, DESTROYED }

    private static final float GEAR_X = 98;
    private static final float GEAR_Y = 62;
    private static final float BOOK_X = 34;
    private static final float ESSENCE_X = 162;
    private static final float PANEL_W = 196;
    private static final float PANEL_H = 220;

    // Seconds, by tier. The strikes line up with the thunder in the sound files.
    private static final float[][] STRIKES = {
            {0}, {0, 0.35F}, {0, 0.35F, 0.75F}, {0, 0.35F, 0.75F, 1.15F}, {0, 0.35F, 0.75F, 1.15F, 1.55F}, {0, 0.35F, 0.75F, 1.15F, 1.7F}};
    private static final float[] LENGTH = {1.8F, 2.2F, 3.1F, 3.9F, 4.4F, 4.8F};
    private static final float FAIL_LENGTH = 1.5F;

    private static final int AQUA = 0x7DF4FF;
    private static final int WHITE = 0xFFFFFF;
    private static final int RED = 0xFF3B4E;
    private static final int[] BOLT = {0xFFF0D2, 0x4F93FF, 0xA04BFF, 0xFFB020, 0xFF2440, 0x4FF3FF};

    private Phase phase = Phase.IDLE;
    private long start;
    private float chargeSeconds = 2.5F;
    private boolean lastEssence;
    private int tier;
    private float left;
    private float top;
    private float right = PANEL_W;
    private float bottom = PANEL_H;

    float effects = 1;
    float lightning = 1;
    float flash = 1;
    float shake = 1;

    void charge(Tier tier, int ticks, boolean lastEssence, long now) {
        this.tier = tier.ordinal();
        this.chargeSeconds = Math.max(0.05F, ticks / 20F);
        this.lastEssence = lastEssence;
        this.phase = Phase.CHARGE;
        this.start = now;
    }

    void finish(int outcome, Tier tier, long now) {
        this.tier = tier.ordinal();
        this.phase = switch (outcome) {
            case ArcaneAnvilMenu.SUCCESS -> Phase.SUCCESS;
            case ArcaneAnvilMenu.FAILED -> Phase.FAILED;
            default -> Phase.DESTROYED;
        };
        this.start = now;
    }

    void stop() {
        phase = Phase.IDLE;
    }

    /** The visible screen in panel coordinates, so big storms can start at its edges. */
    void bounds(float left, float top, float right, float bottom) {
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
    }

    float length() {
        return phase == Phase.SUCCESS ? LENGTH[tier] : FAIL_LENGTH;
    }

    private float seconds(long now) {
        return (now - start) / 1000F;
    }

    /** 0 to 1 while charging, 0 otherwise. */
    float charging(long now) {
        return phase == Phase.CHARGE ? clamp(seconds(now) / chargeSeconds) : 0;
    }

    // What the screen asks for its own parts.

    float bookScale(long now) {
        float t = seconds(now);
        return switch (phase) {
            case CHARGE -> 1 - smooth(charging(now), 0.15F, 0.97F);
            case FAILED -> t < 0.25F ? 0 : pop(clamp((t - 0.25F) / 0.35F));
            default -> 1;
        };
    }

    float essenceScale(long now) {
        return phase == Phase.CHARGE && lastEssence ? 1 - smooth(charging(now), 0.1F, 0.9F) : 1;
    }

    float gearScale(long now) {
        float t = seconds(now);
        return switch (phase) {
            case CHARGE -> 1 + 0.22F * square(charging(now)) + 0.03F * sin(now / 40F) * charging(now);
            case SUCCESS -> {
                float s = 1;
                for (float at : STRIKES[tier]) {
                    if (t >= at) {
                        s = 1 + (0.45F + 0.05F * tier) * (float) Math.exp(-(t - at) * 6);
                    }
                }
                yield s;
            }
            case FAILED, DESTROYED -> 1 - 0.25F * (float) Math.exp(-t * 7) * Math.abs(sin(t * 24));
            default -> 1;
        };
    }

    /** How fast the spell circle turns, in degrees a second. */
    float spin(long now) {
        return switch (phase) {
            case CHARGE -> 40 + 620 * square(charging(now));
            case SUCCESS -> 30 + 500 * (float) Math.exp(-seconds(now) * 2.2F);
            default -> 0;
        };
    }

    /** The circle is gone while its pieces fly, then fades back in. */
    float circle(long now) {
        float t = seconds(now);
        return switch (phase) {
            case FAILED, DESTROYED -> smooth(t, 0.85F, 1.4F);
            // Steps back for the Epic eye and the Legendary sun.
            case SUCCESS -> tier == 2 || tier == 3 ? 1 - 0.9F * fade(t, 0.15F, LENGTH[tier], 0.6F) : 1;
            default -> 1;
        };
    }

    float shakeX(long now) {
        return shake * shaking(now) * sin(now * 0.083F);
    }

    float shakeY(long now) {
        return shake * shaking(now) * sin(now * 0.097F + 1.3F);
    }

    private float shaking(long now) {
        float t = seconds(now);
        return switch (phase) {
            case CHARGE -> 1.1F * square(smooth(charging(now), 0.45F, 1));
            case SUCCESS -> {
                float s = 0;
                for (float at : STRIKES[tier]) {
                    if (t >= at) {
                        s = Math.max(s, (1 + 0.55F * tier) * (float) Math.exp(-(t - at) * 6));
                    }
                }
                yield s;
            }
            case FAILED, DESTROYED -> 2.6F * (float) Math.exp(-t * 7);
            default -> 0;
        };
    }

    /** Between the panel and the items. */
    void drawBehind(Canvas c, long now) {
        float t = seconds(now);
        if (phase == Phase.CHARGE) {
            float p = charging(now);
            for (int i = 0; i < 2; i++) {
                c.sprite(Sprite.GLOW, GEAR_X, GEAR_Y, 330, 190, 0, 0x04020A, 0.8F * smooth(p, 0, 0.6F), false);
            }
            c.sprite(Sprite.GLOW, GEAR_X, GEAR_Y, 40 + 60 * p, 40 + 60 * p, 0, BOLT[tier], effects * 0.75F * p, true);
        } else if (phase == Phase.SUCCESS && t < LENGTH[tier]) {
            switch (tier) {
                case 0 -> candle(c, t);
                case 2 -> eye(c, t);
                case 3 -> sunrise(c, t);
                case 4 -> cracks(c, t);
                case 5 -> glow(c, GEAR_X, GEAR_Y, 150, BOLT[5], 0.5F * fade(t, 0.2F, LENGTH[5], 1.4F));
                default -> glow(c, GEAR_X, GEAR_Y, 90, BOLT[tier], 0.55F * fade(t, 0.1F, LENGTH[tier], 1.2F));
            }
        }
    }

    /** Over everything but the tooltip. */
    void drawFront(Canvas c, long now) {
        float t = seconds(now);
        switch (phase) {
            case CHARGE -> drawCharge(c, charging(now), now);
            case SUCCESS -> {
                if (t < LENGTH[tier]) {
                    drawSuccess(c, t, now);
                }
            }
            case FAILED, DESTROYED -> {
                if (t < FAIL_LENGTH) {
                    drawFail(c, t, phase == Phase.DESTROYED);
                }
            }
            default -> {
            }
        }
    }

    // ---- charge ----

    private void drawCharge(Canvas c, float p, long now) {
        float seconds = p * chargeSeconds;
        // Rings of light closing in on the gear, faster and faster.
        for (int i = 0; i < 9; i++) {
            float born = 0.95F * (float) Math.pow(i / 9F, 0.7F);
            float k = (p - born) / 0.22F;
            if (k > 0 && k < 1) {
                float size = 104 * (1 - k * k) + 10;
                c.sprite(Sprite.RING, GEAR_X, GEAR_Y, size, size, 0, BOLT[tier], effects * 0.55F * sin(k * 3.1416F), true);
            }
        }
        glow(c, BOOK_X, GEAR_Y, 34, BOLT[tier], 0.7F * sin(clamp(p * 1.1F) * 3.1416F));
        glow(c, ESSENCE_X, GEAR_Y, 30, AQUA, 0.7F * sin(clamp(p * 1.1F) * 3.1416F));
        for (int i = 0; i < 120; i++) {
            stream(c, p, i, i % 8 < 5);
        }
        // The gear drinks it in.
        float full = square(p);
        glow(c, GEAR_X, GEAR_Y, 22 + 34 * full, WHITE, 0.55F * full);
        c.sprite(Sprite.STAR, GEAR_X, GEAR_Y, 30 + 70 * full, 30 + 70 * full, seconds * 60, WHITE, effects * 0.8F * full * full, true);
        if (p > 0.6F) {
            // Static between the ring of gems and the gear.
            int seed = (int) (now / 70);
            for (int i = 0; i < 1 + tier / 2; i++) {
                float a = rnd(seed, i) * 6.2832F;
                bolt(c, seed * 7 + i, GEAR_X + 35 * cos(a), GEAR_Y + 35 * sin(a), GEAR_X + 6 * cos(a), GEAR_Y + 6 * sin(a), 0.7F, BOLT[tier], (p - 0.6F) * 1.8F, 0);
            }
        }
    }

    /** One rune, page or spark on its way from the book or the Essence into the gear. */
    private void stream(Canvas c, float p, int i, boolean fromBook) {
        float born = 0.68F * (float) Math.pow(rnd(i, 1), 0.8F);
        float k = (p - born) / (0.3F + 0.08F * rnd(i, 2));
        if (k <= 0 || k >= 1) {
            return;
        }
        int kind = fromBook ? i % 5 : 3;
        for (int trail = kind == 1 ? 0 : 3; trail >= 0; trail--) {
            float q = k - trail * 0.035F;
            if (q <= 0) {
                continue;
            }
            // Lifts off the slot, swings around the gear and falls in.
            float pull = q * q * (3 - 2 * q);
            float angle = (fromBook ? 3.1416F : 0) + (rnd(i, 3) - 0.5F) * 0.7F + pull * (2.4F + 2.6F * rnd(i, 4)) * (rnd(i, 5) < 0.5F ? -1 : 1);
            float radius = 64 * (1 - pull) + 9 * sin(q * 3.1416F) * (rnd(i, 6) - 0.2F);
            float x = GEAR_X + radius * cos(angle);
            float y = GEAR_Y + radius * sin(angle) * 0.72F + (rnd(i, 7) - 0.5F) * 14 * (1 - q);
            float alpha = effects * Math.min(1, q * 6) * (1 - 0.35F * q);
            float shrink = 1 - 0.6F * pull;
            if (trail > 0) {
                float s = (7 - trail) * shrink;
                c.sprite(Sprite.GLOW, x, y, s, s, 0, fromBook ? BOLT[tier] : AQUA, alpha * 0.5F / trail, true);
            } else if (kind == 1) {
                float s = 11 * shrink;
                c.sprite(Sprite.page(i), x, y, s * Math.max(0.25F, Math.abs(cos(q * 9 + i))), s, q * 400 + i * 40, mix(0xF2E3BE, WHITE, q), alpha, false);
            } else if (kind == 3) {
                float s = (9 + 6 * rnd(i, 8)) * shrink;
                c.sprite(Sprite.STAR, x, y, s, s, q * 200, fromBook ? mix(BOLT[tier], WHITE, 0.5F) : 0xC8FFFF, alpha, true);
            } else {
                float s = 12 * shrink;
                c.sprite(Sprite.rune(i), x, y, s, s, 0, mix(BOLT[tier], WHITE, 0.35F), alpha, true);
            }
        }
    }

    // ---- success ----

    private void drawSuccess(Canvas c, float t, long now) {
        float[] strikes = STRIKES[tier];
        for (int s = 0; s < strikes.length; s++) {
            if (t >= strikes[s]) {
                boolean biggest = s == strikes.length - 1;
                strike(c, t - strikes[s], s, biggest);
                burst(c, t - strikes[s], s, biggest);
            }
        }
        crawl(c, t, now);
        switch (tier) {
            case 1 -> ripples(c, t);
            case 2 -> smoke(c, t);
            case 5 -> runes(c, t);
            default -> {
            }
        }
        for (int s = 0; s < strikes.length; s++) {
            // Only the first and last strike light everything up.
            if (t >= strikes[s] && (s == 0 || s == strikes.length - 1)) {
                lightUp(c, t - strikes[s], s == strikes.length - 1);
            }
        }
    }

    private void lightUp(Canvas c, float t, boolean biggest) {
        float alpha = flash * (biggest ? 0.26F + 0.07F * tier : 0.2F) * (float) Math.exp(-t * 8);
        if (alpha < 0.01F) {
            return;
        }
        int color = mix(BOLT[tier], WHITE, 0.6F);
        if (tier >= 3) {
            c.sprite(Sprite.SOLID, (left + right) / 2, (top + bottom) / 2, right - left, bottom - top, 0, color, alpha, true);
        } else {
            c.sprite(Sprite.SOLID, PANEL_W / 2, PANEL_H / 2, PANEL_W, PANEL_H, 0, color, alpha, true);
        }
    }

    private void strike(Canvas c, float t, int s, boolean biggest) {
        float hold = 0.24F + 0.05F * tier;
        if (t > hold) {
            return;
        }
        // Real lightning flickers: the same path lights up again a few times, a little weaker.
        float alpha = (1 - t / hold) * (0.65F + 0.35F * cos(t * 75));
        int seed = 100 * tier + 10 * s + (int) (t / 0.09F);
        float power = biggest ? 1.35F : 1;
        float width = (1.1F + 0.28F * tier) * power;
        float sky = tier >= 4 ? top : Math.max(top, -6 - 14 * tier);
        int main = tier == 5 && biggest ? 3 : tier >= 3 && biggest ? 2 : 1;
        for (int i = 0; i < main; i++) {
            float x = GEAR_X + (rnd(100 * tier + s, 20 + i) - 0.5F) * (50 + 30 * tier) + (i - (main - 1) / 2F) * 70;
            bolt(c, seed + i * 31, x, sky, GEAR_X, GEAR_Y, width, BOLT[tier], alpha, 1 + tier);
        }
        if (tier == 5) {
            // The storm covers the whole screen.
            for (int i = 0; i < 3; i++) {
                float x = left + (right - left) * (i + rnd(s, 40 + i)) / 3;
                bolt(c, seed + 500 + i * 17, x, top, x + (rnd(s, 50 + i) - 0.5F) * 120, bottom, width * 0.6F, BOLT[5], alpha * 0.7F, 4);
            }
        }
        glow(c, GEAR_X, GEAR_Y, 60 + 14 * tier, WHITE, 0.8F * alpha);
    }

    /** A shockwave ring and sparks from every strike. */
    private void burst(Canvas c, float t, int s, boolean biggest) {
        float k = t / (0.45F + 0.05F * tier);
        if (k < 1 && tier != 1) {
            float size = 24 + (90 + 34 * tier) * (1 - square(1 - k));
            c.sprite(Sprite.RING, GEAR_X, GEAR_Y, size, size, 0, BOLT[tier], effects * 0.8F * (1 - k), true);
        }
        int sparks = biggest ? 14 + 7 * tier : 8 + 3 * tier;
        for (int i = 0; i < sparks; i++) {
            float life = 0.5F + 0.6F * rnd(i, 61 + s);
            if (t > life) {
                continue;
            }
            float a = rnd(i, 71 + s) * 6.2832F;
            float speed = (45 + 90 * rnd(i, 81 + s)) * (0.8F + 0.12F * tier);
            float reach = speed * (1 - (float) Math.exp(-t * 3)) / 1.6F;
            float x = GEAR_X + reach * cos(a);
            float y = GEAR_Y + reach * sin(a) + 45 * t * t;
            float size = (5 + 6 * rnd(i, 91)) * (1 - t / life);
            c.sprite(i % 3 == 0 ? Sprite.STAR : Sprite.GLOW, x, y, size * (i % 3 == 0 ? 1.8F : 1), size * (i % 3 == 0 ? 1.8F : 1), t * 180, mix(BOLT[tier], WHITE, 0.4F), effects, true);
        }
    }

    /** Leftover charge running over the menu until the show ends. */
    private void crawl(Canvas c, float t, long now) {
        float alpha = fade(t, 0.05F, LENGTH[tier] * 0.8F, LENGTH[tier] * 0.55F) * (0.55F + 0.45F * sin(t * 9));
        int seed = (int) (now / 85);
        for (int i = 0; i < 1 + tier; i++) {
            float a = rnd(seed, 3 * i) * PANEL_W;
            float b = a + (rnd(seed, 3 * i + 1) - 0.5F) * 110;
            float y = rnd(seed, 3 * i + 2);
            boolean side = i % 2 == 1;
            float x0 = side ? (y < 0.5F ? 3 : PANEL_W - 3) : clamp(a / PANEL_W) * PANEL_W;
            float y0 = side ? a / PANEL_W * PANEL_H : (y < 0.5F ? 3 : 122);
            float x1 = side ? x0 : clamp(b / PANEL_W) * PANEL_W;
            float y1 = side ? clamp(b / PANEL_W) * PANEL_H : y0;
            if (Math.abs(x1 - x0) + Math.abs(y1 - y0) < 28) {
                continue;
            }
            bolt(c, seed * 13 + i, x0, y0, x1, y1, 0.55F + 0.08F * tier, BOLT[tier], alpha * 0.8F, 0);
        }
    }

    /** Common: the gear takes the flame of the candlelit pages. */
    private void candle(Canvas c, float t) {
        float a = fade(t, 0.35F, LENGTH[0], 0.8F);
        float flicker = 0.88F + 0.12F * sin(t * 17) * sin(t * 7.3F + 1);
        glow(c, GEAR_X, GEAR_Y, 104 * flicker, 0xFFA040, 0.75F * a);
        c.sprite(Sprite.FLAME, GEAR_X, GEAR_Y - 10, 64, 72 * flicker, 2.5F * sin(t * 6), 0xFF9A30, effects * 0.8F * a, true);
        c.sprite(Sprite.FLAME, GEAR_X, GEAR_Y - 4, 38, 48 * flicker, -3 * sin(t * 7), 0xFFE9A8, effects * 0.9F * a, true);
        for (int i = 0; i < 14; i++) {
            float k = (t * 0.7F + rnd(i, 5)) % 1;
            float x = GEAR_X + (rnd(i, 6) - 0.5F) * 44 + 5 * sin(k * 7 + i);
            glow(c, x, GEAR_Y + 14 - 58 * k, 4.5F * (1 - k * 0.6F), 0xFFC060, a * sin(k * 3.1416F));
        }
    }

    /** Rare: every strike hits like a drop on still water. */
    private void ripples(Canvas c, float t) {
        for (int s = 0; s < STRIKES[1].length; s++) {
            for (int i = 0; i < 4; i++) {
                float k = (t - STRIKES[1][s] - i * 0.17F) / 1.15F;
                if (k > 0 && k < 1) {
                    float size = 20 + 250 * (1 - square(1 - k));
                    float a = effects * (0.85F - 0.13F * i) * square(1 - k);
                    c.sprite(Sprite.RING, GEAR_X, GEAR_Y, size, size * 0.72F, 0, 0x4F9DFF, a, true);
                    c.sprite(Sprite.RING, GEAR_X, GEAR_Y, size * 0.97F, size * 0.70F, 0, 0xD8ECFF, a * 0.45F, true);
                }
            }
        }
    }

    /** Epic: the eye from the cover opens behind the gear, blinks once and closes. */
    private void eye(Canvas c, float t) {
        float open = smooth(t, 0.12F, 0.34F) * (1 - smooth(t, 1.25F, 1.34F) + smooth(t, 1.40F, 1.52F)) * (1 - smooth(t, 2.15F, 2.45F));
        float a = smooth(t, 0.05F, 0.2F) * (1 - smooth(t, 2.4F, 2.8F));
        glow(c, GEAR_X, GEAR_Y, 170, 0x7A2BFF, 0.7F * a);
        float at = open * 4;
        int frame = Math.min(3, (int) at);
        float part = at - frame;
        float size = 156 + 6 * sin(t * 3);
        c.sprite(Sprite.GLOW, GEAR_X, GEAR_Y, 190, 130 * open, 0, 0x07010F, 0.85F * a, false);
        c.sprite(Sprite.eye(frame), GEAR_X, GEAR_Y, size, size, 0, 0xC58CFF, effects * a * (1 - part), true);
        c.sprite(Sprite.eye(frame + 1), GEAR_X, GEAR_Y, size, size, 0, 0xC58CFF, effects * a * part, true);
        for (int i = 0; i < 2; i++) {
            // The slit, dark enough to frame the gear.
            c.sprite(Sprite.GLOW, GEAR_X, GEAR_Y, 34, 84 * open, 0, 0x050009, a, false);
        }
    }

    private void smoke(Canvas c, float t) {
        float a = fade(t, 0.5F, LENGTH[2], 1.0F);
        for (int i = 0; i < 22; i++) {
            float k = (t * 0.45F + rnd(i, 11)) % 1;
            float side = i % 2 == 0 ? -1 : 1;
            float x = GEAR_X + side * (30 + 66 * rnd(i, 12)) + 6 * sin(k * 5 + i);
            float size = 34 + 34 * k;
            c.sprite(Sprite.SMOKE, x, 22 + 175 * k * k, size, size, i * 50 + k * 60 * side, 0x7A35D8, effects * 0.42F * a * sin(k * 3.1416F), i % 3 == 0);
        }
    }

    /** Legendary: a sun climbs up behind the gear and its beams sweep over the menu. */
    private void sunrise(Canvas c, float t) {
        float rise = 1 - square(1 - clamp(t / 0.75F));
        float a = smooth(t, 0, 0.3F) * (1 - smooth(t, 2.9F, 3.8F));
        float y = GEAR_Y + 46 * (1 - rise);
        float turn = 24 * t;
        for (int i = 0; i < 12; i++) {
            float length = (i % 2 == 0 ? 150 : 104) * (0.35F + 0.65F * smooth(t, 0.55F, 1.1F));
            float angle = turn + i * 30;
            float rad = angle * 0.017453F;
            // The beam is bright at its foot, which sits on the sun.
            c.sprite(Sprite.BEAM, GEAR_X + sin(rad) * length / 2, y - cos(rad) * length / 2, 34, length, angle, 0xFFC040, effects * a * (0.42F + 0.14F * sin(t * 4 + i)), true);
        }
        glow(c, GEAR_X, y, 190, 0xFF9A10, 0.75F * a);
        c.sprite(Sprite.SUN, GEAR_X, y, 78, 78, -turn * 0.5F, 0xFFB52E, effects * 0.8F * a, true);
    }

    /** S Class: the panel breaks open around the gear, beats like a heart and seals shut. */
    private void cracks(Canvas c, float t) {
        float grow = 1 - square(1 - clamp(t / 0.5F));
        float seal = 1 - smooth(t, 3.3F, 4.2F);
        float reach = Math.min(grow, seal);
        float beat = beat(t);
        glow(c, GEAR_X, GEAR_Y, 130 + 50 * beat, 0xE01028, (0.35F + 0.5F * beat) * seal);
        for (int i = 0; i < 9; i++) {
            float a = (i + 0.7F * rnd(i, 31)) * 0.698F;
            float x = GEAR_X;
            float y = GEAR_Y;
            for (int j = 0; j < 9; j++) {
                float part = clamp(reach * 9 - j);
                if (part <= 0) {
                    break;
                }
                float dir = a + (rnd(i * 9 + j, 32) - 0.5F) * 1.3F;
                float length = (13 + 9 * rnd(i * 9 + j, 33)) * part;
                float nx = x + cos(dir) * length;
                float ny = y + sin(dir) * length;
                if (nx < 6 || nx > PANEL_W - 6 || ny < 6 || ny > PANEL_H - 6) {
                    break;
                }
                float width = (4.2F - 0.32F * j) * (0.4F + 0.6F * seal);
                line(c, x, y, nx, ny, width * 1.9F, 0x140004, 0.95F, false);
                line(c, x, y, nx, ny, width * 3.4F, 0xFF1C2C, effects * (0.35F + 0.5F * beat), true);
                line(c, x, y, nx, ny, width * 0.8F, 0xFFB45A, effects * (0.65F + 0.35F * beat), true);
                x = nx;
                y = ny;
            }
        }
    }

    private static final float[] BEATS = {0.55F, 1.75F, 2.55F, 3.35F};

    /** Matches the double heartbeats in the sound. */
    private static float beat(float t) {
        float v = 0;
        for (float at : BEATS) {
            float a = t - at;
            if (a >= 0) {
                v = Math.max(v, (float) Math.exp(-a * 6));
            }
            if (a >= 0.22F) {
                v = Math.max(v, 0.75F * (float) Math.exp(-(a - 0.22F) * 6));
            }
        }
        return v;
    }

    /** God: runes swirl around the gear until the last strike drives them into it. */
    private void runes(Canvas c, float t) {
        float last = STRIKES[5][4];
        float in = smooth(t, last - 0.28F, last + 0.06F);
        if (in < 1) {
            for (int i = 0; i < 16; i++) {
                float tilt = rnd(i, 41) * 3.1416F;
                float spin = (i % 2 == 0 ? 1 : -1) * (3.2F + 2.2F * rnd(i, 42)) * t + i * 2.4F;
                float size = (34 + 46 * rnd(i, 43)) * smooth(t, 0, 0.45F) * (1 - in);
                float u = size * cos(spin);
                float v = size * 0.42F * sin(spin);
                float depth = 0.7F + 0.3F * sin(spin);
                float x = GEAR_X + u * cos(tilt) - v * sin(tilt);
                float y = GEAR_Y + u * sin(tilt) + v * cos(tilt);
                glow(c, x, y, 20 * depth, BOLT[5], 0.45F);
                c.sprite(Sprite.rune(i), x, y, 15 * depth, 15 * depth, 0, 0xC9FCFF, effects * 0.9F * depth, true);
            }
        }
        float after = t - last;
        if (after > 0) {
            // What is left: a quiet pulse of the book's own light.
            float a = 1 - smooth(after, 1.2F, 3.0F);
            glow(c, GEAR_X, GEAR_Y, 70 + 8 * sin(after * 5), BOLT[5], 0.7F * a);
            for (int i = 0; i < 3; i++) {
                float k = (after - 0.16F * i) / 0.95F;
                if (k > 0 && k < 1) {
                    float size = 30 + 420 * (1 - square(1 - k));
                    c.sprite(Sprite.RING, GEAR_X, GEAR_Y, size, size, 0, 0x9FF8FF, effects * 0.7F * square(1 - k), true);
                }
            }
        }
    }

    // ---- failure ----

    private void drawFail(Canvas c, float t, boolean destroyed) {
        // The spell circle breaks into pieces.
        for (int ring = 0; ring < 2; ring++) {
            int pieces = ring == 0 ? 22 : 14;
            float radius = ring == 0 ? 30 : 20;
            for (int i = 0; i < pieces; i++) {
                float a = 6.2832F * i / pieces;
                float fly = (18 + 60 * rnd(i, 51 + ring)) * (1 - (float) Math.exp(-t * 4));
                float x = GEAR_X + (radius + fly) * cos(a);
                float y = GEAR_Y + (radius + fly) * sin(a) + 70 * t * t;
                float turn = a * 57.296F + 90 + (rnd(i, 53) - 0.5F) * 700 * t;
                float alpha = 1 - smooth(t, 0.4F, 1.1F);
                c.sprite(Sprite.LINE, x, y, 11, 6, turn, RED, alpha, true);
                c.sprite(Sprite.LINE, x, y, 9, 2, turn, 0xFFD0D0, alpha * 0.8F, true);
            }
        }
        for (int i = 0; i < 6; i++) {
            float a = i * 1.05F + 0.4F;
            float fly = 12 + (35 + 40 * rnd(i, 55)) * (1 - (float) Math.exp(-t * 3));
            c.sprite(Sprite.rune(i), GEAR_X + fly * cos(a), GEAR_Y + fly * sin(a) + 90 * t * t, 13, 13, (rnd(i, 56) - 0.5F) * 400 * t, RED, effects * (1 - smooth(t, 0.35F, 0.95F)), true);
        }
        for (int i = 0; i < 9; i++) {
            float a = rnd(i, 57) * 6.2832F;
            float d = 26 * (1 - (float) Math.exp(-t * 2.5F));
            float size = 18 + 34 * t;
            c.sprite(Sprite.SMOKE, GEAR_X + d * cos(a), GEAR_Y + d * sin(a) - 16 * t, size, size, i * 40 + 40 * t, 0x2B2030, effects * 0.6F * (1 - smooth(t, 0.2F, 1.4F)), false);
        }
        float k = t / 0.35F;
        if (k < 1) {
            glow(c, GEAR_X, GEAR_Y, 40 + 70 * k, RED, 1 - k);
        }
        float light = flash * 0.22F * (float) Math.exp(-t * 9);
        if (light > 0.01F) {
            c.sprite(Sprite.SOLID, PANEL_W / 2, PANEL_H / 2, PANEL_W, PANEL_H, 0, RED, light, true);
        }
        if (destroyed) {
            burn(c, t);
        }
    }

    /** The last attempt is gone: the book goes up in flames in its slot. */
    private void burn(Canvas c, float t) {
        float a = smooth(t, 0, 0.12F) * (1 - smooth(t, 0.55F, 1.2F));
        glow(c, BOOK_X, GEAR_Y, 60, 0xFF6A18, a);
        for (int i = 0; i < 6; i++) {
            // Three broad tongues with a hotter one inside each.
            boolean core = i > 2;
            float x = BOOK_X + (i % 3 - 1) * 5.5F;
            float h = ((i % 3 == 1 ? 36 : 25) + 6 * sin(t * 19 + i % 3 * 2)) * (0.4F + 0.6F * a) * (core ? 0.6F : 1);
            c.sprite(Sprite.FLAME, x, GEAR_Y + 10 - h / 2, core ? 18 : 34, h, 6 * sin(t * 11 + i % 3), core ? 0xFFD870 : 0xFF5A10, effects * a * (core ? 0.8F : 0.7F), true);
        }
        for (int i = 0; i < 12; i++) {
            float up = (28 + 30 * rnd(i, 65)) * (1 - (float) Math.exp(-t * 2.6F));
            float x = BOOK_X + (rnd(i, 66) - 0.5F) * (18 + 50 * t) + 4 * sin(t * 6 + i);
            float y = GEAR_Y - up + 55 * t * t;
            float burnt = smooth(t, 0.1F + 0.4F * rnd(i, 67), 0.9F);
            float size = 9 * (1 - 0.6F * burnt);
            float alpha = effects * (1 - smooth(t, 0.8F, 1.45F));
            c.sprite(Sprite.page(i), x, y, size * Math.max(0.3F, Math.abs(cos(t * 8 + i))), size, i * 60 + 260 * t, mix(0xF0C080, 0x1C1618, burnt), alpha, false);
            if (burnt < 1) {
                glow(c, x, y, 7, 0xFF7020, (1 - burnt) * a);
            }
        }
    }

    // ---- drawing helpers ----

    private void glow(Canvas c, float x, float y, float size, int rgb, float alpha) {
        c.sprite(Sprite.GLOW, x, y, size, size, 0, rgb, effects * alpha, true);
    }

    private static void line(Canvas c, float x0, float y0, float x1, float y1, float width, int rgb, float alpha, boolean glow) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        // The sprite's soft edge is wider than the line it shows.
        c.sprite(Sprite.LINE, (x0 + x1) / 2, (y0 + y1) / 2, length + width * 0.5F, width * 2, (float) Math.toDegrees(Math.atan2(dy, dx)), rgb, alpha, glow);
    }

    /** A jagged bolt with side branches: coloured glow around a white core. */
    private void bolt(Canvas c, int seed, float x0, float y0, float x1, float y1, float width, int rgb, float strength, int branches) {
        float alpha = Math.min(1, lightning * strength);
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (alpha < 0.02F || length < 2) {
            return;
        }
        int steps = Math.max(4, Math.min(20, (int) (length / 9)));
        float px = x0;
        float py = y0;
        float drift = 0;
        for (int i = 1; i <= steps; i++) {
            float k = i / (float) steps;
            drift += (rnd(seed, i) - 0.5F) * 11;
            float off = i == steps ? 0 : drift * Math.min(1, (1 - k) * 3) + (rnd(seed, i + 40) - 0.5F) * 5;
            float x = x0 + dx * k - dy / length * off;
            float y = y0 + dy * k + dx / length * off;
            line(c, px, py, x, y, width * 6.5F, rgb, alpha * 0.22F, true);
            line(c, px, py, x, y, width * 2.4F, rgb, alpha * 0.75F, true);
            line(c, px, py, x, y, width * 0.9F, WHITE, alpha, true);
            if (branches > 0 && i > 1 && i < steps - 1 && rnd(seed, i + 80) < branches / (float) steps * 1.4F) {
                float a = (float) Math.atan2(dy, dx) + (rnd(seed, i + 120) < 0.5F ? -1 : 1) * (0.5F + 0.5F * rnd(seed, i + 160));
                float reach = length * (0.16F + 0.2F * rnd(seed, i + 200));
                bolt(c, seed * 5 + i, x, y, x + reach * cos(a), y + reach * sin(a), width * 0.55F, rgb, strength * 0.7F, 0);
            }
            px = x;
            py = y;
        }
    }

    private static float fade(float t, float in, float end, float out) {
        return smooth(t, 0, in) * (1 - smooth(t, end - out, end));
    }

    static float smooth(float v, float from, float to) {
        float k = clamp((v - from) / (to - from));
        return k * k * (3 - 2 * k);
    }

    /** 0 to 1 with a small overshoot. */
    static float pop(float k) {
        float q = k - 1;
        return 1 + 2.7F * q * q * q + 1.7F * q * q;
    }

    static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    static float square(float v) {
        return v * v;
    }

    static float sin(float v) {
        return (float) Math.sin(v);
    }

    static float cos(float v) {
        return (float) Math.cos(v);
    }

    static int mix(int a, int b, float k) {
        int r = (int) ((a >> 16 & 255) * (1 - k) + (b >> 16 & 255) * k);
        int g = (int) ((a >> 8 & 255) * (1 - k) + (b >> 8 & 255) * k);
        int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return r << 16 | g << 8 | bl;
    }

    /** Steady pseudo-random number from 0 to 1. */
    static float rnd(int a, int b) {
        int h = a * 0x9E3779B1 ^ b * 0x85EBCA6B;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h = (h ^ h >>> 12) * 0x297A2D39;
        return ((h ^ h >>> 15) & 0xFFFFFF) / (float) 0x1000000;
    }
}
