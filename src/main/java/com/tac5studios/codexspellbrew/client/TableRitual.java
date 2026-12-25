package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.table.ArcaneTableMenu;
import com.tac5studios.codexspellbrew.Tier;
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
 * The Arcane Table's show: the shard dissolves into the rune circle and rises into the book, or fades to ash.
 * A book that ascends gets a small show in its new tier's style. Panel coordinates.
 */
final class TableRitual {
    private enum Phase { IDLE, CHANNEL, INFUSED, ASCENDED, FAILED }

    private static final float CIRCLE_X = 66;
    private static final float CIRCLE_Y = 52;
    private static final float SHARD_Y = 100;
    private static final float GEMS_X = 182;
    private static final float GEMS_Y = 70;
    // The left page, so cracks stay on the paper.
    private static final float PAGE_LEFT = 12;
    private static final float PAGE_RIGHT = 120;
    private static final float PAGE_TOP = 8;
    private static final float PAGE_BOTTOM = 112;
    private static final int WHITE = 0xFFFFFF;

    private Phase phase = Phase.IDLE;
    private long start;
    private float channelSeconds = 1.8F;
    private boolean lastShard;
    private boolean tierUp;
    private Tier tier = Tier.COMMON;
    private int color = WHITE;
    float effects = 1;

    void channel(int rgb, int ticks, boolean lastShard, long now) {
        color = rgb;
        channelSeconds = Math.max(0.05F, ticks / 20F);
        this.lastShard = lastShard;
        phase = Phase.CHANNEL;
        start = now;
    }

    void finish(int outcome, Tier tier, long now) {
        phase = switch (outcome) {
            case ArcaneTableMenu.FAILED -> Phase.FAILED;
            case ArcaneTableMenu.INFUSED -> Phase.INFUSED;
            default -> Phase.ASCENDED;
        };
        if (phase != Phase.FAILED) {
            color = tier.color().getValue();
        }
        this.tier = tier;
        tierUp = outcome == ArcaneTableMenu.TIER_UP;
        start = now;
    }

    void stop() {
        phase = Phase.IDLE;
    }

    /** How long the ending shows, in seconds. */
    float length() {
        if (phase != Phase.ASCENDED) {
            return 1.6F;
        }
        float full = switch (tier) {
            case LEGENDARY -> 3.2F;
            case S_CLASS, GOD -> 3.8F;
            case EPIC -> 2.8F;
            default -> 2.4F;
        };
        return tierUp ? full : full / ArcaneTableMenu.LEVEL_PITCH;
    }

    private float seconds(long now) {
        // A level step plays faster, like its sound.
        return (now - start) / 1000F * (phase == Phase.ASCENDED && !tierUp ? ArcaneTableMenu.LEVEL_PITCH : 1);
    }

    private float channeling(long now) {
        return phase == Phase.CHANNEL ? clamp(seconds(now) / channelSeconds) : 0;
    }

    float shardScale(long now) {
        return phase == Phase.CHANNEL && lastShard ? 1 - smooth(channeling(now), 0.02F, 0.6F) : 1;
    }

    float bookScale(long now) {
        float t = seconds(now);
        return switch (phase) {
            case CHANNEL -> 1 + 0.12F * channeling(now) + 0.04F * sin(now / 60F) * channeling(now);
            case INFUSED -> 1 + 0.35F * (float) Math.exp(-t * 6);
            case ASCENDED -> t < 0.12F ? 1 : 0.4F + 0.6F * pop(clamp((t - 0.12F) / 0.45F)) + 0.5F * (float) Math.exp(-t * 4);
            case FAILED -> 1 - 0.2F * (float) Math.exp(-t * 7) * Math.abs(sin(t * 26));
            default -> 1;
        };
    }

    /** How far the book hangs above its slot. */
    float bookLift(long now) {
        return 1.2F * sin(now / 520F) - 2F * channeling(now);
    }

    /** Degrees a second. */
    float spin(long now) {
        float t = seconds(now);
        return switch (phase) {
            case CHANNEL -> 28 + 560 * square(channeling(now));
            case INFUSED, ASCENDED -> 28 + 520 * (float) Math.exp(-t * 2);
            case FAILED -> 28 * smooth(t, 0.3F, 1.4F);
            default -> 28;
        };
    }

