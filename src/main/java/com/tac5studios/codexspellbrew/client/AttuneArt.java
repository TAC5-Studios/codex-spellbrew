package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.client.DragonArt.Layer;
import com.tac5studios.codexspellbrew.client.DragonArt.Mark;
import com.tac5studios.codexspellbrew.client.DragonArt.Scene;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** The binding of a freshly placed block to its maker: a circle of runes wakes, light is drawn from the maker's heart, and the block takes it in. */
final class AttuneArt {
    private static final double TAU = Math.PI * 2;
    private static final int VIOLET = 0x9A5CFF;
    private static final int PALE = 0xE8FBFF;
    private static final int[] RUNES = {0, 1, 2, 3, 4, 6, 7, 1};
    /** When the light starts to flow, when the runes close in and when the block has taken it all. */
    private static final double DRAW = 14;
    private static final double CLOSE = 42;
    private static final double BOUND = 54;

    private final DragonArt art;
    private Layer layer;
    private double t;

    AttuneArt(DragonArt art) {
        this.art = art;
    }

    void draw(Scene s, Layer layer) {
        this.layer = layer;
        t = s.time();
        int color = (int) s.detail().x;
        double end = Mth.clamp((s.life() - t) / 12, 0, 1);
        Mark maker = s.marks().isEmpty() ? null : s.marks().getFirst();
        circle(color, end);
        runes(color);
        frame(color, end);
        if (maker != null) {
            thread(color, maker);
        }
        if (layer == Layer.GLOW) {
            Vec3 heart = new Vec3(0, 0.55, 0);
            double drink = Mth.clamp((t - DRAW - 6) / (BOUND - DRAW - 6), 0, 1);
            double flash = Mth.clamp(1 - Math.abs(t - BOUND) / 7, 0, 1);
            art.billboard(heart, 0.8 + 0.7 * drink, 0.8 + 0.7 * drink, 0, "glow", color, 0.65 * drink * end);
            art.billboard(heart, 3.0 * flash, 3.0 * flash, 0, "glow", PALE, flash * 0.9);
            art.billboard(heart, 1.4 * flash, 1.4 * flash, 0, "sun_core", PALE, flash);
            // One ring goes out from the block, another closes around the maker's feet.
            double out = (t - BOUND) / 15;
            if (out > 0 && out < 1) {
                art.flat(new Vec3(0, 0.08, 0), 0.8 + 3.0 * Math.sqrt(out), 0, "ring", color, 1 - out);
                if (maker != null) {
                    art.flat(maker.feet().add(0, 0.08, 0), 1.7 - DragonArt.ease(out * 1.4), t * 0.12, "ring", color, Math.sin(Math.PI * out));
                    art.billboard(maker.feet().add(0, maker.height() * 0.62, 0), 0.7, 0.7, 0, "glow", color, 0.7 * Math.sin(Math.PI * out));
                }
            }
            sparks(color);
        }
    }

    private void circle(int color, double end) {
        if (layer != Layer.GLOW) {
            return;
        }
        double open = DragonArt.ease(t / 12);
        double shut = 1 - 0.55 * DragonArt.ease((t - CLOSE) / (BOUND - CLOSE));
        double shown = Mth.clamp(t / 6, 0, 1) * Mth.clamp((BOUND + 5 - t) / 7, 0, 1);
        art.flat(new Vec3(0, 0.05, 0), 1.75 * open * shut, t * 0.035, "rune_circle", color, 0.95 * shown);
        art.flat(new Vec3(0, 0.07, 0), 2.05 * open * shut, -t * 0.05, "ring", VIOLET, 0.8 * shown);
        art.flat(new Vec3(0, 0.04, 0), 2.3 * open, 0, "glow", VIOLET, 0.35 * shown * end);
    }

    /** They wake one after another on the circle, climb, circle the block and sink into it. */
    private void runes(int color) {
        for (int i = 0; i < RUNES.length; i++) {
            double age = t - 3 - i * 1.6;
            double in = DragonArt.ease((t - CLOSE - i * 0.7) / 8);
            if (age <= 0 || in >= 1) {
                continue;
            }
            double climb = DragonArt.ease((t - DRAW - i * 0.8) / 14);
            double angle = TAU * i / RUNES.length + t * 0.035 + climb * climb * 1.5 + Math.max(0, t - DRAW) * 0.045 + in * 1.6;
            double radius = Mth.lerp(in, 1.42 - 0.22 * climb, 0.1);
            Vec3 at = DragonArt.around(angle, radius, 0.14 + climb * (0.72 + 0.16 * Math.sin(t * 0.18 + i * 1.9)) - 0.25 * in);
            double wake = Mth.clamp(age / 3, 0, 1);
            double pop = 1 + 0.9 * Mth.clamp(1 - age / 5, 0, 1);
            double size = 0.19 * pop * (1 - 0.55 * in);
            if (layer == Layer.SOLID) {
                art.billboard(at, size, size, 0, "rune_" + RUNES[i], DragonArt.mix(color, PALE, 0.35), wake * (1 - in * 0.5));
            } else {
                art.billboard(at, size * 1.15, size * 1.15, 0, "rune_" + RUNES[i], color, wake);
                art.billboard(at, size * 1.7, size * 1.7, 0, "glow", i % 2 == 0 ? color : VIOLET, 0.5 * wake);
            }
        }
    }

