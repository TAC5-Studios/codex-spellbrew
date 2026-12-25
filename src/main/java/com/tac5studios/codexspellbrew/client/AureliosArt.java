package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.client.DragonArt.Layer;
import com.tac5studios.codexspellbrew.wish.StarItem;
import com.tac5studios.codexspellbrew.wish.StarHoard;
import com.tac5studios.codexspellbrew.wish.Summoning;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Aurelios, the 7-Star Dragon: the stars rise and circle, an aurora opens, and he takes shape out of starlight.
 * Measured from the spot the stars were called at, with him in front of whoever called.
 */
final class AureliosArt {
    /**
     * @param time  ticks since the stars were called
     * @param gone  ticks since he started to leave, below 0 while he stays
     * @param yaw   which way the caller looked
     * @param quiet strength of the effects, 0 to 1
     */
    record Moment(double time, double gone, double yaw, double quiet) {
    }

    private static final double TAU = Math.PI * 2;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int DEEP = 0x1D1750;
    private static final int HIDE = 0x4A42C8;
    private static final int RIM = 0xA9B4FF;
    private static final int LIGHT = 0xC9D6FF;
    private static final int AQUA = 0x7FEFFF;
    private static final int[] RUNES = {0, 3, 4, 7, 0, 3, 4};
    private static final int STEPS = 150;
    private static final int SIDES = 10;
    private static final int GLITTER = 560;
    private static final double SKULL = 3.7;

    private final DragonArt art;
    private final DragonArt.Brush brush;
    private final Vec3 eye;
    private final Layer layer;
    private final Moment now;
    private final Vec3 front;
    private final Vec3 right;

    private final Vec3[] spine = new Vec3[STEPS + 1];
    private final Vec3[] tops = new Vec3[STEPS + 1];
    private final Vec3[] flanks = new Vec3[STEPS + 1];
    private final double[] wide = new double[STEPS + 1];

    private AureliosArt(Moment now, Layer layer, DragonArt.Brush brush) {
        this.now = now;
        this.layer = layer;
        this.brush = brush;
        art = new DragonArt(brush);
        eye = brush.eye();
        front = DragonArt.facing(now.yaw);
        right = new Vec3(-front.z, 0, front.x);
    }

    static void draw(Moment now, Layer layer, DragonArt.Brush brush) {
        AureliosArt a = new AureliosArt(now, layer, brush);
        a.body();
        a.aurora();
        a.ground();
        a.stars();
    }

    private Vec3 place(double ahead, double side, double up) {
        return front.scale(ahead).add(right.scale(side)).add(0, up, 0);
    }

    /** From his own line, where x is ahead, y up and z right. */
    private Vec3 world(Vec3 p) {
        return front.scale(p.x).add(right.scale(p.z)).add(0, p.y, 0);
    }

    private static double clamp(double v) {
        return Mth.clamp(v, 0, 1);
    }

    private double leaving() {
        return Math.max(0, now.gone);
    }

    // The sky

    private void aurora() {
        double open = DragonArt.ease((now.time - 45) / 90) * (1 - DragonArt.ease((leaving() - 45) / 60)) * now.quiet;
        if (layer != Layer.GLOW || open <= 0) {
            return;
        }
        int steps = 46;
        for (int curtain = 0; curtain < 5; curtain++) {
            double spread = 40 + curtain * 8;
            double base = 36 + curtain * 6;
            double drift = now.time * (0.0016 + curtain * 0.0004) * (curtain % 2 == 0 ? 1 : -1);
            double start = curtain * 1.35 + drift;
            Vec3 before = null;
            for (int i = 0; i <= steps; i++) {
                double k = i / (double) steps;
                double angle = start + k * 2.5;
                double wave = Math.sin(k * 11 + now.time * 0.021 + curtain * 2) * 4.5 + Math.sin(k * 23 - now.time * 0.034) * 1.8;
                Vec3 here = place(12, 0, 0).add(DragonArt.around(angle, spread + wave, base + Math.sin(k * 7 + now.time * 0.012 + curtain) * 3));
                if (before != null) {
                    double ends = Math.min(1, Math.min(k, 1 - k) * 5);
                    double ripple = 0.55 + 0.45 * Math.sin(k * 17 - now.time * 0.06 + curtain * 1.7);
                    double tall = (27 + 7 * Math.sin(k * 9 + curtain + now.time * 0.015)) * (0.35 + 0.65 * open);
                    int color = band(curtain * 0.2 + k * 0.45 + now.time * 0.0006);
                    // The tops lean outwards, so they fan out when seen from below.
                    Vec3 a = before.add(before.subtract(place(12, 0, before.y)).normalize().scale(7)).add(0, tall, 0);
                    Vec3 b = here.add(here.subtract(place(12, 0, here.y)).normalize().scale(7)).add(0, tall, 0);
                    brush.quad(before, here, b, a, "aurora", color, 0.95 * open * ends * ripple);
                }
                before = here;
            }
        }
    }

    /** The aurora's own colours: green into aqua into violet and back. */
    private static int band(double k) {
        int[] colors = {0x39FF9C, 0x3CE8FF, 0x6F7CFF, 0xC45CFF, 0x5CB8FF};
        double p = Mth.positiveModulo(k, 1.0) * colors.length;
        int i = (int) p;
        return DragonArt.mix(colors[i % colors.length], colors[(i + 1) % colors.length], p - i);
    }