    /** 1 is the circle in full colour, 0 a dead grey one. */
    float life(long now) {
        return phase == Phase.FAILED ? 0.25F + 0.75F * smooth(seconds(now), 0.35F, 1.4F) : 1;
    }

    /** On the circle, under the book. */
    void drawBehind(Canvas c, long now) {
        // The bright circle would swallow the book without a little dark behind it.
        for (int i = 0; i < 2; i++) {
            c.sprite(Sprite.GLOW, CIRCLE_X, CIRCLE_Y, 46, 46, 0, 0x08040F, 0.85F, false);
        }
        float p = channeling(now);
        if (p > 0) {
            glow(c, CIRCLE_X, CIRCLE_Y, 40 + 40 * p, color, 0.9F * p);
            for (int i = 0; i < 6; i++) {
                float a = now / 420F + i * 1.047F;
                float r = 25 - 9 * p;
                c.sprite(Sprite.rune(i), CIRCLE_X + r * cos(a), CIRCLE_Y + r * sin(a), 11, 11, 0, mix(color, WHITE, 0.55F), effects * smooth(p, 0, 0.3F), true);
            }
        } else if (phase == Phase.ASCENDED) {
            float t = seconds(now);
            // A level step shows the same thing smaller.
            float size = tierUp ? 1 : 0.72F;
            glow(c, CIRCLE_X, CIRCLE_Y, 74, color, smooth(t, 0, 0.15F) * (1 - smooth(t, 1.3F, 2.3F)));
            switch (tier) {
                case RARE -> ripples(c, t, size);
                case EPIC -> eye(c, t, size);
                case LEGENDARY -> sunrise(c, t, size);
                case S_CLASS, GOD -> cracks(c, t, size);
                default -> {
                }
            }
        }
    }

    /** Over everything but the tooltip. */
    void drawFront(Canvas c, long now) {
        float t = seconds(now);
        switch (phase) {
            case CHANNEL -> drawChannel(c, channeling(now));
            case INFUSED -> {
                ending(c, t, 18);
                toGems(c, t);
            }
            case ASCENDED -> {
                ending(c, t, tierUp ? 18 + 8 * tier.ordinal() : 16);
                switch (tier) {
                    case RARE -> droplets(c, t);
                    case EPIC -> smoke(c, t);
                    case LEGENDARY -> sparks(c, t);
                    case S_CLASS, GOD -> embers(c, t);
                    default -> {
                    }
                }
            }
            case FAILED -> drawFail(c, t);
            default -> {
            }
        }
    }

    /** The shard comes apart into sparks that swirl once around the circle and sink into the book. */
    private void drawChannel(Canvas c, float p) {
        glow(c, CIRCLE_X, SHARD_Y, 30, color, 0.8F * sin(clamp(p * 1.4F) * 3.1416F));
        for (int i = 0; i < 54; i++) {
            float k = (p - 0.58F * rnd(i, 1)) / (0.34F + 0.08F * rnd(i, 2));
            if (k <= 0 || k >= 1) {
                continue;
            }
            for (int trail = 2; trail >= 0; trail--) {
                float q = Math.max(0, k - trail * 0.04F);
                float pull = q * q * (3 - 2 * q);
                float angle = 1.5708F + (rnd(i, 3) - 0.5F) * 0.5F + pull * (4 + 3 * rnd(i, 4)) * (i % 2 == 0 ? 1 : -1);
                float radius = (SHARD_Y - CIRCLE_Y) * (1 - pull);
                float size = (trail == 0 ? 8 + 5 * rnd(i, 5) : 5 - trail) * (1 - 0.5F * pull);
                boolean rune = i % 5 == 0 && trail == 0;
                c.sprite(trail > 0 ? Sprite.GLOW : rune ? Sprite.rune(i) : Sprite.STAR, CIRCLE_X + radius * cos(angle), CIRCLE_Y + radius * sin(angle), size, size,
                        rune ? 0 : q * 220, mix(color, WHITE, trail == 0 ? 0.5F : 0), effects * Math.min(1, q * 7) / (1 + trail), true);
            }
        }
        glow(c, CIRCLE_X, CIRCLE_Y, 16 + 26 * p * p, WHITE, 0.7F * p * p);
    }