    /** Edges of light run up the block's corners and close over it. */
    private void frame(int color, double end) {
        double up = DragonArt.ease((t - DRAW - 8) / 18);
        double shown = Math.min(up * 3, 1) * Mth.clamp((BOUND + 8 - t) / 8, 0, 1) * end;
        if (layer != Layer.GLOW || shown <= 0.01) {
            return;
        }
        double w = 0.53;
        double[][] corners = {{-w, -w}, {w, -w}, {w, w}, {-w, w}};
        for (int i = 0; i < 4; i++) {
            Vec3 foot = new Vec3(corners[i][0], 0.02, corners[i][1]);
            Vec3 next = new Vec3(corners[(i + 1) % 4][0], 0.02, corners[(i + 1) % 4][1]);
            edge(foot, foot.add(0, 1.02 * up, 0), color, shown);
            double over = DragonArt.ease((t - DRAW - 22) / 8);
            if (over > 0) {
                Vec3 top = foot.add(0, 1.02, 0);
                edge(top, top.lerp(next.add(0, 1.02, 0), over), color, shown);
            }
        }
    }

    private void edge(Vec3 a, Vec3 b, int color, double alpha) {
        if (a.distanceToSqr(b) > 1.0E-4) {
            art.ribbon(new Vec3[]{a, a.lerp(b, 0.5), b}, new double[]{0.10, 0.10, 0.10}, "glow_band", color, 0.7 * alpha);
            art.ribbon(new Vec3[]{a, a.lerp(b, 0.5), b}, new double[]{0.03, 0.03, 0.03}, "glow_band", PALE, alpha);
        }
    }

    /** Three strands leave the maker's chest, wind around each other and dive into the block. */
    private void thread(int color, Mark maker) {
        double reach = DragonArt.ease((t - DRAW) / 13);
        double tail = DragonArt.ease((t - CLOSE + 2) / 10);
        if (layer != Layer.GLOW || reach <= 0 || tail >= 1) {
            return;
        }
        Vec3 from = maker.feet().add(0, maker.height() * 0.62, 0);
        Vec3 to = new Vec3(0, 0.75, 0);
        Vec3 way = to.subtract(from);
        Vec3 side = way.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(way).normalize();
        int steps = 26;
        for (int strand = 0; strand < 3; strand++) {
            Vec3[] path = new Vec3[steps + 1];
            double[] wide = new double[steps + 1];
            double[] core = new double[steps + 1];
            for (int j = 0; j <= steps; j++) {
                double k = Mth.lerp(j / (double) steps, tail, Math.max(tail, reach));
                double angle = TAU * strand / 3 + k * 9 - t * 0.32;
                double loose = 0.20 * Math.sin(Math.PI * k);
                path[j] = from.lerp(to, k).add(0, 0.55 * Math.sin(Math.PI * k), 0).add(side.scale(Math.cos(angle) * loose)).add(up.scale(Math.sin(angle) * loose));
                wide[j] = 0.10 * Math.min(1, 6 * Math.min(j, steps - j) / (double) steps + 0.15);
                core[j] = wide[j] * 0.32;
            }
            art.ribbon(path, wide, "glow_band", strand == 1 ? VIOLET : color, 0.75);
            art.ribbon(path, core, "glow_band", PALE, 0.95);
            // Beats of light travel along it.
            for (int beat = 0; beat < 2; beat++) {
                double k = (t * 0.055 + strand / 3.0 + beat * 0.5) % 1;
                if (k < reach && k > tail) {
                    double angle = TAU * strand / 3 + k * 9 - t * 0.32;
                    double loose = 0.20 * Math.sin(Math.PI * k);
                    Vec3 at = from.lerp(to, k).add(0, 0.55 * Math.sin(Math.PI * k), 0).add(side.scale(Math.cos(angle) * loose)).add(up.scale(Math.sin(angle) * loose));
                    art.billboard(at, 0.17, 0.17, 0, "glow", PALE, 0.95);
                }
            }
        }
        art.billboard(from, 0.42, 0.42, 0, "glow", color, 0.7 * reach * (1 - tail));
    }

    private void sparks(int color) {
        double age = t - BOUND;
        if (age <= 0) {
            return;
        }
        for (int i = 0; i < 30; i++) {
            Random random = new Random(i * 41L);
            double k = Mth.clamp(age / (10 + 8 * random.nextDouble()), 0, 1);
            Vec3 at = DragonArt.around(random.nextDouble() * TAU, 0.35 + (0.5 + 0.9 * random.nextDouble()) * Math.sqrt(k), 0.5 + (0.6 + 1.3 * random.nextDouble()) * k);
            double size = 0.075 * (1 - k * 0.6);
            art.billboard(at, size, size, 0, "glow", i % 3 == 0 ? VIOLET : i % 3 == 1 ? color : PALE, 1 - k);
        }
    }
}