    /** One of the seven colours, or anything between them. */
    private static int hue(double k) {
        double p = Mth.positiveModulo(k, 1.0) * StarHoard.STARS;
        int i = (int) p;
        return DragonArt.mix(StarItem.color(i % StarHoard.STARS + 1), StarItem.color((i + 1) % StarHoard.STARS + 1), p - i);
    }

    // The ground

    private void ground() {
        if (layer != Layer.GLOW) {
            return;
        }
        double t = now.time;
        double shown = DragonArt.ease(t / 25) * (1 - DragonArt.ease((leaving() - 20) / 40));
        art.flat(new Vec3(0, 0.07, 0), 4.2 * DragonArt.ease(t / 40), t * 0.012, "rune_circle", AQUA, 0.85 * shown);
        art.flat(new Vec3(0, 0.09, 0), 5.4 * DragonArt.ease(t / 50), -t * 0.008, "ring", 0x8E9BFF, 0.6 * shown);
        art.flat(new Vec3(0, 0.05, 0), 6.5, t * 0.02, "glow", 0x5560FF, 0.35 * shown);
        // The stars leave the ground, and later he opens his eyes: light rolls out both times.
        for (double from : new double[]{4, Summoning.FORM, Summoning.WAKE}) {
            for (int i = 0; i < 3; i++) {
                double k = (t - from - i * 5) / 34;
                if (k > 0 && k < 1) {
                    art.flat(new Vec3(0, 0.12 + i * 0.05, 0), (from == 4 ? 9 : 26) * Math.sqrt(k), 0, "ring", i == 1 ? 0xFFFFFF : 0x9FB2FF, (1 - k) * 0.8);
                }
            }
        }
        // A thread of light joins the ground and the sky while he takes shape.
        double beam = clamp((t - Summoning.FORM + 14) / 10) * clamp((Summoning.FORM + 62 - t) / 34);
        if (beam > 0) {
            Vec3[] line = new Vec3[25];
            double[] outer = new double[line.length];
            double[] core = new double[line.length];
            for (int i = 0; i < line.length; i++) {
                double k = i / (line.length - 1.0);
                line[i] = place(46 * k * k * (3 - 2 * k), 0, 85 * k * k + 14 * k);
                // No wider than a thread at the bottom, so it doesn't blind whoever stands in it.
                double thread = Math.min(1, k * k * 40 + 0.02);
                outer[i] = (0.6 + 2.6 * k) * beam * thread;
                core[i] = (0.18 + 0.9 * k) * beam * thread;
            }
            art.ribbon(line, outer, "glow_band", 0x8FA6FF, 0.55 * beam);
            art.ribbon(line, core, "glow_band", 0xFFFFFF, 0.8 * beam);
        }
    }

    // The seven stars

    private Vec3 star(int i, double t, double gone) {
        double spread = TAU * i / StarHoard.STARS;
        double up = DragonArt.ease(t / 60);
        double climb = DragonArt.ease((t - 62) / 60);
        double spin = t * 0.045 + 5.5 * climb * climb;
        // Around the caller first, wider and higher, then in a ring behind his head.
        Vec3 near = DragonArt.around(spread + spin, 0.6 + 2.7 * up + 4.5 * climb, 1.1 + 2.3 * up + 15 * climb + Math.sin(t * 0.08 + i * 1.8) * 0.25 * up);
        double home = DragonArt.ease((t - Summoning.FORM - 6) / 50);
        double turn = spread + t * 0.011;
        // In flight they wind round his body, at rest they run through an eight of their own inside his.
        double u = 0.07 + 0.105 * i;
        Vec3 body = DragonPath.body(u, t);
        double nose = DragonPath.nose(t) - u * DragonPath.LENGTH;
        Vec3 back = DragonPath.back(nose);
        Vec3 flank = DragonPath.along(nose).cross(back);
        Vec3 with = world(body.add(back.scale(Math.cos(t * 0.11 + i * 0.9) * 3.4)).add(flank.scale(Math.sin(t * 0.11 + i * 0.9) * 3.4)));
        Vec3 eight = DragonPath.eight(Math.PI);
        Vec3 calm = world(new Vec3(eight.x - 4.6, eight.y + 5.0 * Math.sin(2 * turn), 11.2 * Math.sin(turn)));
        Vec3 at = near.lerp(with.lerp(calm, DragonPath.settled(t)), home);
        if (gone > 0) {
            double wind = DragonArt.ease(gone / Summoning.SCATTER);
            double circle = 5.5 * (1 - 0.6 * wind);
            Vec3 tight = world(new Vec3(eight.x - 4.6, eight.y + Math.sin(turn + wind * 9) * circle, Math.cos(turn + wind * 9) * circle));
            double fly = Math.max(0, gone - Summoning.SCATTER);
            // Seven ways, up over the land and away.
            at = at.lerp(tight, DragonArt.ease(gone / 26)).add(DragonArt.around(spread, 0.05 * fly * fly + 0.6 * fly, 0.55 * fly - 0.004 * fly * fly));
        }
        return at;
    }