    private void ending(Canvas c, float t, int sparks) {
        for (int i = 0; i < (phase == Phase.ASCENDED ? 3 : 1); i++) {
            float k = (t - i * 0.16F) / 0.7F;
            if (k > 0 && k < 1) {
                float size = 16 + (phase == Phase.ASCENDED ? 130 : 70) * (1 - square(1 - k));
                c.sprite(Sprite.RING, CIRCLE_X, CIRCLE_Y, size, size, 0, mix(color, WHITE, 0.2F), effects * square(1 - k), true);
            }
        }
        glow(c, CIRCLE_X, CIRCLE_Y, 90, WHITE, 0.9F * (float) Math.exp(-t * 7));
        for (int i = 0; i < sparks; i++) {
            float life = 0.6F + 0.7F * rnd(i, 21);
            if (t < life) {
                float a = rnd(i, 22) * 6.2832F;
                float reach = (22 + 48 * rnd(i, 23)) * (1 - (float) Math.exp(-t * 3.4F));
                boolean rune = i % 6 == 0;
                float size = (rune ? 12 : 9) * (1 - t / life);
                c.sprite(rune ? Sprite.rune(i) : Sprite.STAR, CIRCLE_X + reach * cos(a), CIRCLE_Y + reach * sin(a) - 14 * t, size, size, rune ? 0 : t * 200, mix(color, WHITE, 0.45F), effects, true);
            }
        }
    }

    /** Infused light crosses to the other page and fills the gems. */
    private void toGems(Canvas c, float t) {
        for (int i = 0; i < 20; i++) {
            float k = (t - 0.05F - i * 0.016F) / 0.5F;
            if (k > 0 && k < 1) {
                float x = CIRCLE_X + (GEMS_X - 48 + i * 5 - CIRCLE_X) * k * k;
                float y = CIRCLE_Y + (GEMS_Y - CIRCLE_Y) * k - 26 * sin(k * 3.1416F);
                c.sprite(Sprite.STAR, x, y, 9, 9, k * 200, mix(color, WHITE, 0.5F), effects, true);
                glow(c, x, y, 8, color, 0.7F);
            }
        }
    }

    private void drawFail(Canvas c, float t) {
        for (int i = 0; i < 8; i++) {
            float a = rnd(i, 31) * 6.2832F;
            float d = 16 * (1 - (float) Math.exp(-t * 2.4F));
            float size = 16 + 22 * t;
            c.sprite(Sprite.SMOKE, CIRCLE_X + d * cos(a), CIRCLE_Y + d * sin(a) - 12 * t, size, size, i * 45 + 40 * t, 0x2A2230, effects * 0.65F * (1 - smooth(t, 0.2F, 1.4F)), false);
        }
        for (int i = 0; i < 16; i++) {
            float a = rnd(i, 33) * 6.2832F;
            float reach = (12 + 26 * rnd(i, 34)) * (1 - (float) Math.exp(-t * 4));
            float alpha = 1 - smooth(t, 0.35F, 1.1F);
            c.sprite(Sprite.LINE, CIRCLE_X + reach * cos(a), CIRCLE_Y + reach * sin(a) + 44 * t * t, 6, 4, rnd(i, 35) * 360 + 400 * t, mix(color, 0x777080, smooth(t, 0, 0.6F)), effects * alpha, true);
        }
    }

    /** Rare: rings run out over the page as if the book had dropped into still water. */
    private void ripples(Canvas c, float t, float size) {
        for (int i = 0; i < 5; i++) {
            float k = (t - 0.07F - i * 0.2F) / 1.2F;
            if (k > 0 && k < 1) {
                float d = size * (18 + 116 * (1 - square(1 - k)));
                float a = effects * (0.95F - 0.12F * i) * square(1 - k);
                c.sprite(Sprite.RING, CIRCLE_X, CIRCLE_Y, d, d, 0, 0x4F9DFF, a, true);
                c.sprite(Sprite.RING, CIRCLE_X, CIRCLE_Y, d * 0.95F, d * 0.95F, 0, 0xD8ECFF, a * 0.5F, true);
            }
        }
    }

    private void droplets(Canvas c, float t) {
        for (int i = 0; i < 16; i++) {
            float k = (t - 0.1F - 0.7F * rnd(i, 41)) / 0.9F;
            if (k > 0 && k < 1) {
                float a = rnd(i, 42) * 6.2832F;
                float r = 14 + 26 * rnd(i, 43) * k;
                float y = CIRCLE_Y + r * sin(a) - 30 * k + 38 * k * k;
                c.sprite(Sprite.GLOW, CIRCLE_X + r * cos(a), y, 4.5F, 7, 0, 0x9CCBFF, effects * (1 - k), true);
            }
        }
    }

    /** Epic: the eye from the cover opens around the book, blinks once and closes. */
    private void eye(Canvas c, float t, float size) {
        float open = smooth(t, 0.34F, 0.55F) * (1 - smooth(t, 1.3F, 1.39F) + smooth(t, 1.45F, 1.57F)) * (1 - smooth(t, 2.1F, 2.4F));
        float a = smooth(t, 0.2F, 0.4F) * (1 - smooth(t, 2.3F, 2.7F));
        float d = 78 * size;
        c.sprite(Sprite.GLOW, CIRCLE_X, CIRCLE_Y, d * 1.25F, d * 0.85F * open, 0, 0x07010F, 0.9F * a, false);
        float at = open * 4;
        int frame = Math.min(3, (int) at);
        c.sprite(Sprite.eye(frame), CIRCLE_X, CIRCLE_Y, d, d, 0, 0xC58CFF, effects * a * (1 - at + frame), true);
        c.sprite(Sprite.eye(frame + 1), CIRCLE_X, CIRCLE_Y, d, d, 0, 0xC58CFF, effects * a * (at - frame), true);
        c.sprite(Sprite.GLOW, CIRCLE_X, CIRCLE_Y, 26, 48 * open, 0, 0x050009, a, false);
    }

    private void smoke(Canvas c, float t) {
        float a = smooth(t, 0.3F, 0.7F) * (1 - smooth(t, 1.9F, 2.7F));
        for (int i = 0; i < 16; i++) {
            float k = (t * 0.55F + rnd(i, 45)) % 1;
            float angle = i * 0.3927F + t * 0.8F;
            float r = 32 + 7 * rnd(i, 46);
            float d = 13 + 13 * k;
            c.sprite(Sprite.SMOKE, CIRCLE_X + r * cos(angle), CIRCLE_Y + r * sin(angle) - 13 * k, d, d, i * 50 + 60 * k, 0x7A35D8, effects * 0.6F * a * sin(k * 3.1416F), i % 3 == 0);
        }
    }

    /** Legendary: a sun rises behind the book and its beams reach over both pages. */
    private void sunrise(Canvas c, float t, float size) {
        float a = smooth(t, 0, 0.25F) * (1 - smooth(t, 2.3F, 3.1F));
        float wide = 0.45F + 0.55F * smooth(t, 0.5F, 0.85F);
        for (int i = 0; i < 12; i++) {
            float length = size * wide * (i % 2 == 0 ? 92 : 62);
            float angle = 26 * t + i * 30;
            float rad = angle * 0.017453F;
            c.sprite(Sprite.BEAM, CIRCLE_X + sin(rad) * length / 2, CIRCLE_Y - cos(rad) * length / 2, 19, length, angle, 0xFFB52E, effects * a * (0.62F + 0.16F * sin(t * 4 + i)), true);
        }
        glow(c, CIRCLE_X, CIRCLE_Y, 100 * size, 0xFF9A10, 0.8F * a);
        c.sprite(Sprite.SUN, CIRCLE_X, CIRCLE_Y, 56 * size, 56 * size, -14 * t, 0xFFB52E, effects * 0.85F * a, true);
        // The dark the book needs to stand out against its own sun.
        c.sprite(Sprite.GLOW, CIRCLE_X, CIRCLE_Y, 32, 34, 0, 0x2A1400, 0.8F * a, false);
    }

    private void sparks(Canvas c, float t) {
        for (int i = 0; i < 40; i++) {
            float k = (t - 0.55F - 0.9F * rnd(i, 47)) / 1.2F;
            if (k > 0 && k < 1) {
                float a = -1.5708F + (rnd(i, 48) - 0.5F) * 2.6F;
                float v = 34 + 40 * rnd(i, 49);
                float d = 3 + 5 * rnd(i, 50);
                c.sprite(Sprite.STAR, CIRCLE_X + v * k * cos(a), CIRCLE_Y + v * k * sin(a) + 62 * k * k, d, d, 200 * k, i % 3 == 0 ? 0xFFF3C4 : 0xFFC040, effects * (1 - k * k), true);
            }
        }
    }

    private static final float[] BEATS = {0, 0.5F, 1.3F, 2.1F, 2.9F};