    private void stars() {
        double gone = leaving();
        double fly = gone - Summoning.SCATTER;
        for (int i = 0; i < StarHoard.STARS; i++) {
            Vec3 at = star(i, now.time, gone);
            int color = StarItem.color(i + 1);
            double size = 0.30 + 0.75 * DragonArt.ease((now.time - 62) / 80);
            double alpha = clamp(now.time / 8) * (1 - clamp((fly - 26) / 14));
            if (alpha <= 0) {
                continue;
            }
            if (layer == Layer.SOLID) {
                art.billboard(at, size * 0.92, size * 0.92, 0, "sun_core", DragonArt.mix(color, 0xFFFFFF, 0.12), 0.85 * alpha);
                continue;
            }
            double beat = 0.85 + 0.15 * Math.sin(now.time * 0.15 + i);
            art.billboard(at, size * 3.4 * beat, size * 3.4 * beat, 0, "glow", color, 0.75 * alpha);
            art.billboard(at, size, size, 0, "bubble", DragonArt.mix(color, 0xFFFFFF, 0.4), alpha);
            art.billboard(at, size * 0.55, size * 0.55, 0, "rune_" + RUNES[i], AQUA, alpha);
            // What it leaves behind.
            int tail = 14;
            double step = fly > 0 ? 0.9 : 1.5;
            Vec3[] path = new Vec3[tail + 1];
            double[] narrow = new double[tail + 1];
            for (int j = 0; j <= tail; j++) {
                double back = j * step;
                path[j] = gone > 0 ? star(i, now.time - (gone > back ? 0 : back - gone), Math.max(0, gone - back)) : star(i, Math.max(0, now.time - back), 0);
                narrow[j] = size * 0.55 * (1 - j / (double) tail);
            }
            double trail = Math.max(clamp((now.time - 8) / 20) * (1 - DragonArt.ease((now.time - Summoning.FORM - 50) / 40)), clamp(gone / 12));
            if (trail > 0.01) {
                art.ribbon(path, narrow, "glow_band", color, 0.8 * alpha * trail);
            }
        }
    }

    // The dragon

    /** 0 to 1: how much of him is there at a point of his body. He forms from the tail to the head and goes all at once. */
    private double formed(double u) {
        double k = (now.time - Summoning.FORM) / (Summoning.WAKE - Summoning.FORM - 14);
        return DragonArt.ease((k * 1.22 - (1 - u)) / 0.22) * (1 - DragonArt.ease((leaving() - 8 - 16 * u) / 38));
    }

    private static double girth(double u) {
        double neck = 0.74 + 0.62 * DragonArt.ease(u / 0.26);
        return neck * (1 - 0.92 * DragonArt.ease((u - 0.66) / 0.34)) + 0.05;
    }

    private void body() {
        if (now.time < Summoning.FORM - 30 || leaving() > 90) {
            return;
        }
        for (int j = 0; j <= STEPS; j++) {
            spine[j] = world(DragonPath.body(j / (double) STEPS, now.time));
            wide[j] = girth(j / (double) STEPS);
        }
        double nose = DragonPath.nose(now.time);
        for (int j = 0; j <= STEPS; j++) {
            Vec3 along = spine[Math.min(STEPS, j + 1)].subtract(spine[Math.max(0, j - 1)]).normalize();
            Vec3 top = world(DragonPath.back(nose - j * DragonPath.LENGTH / STEPS));
            tops[j] = top.subtract(along.scale(top.dot(along))).normalize();
            flanks[j] = along.cross(tops[j]).normalize();
        }
        if (layer == Layer.SOLID) {
            hide();
            leg(0.165, 1, 0);
            leg(0.165, -1, 0.8);
            leg(0.60, 1, 1.9);
            leg(0.60, -1, 2.7);
        } else {
            starlight();
        }
        crest();
        head();
        gathering();
    }

    private void hide() {
        Vec3[][] rings = new Vec3[STEPS + 1][SIDES];
        for (int j = 0; j <= STEPS; j++) {
            for (int q = 0; q < SIDES; q++) {
                double angle = TAU * (q + 0.5) / SIDES;
                rings[j][q] = spine[j].add(flanks[j].scale(Math.cos(angle) * wide[j])).add(tops[j].scale(Math.sin(angle) * wide[j] * 1.08));
            }
        }
        for (int j = 0; j < STEPS; j++) {
            double u = (j + 0.5) / STEPS;
            double solid = 0.90 * formed(u);
            Vec3 middle = spine[j].add(spine[j + 1]).scale(0.5);
            for (int q = 0; q < SIDES; q++) {
                int n = (q + 1) % SIDES;
                boolean belly = q >= SIDES / 2 + 1 && q < SIDES - 1;
                face(rings[j][q], rings[j][n], rings[j + 1][n], rings[j + 1][q], middle, "hide", belly ? 0x7E78E0 : HIDE, solid);
            }
        }
    }