    /** S Class: matches the heartbeats in the sound. */
    private static float beat(float t) {
        float v = 0;
        for (float at : BEATS) {
            for (int i = 0; i < 2; i++) {
                float a = t - at - i * 0.2F;
                if (a >= 0 && (at > 0 || i == 0)) {
                    v = Math.max(v, (1 - 0.25F * i) * (float) Math.exp(-a * 7));
                }
            }
        }
        return v;
    }

    /** How far the menu jumps with each heartbeat, in pixels. */
    float shake(long now) {
        float t = seconds(now);
        return phase == Phase.ASCENDED && tier == Tier.S_CLASS && t < 3.6F ? effects * (tierUp ? 1.8F : 0.9F) * beat(t) * sin(t * 70) : 0;
    }

    /** S Class: burning cracks tear out of the circle, glow with every heartbeat and seal again. */
    private void cracks(Canvas c, float t, float size) {
        float beat = beat(t);
        float seal = 1 - smooth(t, 2.9F, 3.6F);
        float reach = Math.min(1 - square(1 - clamp(t / 0.55F)), seal) * size;
        glow(c, CIRCLE_X, CIRCLE_Y, 88 + 34 * beat, 0xE01028, (0.35F + 0.6F * beat) * seal);
        for (int i = 0; i < 11; i++) {
            float a = (i + 0.6F * rnd(i, 51)) * 0.571F;
            float x = CIRCLE_X + 17 * cos(a);
            float y = CIRCLE_Y + 17 * sin(a);
            for (int j = 0; j < 6; j++) {
                float part = clamp(reach * 6 - j);
                if (part <= 0) {
                    break;
                }
                float dir = a + (rnd(i * 6 + j, 52) - 0.5F) * 1.2F;
                float length = (6 + 6 * rnd(i * 6 + j, 53)) * part;
                float nx = x + cos(dir) * length;
                float ny = y + sin(dir) * length;
                if (nx < PAGE_LEFT || nx > PAGE_RIGHT || ny < PAGE_TOP || ny > PAGE_BOTTOM) {
                    break;
                }
                float width = (1.9F - 0.27F * j) * (0.4F + 0.6F * seal);
                line(c, x, y, nx, ny, width * 1.5F, 0x140004, 0.95F, false);
                line(c, x, y, nx, ny, width * 3.2F, 0xFF1C2C, effects * (0.35F + 0.6F * beat), true);
                line(c, x, y, nx, ny, width * 0.55F, 0xFFC87A, effects * (0.6F + 0.4F * beat), true);
                x = nx;
                y = ny;
            }
        }
    }

    private void embers(Canvas c, float t) {
        float a = smooth(t, 0.4F, 0.9F) * (1 - smooth(t, 2.8F, 3.7F));
        for (int i = 0; i < 34; i++) {
            float k = (t * 0.6F + rnd(i, 54)) % 1;
            float x = CIRCLE_X + (rnd(i, 55) - 0.5F) * 84 + 4 * sin(k * 8 + i);
            float d = (3 + 4 * rnd(i, 56)) * (1 - 0.6F * k);
            glow(c, x, CIRCLE_Y + 42 - 84 * k, d, i % 3 == 0 ? 0xFFB45A : 0xFF3A2A, a * sin(k * 3.1416F));
        }
    }

    /** One light circles the book for each of its levels. */
    void orbits(Canvas c, int level, int rgb, long now) {
        float dim = 1 - channeling(now);
        for (int i = 0; i < level; i++) {
            float a = now / 900F + i * 6.2832F / level;
            float x = CIRCLE_X + 20 * cos(a);
            float y = CIRCLE_Y + 20 * sin(a);
            glow(c, x, y, 11, rgb, dim);
            c.sprite(Sprite.STAR, x, y, 7, 7, now / 12F % 360, mix(rgb, WHITE, 0.6F), dim, true);
        }
    }

    private static void line(Canvas c, float x0, float y0, float x1, float y1, float width, int rgb, float alpha, boolean glow) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        c.sprite(Sprite.LINE, (x0 + x1) / 2, (y0 + y1) / 2, length + width, width * 2, (float) Math.toDegrees(Math.atan2(dy, dx)), rgb, alpha, glow);
    }

    private void glow(Canvas c, float x, float y, float size, int rgb, float alpha) {
        c.sprite(Sprite.GLOW, x, y, size, size, 0, rgb, effects * alpha, true);
    }
}