    /** One face of him: dark where you look straight into it, bright at the edges, like glass with the night in it. */
    private void face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 middle, String sprite, int color, double alpha) {
        if (alpha <= 0.02) {
            return;
        }
        Vec3 normal = b.subtract(a).cross(c.subtract(a));
        if (normal.lengthSqr() < 1.0E-12) {
            normal = d.subtract(a).cross(c.subtract(a));
            if (normal.lengthSqr() < 1.0E-12) {
                return;
            }
        }
        normal = normal.normalize();
        Vec3 heart = a.add(b).add(c).add(d).scale(0.25);
        if (normal.dot(heart.subtract(middle)) < 0) {
            normal = normal.scale(-1);
        }
        double facing = normal.dot(eye.subtract(heart).normalize());
        if (facing < -0.12) {
            return;
        }
        double edge = Math.pow(1 - clamp(facing), 2.2);
        double lit = 0.5 + 0.5 * normal.dot(UP);
        int shade = DragonArt.mix(DragonArt.mix(DEEP, color, sprite.equals("plain") ? 0.74 + 0.26 * lit : 0.50 + 0.5 * Math.max(0.3, lit)), RIM, 0.85 * edge);
        brush.quad(a, b, c, d, sprite, shade, alpha * (0.80 + 0.20 * edge));
    }

    private void starlight() {
        double t = now.time;
        // A soft shine around him and slow clouds of light inside.
        for (int j = 0; j < STEPS; j += 3) {
            double u = j / (double) STEPS;
            double there = formed(u);
            if (there <= 0.02) {
                continue;
            }
            art.billboard(spine[j], wide[j] * 3.1, wide[j] * 3.1, 0, "glow", DragonArt.mix(0x4A4CFF, 0x9A5CFF, 0.5 + 0.5 * Math.sin(u * 20)), 0.20 * there);
            Vec3 off = flanks[j].scale(Math.sin(j * 2.1) * wide[j] * 0.4).add(tops[j].scale(Math.cos(j * 1.3) * wide[j] * 0.4));
            Vec3 toEye = eye.subtract(spine[j]).normalize().scale(wide[j] * 1.02);
            art.billboard(spine[j].add(off).add(toEye), wide[j] * 1.15, wide[j] * 1.15, j + t * 0.008, "dust" + j % 2, j % 2 == 0 ? 0x5A7BFF : 0xB05CFF, 0.62 * there);
        }
        // The stars in his hide.
        for (int n = 0; n < GLITTER; n++) {
            Random random = new Random(n * 7919L + 13);
            double u = Math.pow(random.nextDouble(), 1.15);
            double there = formed(u);
            if (there <= 0.02) {
                continue;
            }
            double p = u * STEPS;
            int j = Math.min(STEPS - 1, (int) p);
            double angle = random.nextDouble() * TAU;
            double w = Mth.lerp(p - j, wide[j], wide[j + 1]) * 1.03;
            Vec3 outward = flanks[j].scale(Math.cos(angle)).add(tops[j].scale(Math.sin(angle)));
            Vec3 at = spine[j].lerp(spine[j + 1], p - j).add(outward.scale(w));
            if (outward.dot(eye.subtract(at)) < 0) {
                continue;
            }
            double big = random.nextDouble();
            double twinkle = 0.55 + 0.45 * Math.sin(t * (0.05 + 0.12 * random.nextDouble()) + n);
            double size = 0.07 + 0.16 * big * big * big;
            int color = n % 5 == 0 ? 0xFFE9C0 : n % 3 == 0 ? 0xBFD4FF : 0xFFFFFF;
            art.billboard(at, size * 2.6, size * 2.6, 0, "glow", color, 0.6 * there * twinkle);
            art.billboard(at, size, size, 0, "sun_core", 0xFFFFFF, there * (0.4 + 0.6 * twinkle));
        }
    }

    /** Starlight streams in from all over the sky to where he takes shape, and out again when he goes. */
    private void gathering() {
        if (layer != Layer.GLOW) {
            return;
        }
        double t = now.time;
        double gone = leaving();
        for (int n = 0; n < 300; n++) {
            Random random = new Random(n * 104729L + 5);
            double u = random.nextDouble();
            double arrive = Summoning.FORM + (1 - u) * (Summoning.WAKE - Summoning.FORM - 14) * 0.85 + 4;
            double k = (t - arrive + 44) / 44;
            int j = (int) (u * STEPS);
            Vec3 home = spine[j].add(flanks[j].scale((random.nextDouble() - 0.5) * wide[j])).add(tops[j].scale((random.nextDouble() - 0.5) * wide[j]));
            Vec3 at;
            double alpha;
            double size = 0.13 + 0.17 * random.nextDouble();
            if (gone > 0) {
                double away = gone - 8 - 16 * u;
                if (away <= 0 || away > 70) {
                    continue;
                }
                Vec3 drift = DragonArt.around(random.nextDouble() * TAU, 0.05 + 0.13 * random.nextDouble(), 0.10 + 0.20 * random.nextDouble());
                at = home.add(drift.scale(away + 0.012 * away * away));
                alpha = clamp(away / 6) * (1 - away / 70);
            } else {
                if (k <= 0 || k >= 1) {
                    continue;
                }
                double angle = random.nextDouble() * TAU + (1 - k) * 2.6;
                double far = Math.pow(1 - k, 1.4) * (22 + 24 * random.nextDouble());
                at = home.add(DragonArt.around(angle, far, far * 0.55));
                alpha = clamp(k * 5) * clamp((1 - k) * 12);
            }
            int color = n % 4 == 0 ? hue(n / 28.0) : LIGHT;
            art.billboard(at, size * 3, size * 3, 0, "glow", color, 0.75 * alpha);
            art.billboard(at, size, size, 0, "sun_core", 0xFFFFFF, alpha);
        }
    }

    /** The mane goes on along his back, all seven colours over and over. */
    private void crest() {
        double t = now.time;
        // Three rows of hair leaning back over each other.
        int span = 2;
        for (int row = 0; row < 3; row++) {
            for (int j = 2 + row; j + span < STEPS; j += span) {
                double u = j / (double) STEPS;
                double there = formed(u);
                if (there <= 0.02) {
                    continue;
                }
                Vec3[] low = {hairline(j, row, 0, t), hairline(j + span, row, 0, t)};
                Vec3[] high = {hairline(j, row, 1, t), hairline(j + span, row, 1, t)};
                int color = hue(u * 2 + 0.02 + row * 0.03);
                boolean solid = layer == Layer.SOLID;
                int shade = solid ? DragonArt.mix(color, row == 1 ? 0xFFFFFF : 0x20184A, row == 1 ? 0.12 : 0.18) : color;
                brush.quad(low[0], low[1], high[1], high[0], "hair", shade, (solid ? 0.97 : 0.40) * there);
            }
        }
        // The tail ends in a long plume.
        double there = formed(1);
        Vec3 end = spine[STEPS];
        Vec3 along = end.subtract(spine[STEPS - 3]).normalize();
        for (int i = 0; i < StarHoard.STARS && there > 0.02; i++) {
            double fan = (i - 3) / 3.0;
            Vec3[] path = new Vec3[7];
            for (int k = 0; k < path.length; k++) {
                double f = k / 6.0;
                path[k] = end.add(along.scale(5.2 * f)).add(tops[STEPS].scale(fan * 1.7 * Math.sin(f * 2.2) + 0.3 * f)).add(flanks[STEPS].scale(Math.sin(t * 0.08 - f * 3 + i) * 0.7 * f));
            }
            strand(path, 0.34, StarItem.color(i + 1), there);
        }
    }

    /** The roots (0) and tips (1) of the hair along his back. */
    private Vec3 hairline(int j, int row, int f, double t) {
        double u = j / (double) STEPS;
        Vec3 back = spine[Math.min(STEPS, j + 1)].subtract(spine[Math.max(0, j - 1)]).normalize();
        double tall = (wide[j] * (1.25 + 0.22 * Math.sin(j * 0.7 + row * 2)) + 0.55) * (1 - 0.12 * Math.abs(row - 1));
        double lean = (row - 1) * 0.55 + Math.sin(t * 0.085 - u * 34 + row) * 0.30;
        return spine[j].add(tops[j].scale(wide[j] * 0.80 + tall * f)).add(flanks[j].scale((row - 1) * wide[j] * 0.35 + lean * tall * f))
                .add(back.scale(tall * (0.9 + 0.2 * row) * f));
    }

    /** A lock of hair: coloured and lit from inside, thin at the end. */
    private void strand(Vec3[] path, double thick, int color, double alpha) {
        double[] w = new double[path.length];
        for (int k = 0; k < w.length; k++) {
            double f = k / (double) (w.length - 1);
            w[k] = thick * (0.55 + 0.9 * f) * (1 - Math.pow(f, 1.8)) + 0.015;
        }
        if (layer == Layer.SOLID) {
            art.ribbon(path, w, "glow_band", DragonArt.mix(color, 0x20184A, 0.25), 0.95 * alpha);
        } else {
            // A little nearer, so the lock itself doesn't cut into its shine.
            Vec3[] ahead = new Vec3[path.length];
            for (int k = 0; k < w.length; k++) {
                w[k] *= 1.7;
                ahead[k] = path[k].add(eye.subtract(path[k]).normalize().scale(0.12));
            }
            art.ribbon(ahead, w, "glow_band", color, 0.55 * alpha);
        }
    }

    private void leg(double u, int side, double beat) {
        int j = (int) (u * STEPS);
        double there = formed(u);
        if (there <= 0.02) {
            return;
        }
        double s = wide[j] * 1.05;
        double swing = Math.sin(now.time * 0.05 + beat) * 0.18;
        Vec3 along = spine[j + 1].subtract(spine[j]).normalize();
        Vec3 out = flanks[j].scale(side);
        Vec3 down = tops[j].scale(-1);
        Vec3 hip = spine[j].add(out.scale(wide[j] * 0.75)).add(down.scale(wide[j] * 0.3));
        Vec3 knee = hip.add(out.scale(s * 1.25)).add(down.scale(s * 0.8)).add(along.scale(s * (0.9 + swing)));
        Vec3 foot = knee.add(out.scale(s * 0.25)).add(down.scale(s * 1.55)).add(along.scale(-s * (1.15 + swing)));
        limb(hip, knee, s * 0.52, s * 0.34, there);
        limb(knee, foot, s * 0.34, s * 0.20, there);
        for (int c = -1; c <= 2; c++) {
            Vec3 reach = c == 2 ? along.scale(0.55).add(down.scale(0.35)) : along.scale(-0.75).add(out.scale(c * 0.42)).add(down.scale(0.45));
            Vec3 claw = foot.add(reach.scale(s * 0.75));
            limb(foot, claw, s * 0.17, s * 0.11, there);
            limb(claw, claw.add(reach.scale(s * 0.30)).add(down.scale(s * 0.38)), s * 0.12, 0.01, there, 0xE9F0FF);
        }
    }

    private void limb(Vec3 a, Vec3 b, double wideA, double wideB, double alpha) {
        limb(a, b, wideA, wideB, alpha, HIDE);
    }

    private void limb(Vec3 a, Vec3 b, double wideA, double wideB, double alpha, int color) {
        Vec3 along = b.subtract(a).normalize();
        Vec3 x = Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0).subtract(along.scale(along.x)).normalize() : along.cross(UP).normalize();
        Vec3 y = x.cross(along).normalize();
        Vec3 middle = a.add(b).scale(0.5);
        for (int q = 0; q < 6; q++) {
            Vec3 m = x.scale(Math.cos(TAU * q / 6)).add(y.scale(Math.sin(TAU * q / 6)));
            Vec3 n = x.scale(Math.cos(TAU * (q + 1) / 6)).add(y.scale(Math.sin(TAU * (q + 1) / 6)));
            face(a.add(m.scale(wideA)), a.add(n.scale(wideA)), b.add(n.scale(wideB)), b.add(m.scale(wideB)), middle, color == HIDE ? "hide" : "plain", color, 0.92 * alpha);
        }
    }

    // His head

    /** Turns head coordinates (forward, right, up) into the world. */
    private record Pose(Vec3 at, Vec3 ahead, Vec3 side, Vec3 up) {
        Vec3 p(double f, double r, double u) {
            return at.add(ahead.scale(f * SKULL)).add(side.scale(r * SKULL)).add(up.scale(u * SKULL));
        }

        /** The same, with everything ahead of the hinge swung down. */
        Vec3 hinged(double f, double r, double u, double open) {
            double x = f + 0.10;
            double y = u + 0.06;
            return p(x * Math.cos(open) + y * Math.sin(open) - 0.10, r, y * Math.cos(open) - x * Math.sin(open) - 0.06);
        }
    }

    private void head() {
        double there = formed(0);
        if (there <= 0.02) {
            return;
        }
        double t = now.time;
        double call = clamp((t - Summoning.WAKE - 4) / 10) * clamp((Summoning.WAKE + 62 - t) / 16);
        Vec3 at = spine[0].add(0, 0.35 * call, 0);
        // In flight he looks where he goes, at rest he looks down at whoever called.
        Vec3 goes = world(DragonPath.along(DragonPath.nose(t) + 3));
        Vec3 caller = new Vec3(Math.sin(t * 0.021) * 0.4, 2.2, 0).subtract(at).normalize();
        Vec3 ahead = goes.lerp(caller, DragonPath.settled(t)).normalize().add(0, 0.45 * call, 0).normalize();
        Vec3 side = ahead.cross(UP).normalize();
        Pose p = new Pose(at, ahead, side, side.cross(ahead).normalize());
        double open = 0.05 + 0.42 * call * (1 + 0.05 * Math.sin(t * 0.9)) + 0.03 * Math.sin(t * 0.05);
        if (layer == Layer.SOLID) {
            skull(p, open, there);
        } else {
            double awake = clamp((t - Summoning.WAKE + 6) / 10) * there;
            for (int s = -1; s <= 1; s += 2) {
                Vec3 pupil = p.p(0.215, s * 0.262, 0.185);
                art.billboard(pupil, 0.13 * SKULL, 0.08 * SKULL, 0, "eye", 0xFFFFFF, awake);
                art.billboard(pupil, 0.075 * SKULL, 0.055 * SKULL, 0, "sun_core", AQUA, awake);
                art.billboard(pupil, 0.24 * SKULL, 0.24 * SKULL, 0, "glow", AQUA, 0.60 * awake);
            }
            art.billboard(p.p(0.3, 0, 0.1), 1.9 * SKULL, 1.9 * SKULL, 0, "glow", 0x5F66FF, 0.28 * there);
            art.billboard(p.p(0.72, 0, -0.1), 1.1 * SKULL * call, 1.1 * SKULL * call, 0, "glow", LIGHT, 0.55 * call);
            // Stars on his brow and cheeks.
            for (int n = 0; n < 26; n++) {
                Random random = new Random(n * 31L + 900);
                double f = -0.35 + 1.15 * random.nextDouble();
                double w = f < 0.2 ? 0.30 : 0.17;
                Vec3 spot = p.p(f, (random.nextDouble() * 2 - 1) * w, 0.05 + 0.27 * (f < 0.2 ? 1 : 0.55));
                double twinkle = 0.5 + 0.5 * Math.sin(t * 0.1 + n * 2.2);
                art.billboard(spot, 0.16, 0.16, 0, "glow", 0xFFFFFF, 0.7 * there * twinkle);
                art.billboard(spot, 0.05, 0.05, 0, "sun_core", 0xFFFFFF, there);
            }
        }
        mane(p, open, there);
    }

    private void skull(Pose p, double open, double there) {
        double solid = 0.96 * there;
        // Neck end, cheeks, brow, bridge, snout, nose: forward, half width, bottom, top.
        double[][] cuts = {{-0.62, 0.27, -0.24, 0.24}, {-0.32, 0.34, -0.20, 0.36}, {-0.02, 0.34, -0.13, 0.37}, {0.20, 0.27, -0.10, 0.28}, {0.44, 0.20, -0.09, 0.18}, {0.74, 0.17, -0.09, 0.13}, {0.94, 0.20, -0.09, 0.17}, {1.08, 0.16, -0.08, 0.12}, {1.14, 0.09, -0.05, 0.06}};
        for (int c = 0; c + 1 < cuts.length; c++) {
            tube(p, cuts[c], cuts[c + 1], 0, 0x6D66F0, solid);
        }
        double[][] low = {{-0.30, 0.28, -0.30, -0.11}, {0.12, 0.22, -0.27, -0.12}, {0.62, 0.15, -0.21, -0.11}, {0.90, 0.10, -0.17, -0.11}};
        for (int c = 0; c + 1 < low.length; c++) {
            tube(p, low[c], low[c + 1], open, 0x6C66D8, solid);
        }
        Vec3 heart = p.p(0.3, 0, 0.8);
        face(p.p(-0.05, -0.2, -0.10), p.p(-0.05, 0.2, -0.10), p.p(0.95, 0.13, -0.085), p.p(0.95, -0.13, -0.085), heart, "plain", 0x6A7BE0, solid);
        face(p.hinged(-0.05, -0.18, -0.105, open), p.hinged(-0.05, 0.18, -0.105, open), p.hinged(0.82, 0.11, -0.105, open), p.hinged(0.82, -0.11, -0.105, open), p.p(0.3, 0, -1), "plain", 0x8C9CFF, solid);
        for (int s = -1; s <= 1; s += 2) {
            for (int n = 0; n < 6; n++) {
                double f = 0.30 + n * 0.115;
                double w = Mth.lerp(n / 5.0, 0.19, 0.17) * s;
                double length = n == 4 ? 0.17 : 0.075;
                tooth(p.p(f - 0.035, w, -0.075), p.p(f + 0.035, w, -0.075), p.p(f + 0.01, w * 0.95, -0.075 - length), heart, solid);
                if (n < 5) {
                    double lw = Mth.lerp(n / 4.0, 0.17, 0.10) * s;
                    tooth(p.hinged(f - 0.05, lw, -0.11, open), p.hinged(f + 0.02, lw, -0.11, open), p.hinged(f - 0.015, lw, -0.11 + (n == 3 ? 0.13 : 0.07), open), heart, solid);
                }
            }
            // Antlers: one long sweep back with three tines.
            double[][] beam = {{-0.12, 0.17, 0.33}, {-0.42, 0.29, 0.62}, {-0.86, 0.42, 0.82}, {-1.36, 0.50, 0.90}, {-1.80, 0.46, 1.10}};
            horn(p, beam, s, 0.052, solid);
            horn(p, new double[][]{{-0.42, 0.29, 0.62}, {-0.40, 0.42, 0.88}, {-0.52, 0.50, 1.08}}, s, 0.034, solid);
            horn(p, new double[][]{{-0.86, 0.42, 0.82}, {-0.90, 0.60, 1.04}, {-1.06, 0.68, 1.26}}, s, 0.032, solid);
            horn(p, new double[][]{{-1.36, 0.50, 0.90}, {-1.50, 0.68, 0.96}, {-1.72, 0.80, 1.06}}, s, 0.026, solid);
            // A soft brow and an ear.
            horn(p, new double[][]{{0.40, 0.17, 0.22}, {0.16, 0.285, 0.315}, {-0.16, 0.36, 0.33}}, s, 0.062, solid);
            Vec3 root = p.p(-0.36, 0.32 * s, 0.20);
            face(root, p.p(-0.62, 0.56 * s, 0.34), p.p(-1.02, 0.74 * s, 0.30), p.p(-0.60, 0.42 * s, 0.10), at(p), "hide", 0x5F58CC, solid);
            // Nostril ridge.
            horn(p, new double[][]{{0.86, 0.10, 0.15}, {0.97, 0.13, 0.205}, {1.03, 0.12, 0.13}}, s, 0.045, solid);
        }
    }

    private static Vec3 at(Pose p) {
        return p.p(-0.3, 0, 0);
    }

    private void tooth(Vec3 a, Vec3 b, Vec3 tip, Vec3 heart, double alpha) {
        face(a, b, tip, tip, heart, "plain", 0xF4F8FF, alpha);
        face(b, a, tip, tip, heart.scale(-1).add(tip.scale(2)), "plain", 0xF4F8FF, alpha);
    }

    /** Seven colours of hair behind his jaw and brow, a beard, and two long whiskers. */
    private void mane(Pose p, double open, double there) {
        double t = now.time;
        int locks = 21;
        for (int row = 0; row < 3; row++) {
            for (int n = 0; n < locks; n++) {
                Random random = new Random(n * 53L + row * 977L + 77);
                double round = (n + 0.5 + 0.33 * row) / locks * 1.62 * Math.PI - 0.31 * Math.PI;
                double out = 0.36 - 0.03 * row;
                Vec3 root = p.p(-0.30 - row * 0.20, Math.cos(round) * out, 0.03 + Math.sin(round) * out);
                Vec3 way = p.side.scale(Math.cos(round)).add(p.up.scale(Math.sin(round)));
                double length = (0.95 + 0.30 * random.nextDouble() + 0.28 * row + 0.35 * Math.max(0, Math.sin(round))) * SKULL;
                Vec3[] path = new Vec3[8];
                for (int k = 0; k < path.length; k++) {
                    double f = k / 7.0;
                    double sway = Math.sin(t * 0.075 - f * 3.2 + round * 2 + row) * 0.16 * f * length;
                    path[k] = root.add(way.scale(length * (0.36 * Math.sin(f * 1.9) + 0.10 * f))).add(p.ahead.scale(-length * f * (0.35 + 0.65 * f)))
                            .add(p.side.scale(sway * 0.8)).add(p.up.scale(sway * 0.4 + 0.16 * f * f * length));
                }
                strand(path, 0.085 * SKULL, hue(n / (double) locks + 0.04 * row), there);
            }
        }
        for (int n = 0; n < 9; n++) {
            double across = (n - 4) / 4.0;
            Vec3 root = p.hinged(0.42 - 0.45 * Math.abs(across), across * 0.16, -0.24, open);
            double length = (0.62 - 0.22 * Math.abs(across)) * SKULL;
            Vec3[] path = new Vec3[5];
            for (int k = 0; k < path.length; k++) {
                double f = k / 4.0;
                path[k] = root.add(p.up.scale(-length * f)).add(p.ahead.scale(-length * 0.55 * f * f)).add(p.side.scale(Math.sin(t * 0.07 - f * 2.6 + n) * 0.12 * f * length));
            }
            strand(path, 0.07 * SKULL, DragonArt.mix(hue(n / 9.0), 0xFFFFFF, 0.35), there);
        }
        for (int s = -1; s <= 1; s += 2) {
            int steps = 18;
            Vec3[] path = new Vec3[steps + 1];
            double[] w = new double[steps + 1];
            for (int k = 0; k <= steps; k++) {
                double f = k / (double) steps;
                path[k] = p.p(0.90 - 0.25 * f - 1.0 * f * f, s * (0.17 + 1.55 * Math.sin(f * 1.9) * f + 0.35 * f), 0.03 - 0.45 * Math.sin(f * 3.0) + 0.75 * f * f)
                        .add(p.up.scale(Math.sin(t * 0.06 - f * 5 + s) * 0.55 * f)).add(p.side.scale(Math.cos(t * 0.05 - f * 4) * 0.4 * f));
                w[k] = (layer == Layer.SOLID ? 0.10 : 0.26) * (1 - 0.85 * f);
            }
            art.ribbon(path, w, "glow_band", layer == Layer.SOLID ? 0xDCE6FF : 0x8FC8FF, (layer == Layer.SOLID ? 1 : 0.7) * there);
        }
    }

    private void tube(Pose p, double[] a, double[] b, double open, int color, double alpha) {
        Vec3[] from = cut(p, a, open);
        Vec3[] to = cut(p, b, open);
        Vec3 middle = p.hinged((a[0] + b[0]) / 2, 0, (a[2] + a[3] + b[2] + b[3]) / 4, open);
        for (int q = 0; q < from.length; q++) {
            int n = (q + 1) % from.length;
            face(from[q], from[n], to[n], to[q], middle, "hide", color, alpha);
        }
        if (b[0] > 0.89) {
            for (int q = 1; q + 2 < to.length; q += 2) {
                face(to[0], to[q], to[q + 1], to[q + 2], middle, "hide", color, alpha);
            }
        }
    }

    /** Eight corners, rounded over the top. */
    private static Vec3[] cut(Pose p, double[] c, double open) {
        double low = Mth.lerp(0.35, c[2], c[3]);
        double high = Mth.lerp(0.72, c[2], c[3]);
        return new Vec3[]{p.hinged(c[0], -c[1] * 0.7, c[2], open), p.hinged(c[0], c[1] * 0.7, c[2], open), p.hinged(c[0], c[1], low, open), p.hinged(c[0], c[1] * 0.92, high, open),
                p.hinged(c[0], c[1] * 0.5, c[3], open), p.hinged(c[0], -c[1] * 0.5, c[3], open), p.hinged(c[0], -c[1] * 0.92, high, open), p.hinged(c[0], -c[1], low, open)};
    }

    private void horn(Pose p, double[][] way, int s, double thick, double alpha) {
        int last = way.length - 1;
        for (int j = 0; j < last; j++) {
            limb(p.p(way[j][0], way[j][1] * s, way[j][2]), p.p(way[j + 1][0], way[j + 1][1] * s, way[j + 1][2]),
                    thick * SKULL * (1 - 0.92 * j / last), thick * SKULL * (1 - 0.92 * (j + 1) / last), alpha, 0xCFE0FF);
        }
    }
}
