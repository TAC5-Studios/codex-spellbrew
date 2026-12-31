package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.client.DragonArt.Layer;
import com.tac5studios.codexspellbrew.client.DragonArt.Mark;
import com.tac5studios.codexspellbrew.client.DragonArt.Scene;
import com.tac5studios.codexspellbrew.effect.DragonArmor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/** Tiamat: five great heads rear up behind the caster, roar, and each breathes its own element at a foe. */
final class TiamatArt {
    /** Left low, left, middle, right, right low: fire, frost, venom, storm, acid. */
    private static final int[] COLORS = {0xF0561A, 0x5CC4F2, 0x1E9A46, 0xDCE8FF, 0xCFC92A};
    private static final int[] LIGHTS = {0xFF8A2A, 0x8FE6FF, 0x4CF07A, 0x8FB4FF, 0xF2FF4A};
    private static final int[] EYES = {0xFFE27A, 0xFFFFFF, 0xD8FF5A, 0x4AA8FF, 0xFF6A2A};
    private static final double[] SIDE = {-5.2, -2.9, 0, 2.9, 5.2};
    private static final double[] TALL = {3.3, 5.3, 6.7, 5.3, 3.3};
    /** For whoever wears it the heads lean into view, over the spot they look at. */
    private static final double[] SIDE_INSIDE = {-5.8, -3.4, 0, 3.4, 5.8};
    private static final double[] TALL_INSIDE = {2.9, 4.2, 4.9, 4.2, 2.9};
    private static final double ROAR = 19;
    private static final double BREATH = 24;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 LIGHT = new Vec3(0.35, 0.85, 0.4).normalize();
    private static final double TAU = Math.PI * 2;

    private final DragonArt art;
    private final DragonArt.Brush brush;
    private Layer layer;

    TiamatArt(DragonArt art, DragonArt.Brush brush) {
        this.art = art;
        this.brush = brush;
    }

    void draw(Scene s, Layer layer) {
        this.layer = layer;
        double t = s.time();
        double gone = Mth.clamp((s.life() - t) / 14, 0, 1);
        if (layer == Layer.GLOW) {
            // The call: light gathers at the feet, then the roar rolls out over the ground.
            art.flat(new Vec3(0, 0.06, 0), 3.4 * DragonArt.ease(t / 14), -t * 0.13, "whirl", 0xB56AFF, 0.75 * Mth.clamp(1.6 - t / 26, 0, 1) * Mth.clamp(t / 5, 0, 1));
            for (int i = 0; i < 3; i++) {
                double k = (t - ROAR - i * 4) / 15;
                if (k > 0 && k < 1) {
                    art.flat(new Vec3(0, 0.12 + i * 0.05, 0), 15 * Math.sqrt(k), 0, "ring", i == 1 ? 0xFFFFFF : 0xC48BFF, (1 - k) * 0.9);
                }
            }
        }
        for (int i = 0; i < COLORS.length; i++) {
            head(s, i, t, gone);
        }
    }

    private static int turn(int head) {
        for (int i = 0; i < DragonArmor.BREATH_ORDER.length; i++) {
            if (DragonArmor.BREATH_ORDER[i] == head) {
                return i;
            }
        }
        return 0;
    }

    private void head(Scene s, int i, double t, double gone) {
        double rise = DragonArt.ease((t - Math.abs(i - 2) * 1.5) / 15);
        if (rise <= 0) {
            return;
        }
        // A little past the mark and back, so they land with weight.
        rise += 0.10 * Math.sin(Mth.clamp((t - 11) / 9, 0, 1) * Math.PI);
        Vec3 front = DragonArt.facing(s.yaw());
        Vec3 right = new Vec3(-front.z, 0, front.x);
        double bigness = Math.max(0.8, s.height() / 1.8);
        double side = (s.inside() ? SIDE_INSIDE : SIDE)[i] * bigness;
        double tall = (s.inside() ? TALL_INSIDE : TALL)[i] * bigness;
        double ahead = (s.inside() ? 6.6 : 2.6 - Math.abs(i - 2) * 0.2) * bigness;
        double size = (s.inside() ? 1.25 : 1.6) * bigness;

        Mark mark = i < s.marks().size() ? s.marks().get(i) : null;
        double breath = t - DragonArmor.FIRST_BREATH - turn(i) * DragonArmor.NEXT_BREATH;
        double aiming = mark == null ? 0 : DragonArt.ease((breath + 8) / 7) * (1 - DragonArt.ease((breath - BREATH) / 10));
        double push = mark == null ? 0 : Math.sin(Mth.clamp((breath + 3) / (BREATH + 6), 0, 1) * Math.PI);
        double windUp = mark == null ? 0 : Math.sin(Mth.clamp((breath + 8) / 8, 0, 1) * Math.PI);
        double roar = Mth.clamp((t - ROAR + 3) / 4, 0, 1) * Mth.clamp((ROAR + 13 - t) / 5, 0, 1);

        Vec3 root = s.inside() ? front.scale(-1.2).add(right.scale(side * 0.45)).add(0, 3.4 * bigness, 0) : front.scale(-s.width() * 0.5).add(0, s.height() * 0.62, 0);
        Vec3 rest = front.scale(ahead).add(right.scale(side)).add(0, tall, 0)
                .add(right.scale(Math.sin(t * 0.10 + i * 1.7) * 0.22)).add(0, Math.sin(t * 0.13 + i * 2.1) * 0.16, 0);
        Vec3 crown = root.add(rest.subtract(root).scale(rise)).add(0, 0.5 * roar, 0);

        Vec3 calm = front.add(right.scale(Math.signum(side) * 0.16)).add(0, -0.18, 0).normalize();
        Vec3 aim = calm.add(0, roar * 0.75, 0).add(right.scale(roar * Math.sin(t * 2.1 + i) * 0.07));
        Vec3 goal = null;
        if (mark != null) {
            goal = mark.feet().add(0, mark.height() * 0.6, 0);
            aim = aim.scale(1 - aiming).add(goal.subtract(crown).normalize().scale(aiming));
        }
        aim = aim.normalize();
        crown = crown.add(aim.scale((0.9 * push - 0.7 * windUp) * bigness));

        // Seen by the caster the necks arch overhead, clear of the aim.
        Vec3 bend = s.inside() ? root.add(right.scale(side * 0.35)).add(front.scale(2.4 * bigness)).add(0, 3.0 * bigness, 0)
                : root.add(right.scale(side * 0.55 * rise)).add(front.scale(-1.9 * bigness * rise)).add(0, tall * 0.62 * rise, 0);
        Vec3 collar = crown.subtract(aim.scale(1.5 * size * rise)).add(0, -0.15 * size, 0);
        neck(root, bend, collar, crown.subtract(aim.scale(0.42 * size)), right, i, rise, size, gone);
        double jaw = 0.10 + 0.95 * Math.max(roar, Mth.clamp((breath + 5) / 5, 0, 1) * Mth.clamp((BREATH + 4 - breath) / 6, 0, 1) * (mark == null ? 0 : 1)) * (1 + 0.06 * Math.sin(t * 1.9));
        skull(crown, aim, size * (0.35 + 0.65 * Math.min(1, rise)), i, jaw, gone, Math.max(roar * 0.6, aiming));
        if (goal != null && breath > 0 && breath < BREATH + 8) {
            Vec3 mouth = crown.add(aim.scale(0.75 * size));
            breathe(i, mouth, goal, mark, breath, t);
        }
    }

    // Body

    private void neck(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 right, int i, double rise, double size, double gone) {
        int steps = 18;
        Vec3[] path = new Vec3[steps + 1];
        double[] wide = new double[steps + 1];
        for (int j = 0; j <= steps; j++) {
            double k = j / (double) steps;
            double m = 1 - k;
            path[j] = a.scale(m * m * m).add(b.scale(3 * m * m * k)).add(c.scale(3 * m * k * k)).add(d.scale(k * k * k));
            wide[j] = size * Math.min(1, rise) * (0.10 + 0.20 * Math.sin(Math.min(1, k * 1.25) * Math.PI * 0.5));
        }
        if (layer == Layer.GLOW) {
            double[] halo = new double[steps + 1];
            for (int j = 0; j <= steps; j++) {
                halo[j] = wide[j] * 2.0;
            }
            art.ribbon(path, halo, "glow_band", LIGHTS[i], 0.30 * gone);
            return;
        }
        int sides = 8;
        Vec3[][] rings = new Vec3[steps + 1][sides];
        Vec3[] tops = new Vec3[steps + 1];
        for (int j = 0; j <= steps; j++) {
            Vec3 along = path[Math.min(steps, j + 1)].subtract(path[Math.max(0, j - 1)]).normalize();
            Vec3 across = right.subtract(along.scale(right.dot(along))).normalize();
            Vec3 top = across.cross(along).normalize();
            tops[j] = top;
            for (int q = 0; q < sides; q++) {
                double angle = TAU * (q + 0.5) / sides;
                rings[j][q] = path[j].add(across.scale(Math.cos(angle) * wide[j])).add(top.scale(Math.sin(angle) * wide[j]));
            }
        }
        for (int j = 0; j < steps; j++) {
            double k = (j + 0.5) / steps;
            // It takes shape on the way up, out of nothing at the root.
            double solid = Mth.clamp(k * 3.2, 0, 1) * gone * 0.96;
            Vec3 middle = path[j].add(path[j + 1]).scale(0.5);
            for (int q = 0; q < sides; q++) {
                int n = (q + 1) % sides;
                boolean belly = q >= sides / 2;
                int color = belly ? DragonArt.mix(COLORS[i], 0xFFF2D8, 0.35) : DragonArt.mix(COLORS[i], 0x101018, 0.28 * (1 - k) + (j % 2 == 0 ? 0.06 : 0));
                face(rings[j][q], rings[j][n], rings[j + 1][n], rings[j + 1][q], middle, "scale", color, solid);
            }
            if (j > 2 && j % 2 == 1) {
                double tall = wide[j] * 1.15;
                Vec3 base = path[j].add(tops[j].scale(wide[j] * 0.92));
                Vec3 next = path[j + 1].add(tops[j + 1].scale(wide[j + 1] * 0.92));
                Vec3 tip = base.add(tops[j].scale(tall)).subtract(path[j + 1].subtract(path[j]).scale(0.7));
                face(base, next, tip, tip, middle, "plain", DragonArt.mix(COLORS[i], 0x101018, 0.45), solid);
            }
        }
    }

    /** One face, lit from above. The middle of its shape tells which side is out. */
    private void face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 middle, String sprite, int color, double alpha) {
        if (alpha <= 0.03) {
            return;
        }
        Vec3 normal = b.subtract(a).cross(c.subtract(a));
        if (normal.lengthSqr() < 1.0E-12) {
            normal = UP;
        }
        normal = normal.normalize();
        if (normal.dot(a.add(c).scale(0.5).subtract(middle)) < 0) {
            normal = normal.scale(-1);
        }
        double lit = 0.62 + 0.38 * normal.dot(LIGHT);
        brush.quad(a, b, c, d, sprite, DragonArt.mix(0x000000, color, 0.52 + 0.48 * lit), alpha);
    }

    /** Turns head coordinates (forward, right, up) into the world. */
    private record Pose(Vec3 at, Vec3 ahead, Vec3 right, Vec3 up, double size) {
        Vec3 p(double f, double r, double u) {
            return at.add(ahead.scale(f * size)).add(right.scale(r * size)).add(up.scale(u * size));
        }

        /** The same head with everything ahead of the hinge swung down. */
        Vec3 hinged(double f, double r, double u, double open) {
            double x = f + 0.12;
            double y = u + 0.05;
            double c = Math.cos(open);
            double s = Math.sin(open);
            return p(x * c + y * s - 0.12, r, -x * s + y * c - 0.05);
        }
    }

    private void skull(Vec3 at, Vec3 ahead, double size, int i, double jaw, double gone, double fury) {
        Vec3 right = ahead.cross(UP);
        right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();
        Pose p = new Pose(at, ahead, right, right.cross(ahead).normalize(), size);
        double open = jaw * 0.62;
        if (layer == Layer.GLOW) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 eye = p.p(0.17, side * 0.315, 0.20);
                art.billboard(eye, 0.16 * size, 0.10 * size, 0, "eye", EYES[i], gone);
                art.billboard(eye, 0.34 * size, 0.34 * size, 0, "glow", EYES[i], (0.45 + 0.5 * fury) * gone);
            }
            art.billboard(p.p(0.35, 0, -0.05), (0.35 + 0.5 * fury) * size, (0.35 + 0.5 * fury) * size, 0, "glow", LIGHTS[i], (0.15 + 0.85 * fury * jaw) * gone);
            art.billboard(at, 1.5 * size, 1.5 * size, 0, "glow", LIGHTS[i], 0.22 * gone);
            return;
        }
        int hide = COLORS[i];
        int dark = DragonArt.mix(hide, 0x101018, 0.42);
        int bone = DragonArt.mix(hide, 0xFFF6E4, 0.72);
        double solid = 0.98 * gone;
        // Skull: neck end, cheeks, brow, snout, nose. Forward, half width, bottom, top.
        double[][] cuts = {{-0.55, 0.20, -0.12, 0.20}, {-0.28, 0.33, -0.12, 0.36}, {0.10, 0.31, -0.06, 0.37}, {0.30, 0.21, -0.04, 0.22}, {0.86, 0.15, -0.05, 0.13}, {1.02, 0.08, -0.05, 0.06}};
        for (int c = 0; c + 1 < cuts.length; c++) {
            tube(p, cuts[c], cuts[c + 1], 0, hide, solid);
        }
        // Lower jaw.
        double[][] low = {{-0.22, 0.27, -0.20, -0.08}, {0.15, 0.20, -0.21, -0.08}, {0.72, 0.13, -0.17, -0.08}, {0.92, 0.06, -0.13, -0.08}};
        for (int c = 0; c + 1 < low.length; c++) {
            tube(p, low[c], low[c + 1], open, dark, solid);
        }
        // The inside of the mouth.
        Vec3 middle = p.p(0.3, 0, 0.6);
        face(p.p(-0.05, -0.2, -0.065), p.p(-0.05, 0.2, -0.065), p.p(0.84, 0.13, -0.055), p.p(0.84, -0.13, -0.055), middle, "plain", 0x7A1E2A, solid);
        face(p.hinged(-0.05, -0.17, -0.075, open), p.hinged(-0.05, 0.17, -0.075, open), p.hinged(0.72, 0.11, -0.075, open), p.hinged(0.72, -0.11, -0.075, open), middle, "plain", 0x7A1E2A, solid);
        for (int side = -1; side <= 1; side += 2) {
            for (int n = 0; n < 7; n++) {
                double f = 0.22 + n * 0.105;
                double w = Mth.lerp(n / 6.0, 0.20, 0.13) * side;
                double length = n == 5 ? 0.19 : n % 2 == 0 ? 0.13 : 0.09;
                face(p.p(f - 0.035, w, -0.045), p.p(f + 0.035, w, -0.045), p.p(f + 0.01, w * 0.97, -0.045 - length), p.p(f + 0.01, w * 0.97, -0.045 - length), middle, "plain", 0xFFF8E8, solid);
                if (n < 6) {
                    double lw = Mth.lerp(n / 5.0, 0.185, 0.10) * side;
                    double lf = f - 0.03;
                    double up = n == 4 ? 0.16 : 0.09;
                    face(p.hinged(lf - 0.03, lw, -0.08, open), p.hinged(lf + 0.03, lw, -0.08, open), p.hinged(lf, lw, -0.08 + up, open), p.hinged(lf, lw, -0.08 + up, open), middle, "plain", 0xFFF8E8, solid);
                }
            }
            horn(p, new double[][]{{-0.22, 0.20 * side, 0.32}, {-0.58, 0.30 * side, 0.52}, {-0.98, 0.36 * side, 0.60}, {-1.32, 0.34 * side, 0.82}}, 0.085, bone, solid);
            horn(p, new double[][]{{-0.30, 0.31 * side, 0.12}, {-0.62, 0.46 * side, 0.16}, {-0.92, 0.52 * side, 0.30}}, 0.055, bone, solid);
            // Brow, over the eye.
            horn(p, new double[][]{{0.30, 0.20 * side, 0.22}, {0.08, 0.31 * side, 0.33}, {-0.20, 0.36 * side, 0.46}}, 0.05, dark, solid);
            // Frill behind the cheek.
            Vec3 hinge = p.p(-0.30, 0.31 * side, 0.00);
            Vec3 a = p.p(-0.72, 0.62 * side, 0.22);
            Vec3 b = p.p(-0.80, 0.60 * side, -0.08);
            Vec3 c = p.p(-0.62, 0.50 * side, -0.34);
            face(hinge, a, b, b, at, "scale", DragonArt.mix(hide, 0xFFFFFF, 0.15), solid * 0.9);
            face(hinge, b, c, c, at, "scale", dark, solid * 0.9);
            horn(p, new double[][]{{0.84, 0.07 * side, 0.10}, {0.90, 0.09 * side, 0.21}, {0.84, 0.10 * side, 0.27}}, 0.035, bone, solid);
        }
    }

    /** One stretch of the skull between two cuts, with a flattened top. */
    private void tube(Pose p, double[] a, double[] b, double open, int color, double alpha) {
        Vec3[] from = cut(p, a, open);
        Vec3[] to = cut(p, b, open);
        Vec3 middle = p.hinged((a[0] + b[0]) / 2, 0, (a[2] + a[3] + b[2] + b[3]) / 4, open);
        for (int q = 0; q < from.length; q++) {
            int n = (q + 1) % from.length;
            face(from[q], from[n], to[n], to[q], middle, "scale", color, alpha);
        }
        if (b[0] > 0.9) {
            face(to[0], to[1], to[2], to[3], middle, "scale", color, alpha);
            face(to[3], to[4], to[5], to[0], middle, "scale", color, alpha);
        }
    }

    private static Vec3[] cut(Pose p, double[] c, double open) {
        double waist = Mth.lerp(0.5, c[2], c[3]);
        return new Vec3[]{p.hinged(c[0], -c[1] * 0.8, c[2], open), p.hinged(c[0], c[1] * 0.8, c[2], open), p.hinged(c[0], c[1], waist, open),
                p.hinged(c[0], c[1] * 0.6, c[3], open), p.hinged(c[0], -c[1] * 0.6, c[3], open), p.hinged(c[0], -c[1], waist, open)};
    }

    private void horn(Pose p, double[][] way, double thick, int color, double alpha) {
        int last = way.length - 1;
        for (int j = 0; j < last; j++) {
            Vec3 a = p.p(way[j][0], way[j][1], way[j][2]);
            Vec3 b = p.p(way[j + 1][0], way[j + 1][1], way[j + 1][2]);
            spike(a, b, thick * p.size * (1 - j / (double) last), thick * p.size * (1 - (j + 1) / (double) last), color, "plain", alpha);
        }
    }

    /** A four-sided stick, or a point when the far end has no width. */
    private void spike(Vec3 a, Vec3 b, double wideA, double wideB, int color, String sprite, double alpha) {
        Vec3 along = b.subtract(a).normalize();
        Vec3 x = Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : along.cross(UP).normalize();
        Vec3 y = x.cross(along).normalize();
        Vec3 middle = a.add(b).scale(0.5);
        Vec3[] turn = {x, y, x.scale(-1), y.scale(-1)};
        for (int q = 0; q < 4; q++) {
            Vec3 m = turn[q];
            Vec3 n = turn[(q + 1) % 4];
            face(a.add(m.scale(wideA)), a.add(n.scale(wideA)), b.add(n.scale(wideB)), b.add(m.scale(wideB)), middle, sprite, color, alpha);
        }
    }

    // Breath

    private void breathe(int i, Vec3 from, Vec3 to, Mark mark, double age, double t) {
        double reach = DragonArt.ease(age / 5);
        double fade = Mth.clamp((BREATH - age) / 6, 0, 1);
        double hit = Mth.clamp((age - 4) / 4, 0, 1) * Mth.clamp((BREATH + 8 - age) / 10, 0, 1);
        switch (i) {
            case 0 -> fire(from, to, reach, fade, hit, t);
            case 1 -> frost(from, to, mark, reach, fade, hit, age, t);
            case 2 -> venom(from, to, reach, fade, hit, t);
            case 3 -> storm(from, to, mark, reach, fade, hit, t);
            default -> acid(from, to, mark, reach, fade, hit, t);
        }
        if (layer == Layer.GLOW) {
            art.billboard(to, 2.3 * hit, 2.3 * hit, 0, "glow", LIGHTS[i], 0.75 * hit);
            art.billboard(from, 0.8 * reach, 0.8 * reach, 0, "glow", DragonArt.mix(LIGHTS[i], 0xFFFFFF, 0.4), fade);
        }
    }

    private static Vec3 loose(Random random) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
    }

    private void line(Vec3 from, Vec3 to, double wideFrom, double wideTo, int color, double alpha) {
        if (layer != Layer.GLOW || alpha <= 0.01) {
            return;
        }
        int steps = 10;
        Vec3[] path = new Vec3[steps + 1];
        double[] wide = new double[steps + 1];
        for (int j = 0; j <= steps; j++) {
            path[j] = from.lerp(to, j / (double) steps);
            wide[j] = Mth.lerp(j / (double) steps, wideFrom, wideTo);
        }
        art.ribbon(path, wide, "glow_band", color, alpha);
    }

    private void fire(Vec3 from, Vec3 to, double reach, double fade, double hit, double t) {
        line(from, from.lerp(to, reach), 0.18, 0.75, 0xFFC04A, 0.65 * fade);
        for (int n = 0; n < 74; n++) {
            Random random = new Random(n * 37L);
            double k = (random.nextDouble() + t * 0.085) % 1;
            if (k > reach) {
                continue;
            }
            Vec3 at = from.lerp(to, k).add(loose(random).scale(0.05 + 0.34 * k)).add(0, 0.25 * k * k, 0);
            double size = 0.22 + 0.72 * k;
            if (layer == Layer.GLOW) {
                art.billboard(at, size, size, t * 0.2 + n, "dust" + n % 2, DragonArt.mix(0xFFF0A0, 0xFF4A0C, k * 1.15), fade);
            }
        }
        for (int n = 0; n < 34; n++) {
            Random random = new Random(n * 91L);
            double k = (random.nextDouble() + t * 0.05) % 1;
            Vec3 at = to.add(DragonArt.around(random.nextDouble() * TAU + t * 0.1, 0.9 * (1 - k * 0.6), -0.9 + 3.6 * k));
            double size = 0.75 * (1 - k * 0.6);
            if (layer == Layer.GLOW) {
                art.billboard(at, size, size, n + t * 0.15, "dust" + n % 2, DragonArt.mix(0xFFE27A, 0xFF3A08, k), hit * (1 - k * 0.7));
            }
        }
    }

    private void frost(Vec3 from, Vec3 to, Mark mark, double reach, double fade, double hit, double age, double t) {
        Vec3 end = from.lerp(to, reach);
        line(from, end, 0.30, 0.50, 0x4FC4FF, 0.75 * fade);
        line(from, end, 0.12, 0.20, 0xFFFFFF, fade);
        Vec3 way = to.subtract(from);
        Vec3 x = way.cross(UP).normalize();
        Vec3 y = x.cross(way).normalize();
        for (int n = 0; n < 46; n++) {
            Random random = new Random(n * 53L);
            double k = (random.nextDouble() + t * 0.075) % 1;
            if (k > reach) {
                continue;
            }
            double angle = k * 14 + n * Math.PI - t * 0.35;
            Vec3 at = from.lerp(to, k).add(x.scale(Math.cos(angle) * (0.25 + 0.35 * k))).add(y.scale(Math.sin(angle) * (0.25 + 0.35 * k)));
            if (layer == Layer.SOLID && n % 2 == 0) {
                Vec3 tip = at.add(way.normalize().scale(0.42)).add(loose(random).scale(0.05));
                spike(at, tip, 0.06, 0, 0xCFF2FF, "plain", 0.9 * fade);
            } else if (layer == Layer.GLOW) {
                art.billboard(at, 0.26, 0.26, 0, "glow", 0xBFF0FF, 0.7 * fade);
            }
        }
        // Ice breaks out of the ground around the foe.
        double grow = DragonArt.ease((age - 5) / 5);
        double shown = Mth.clamp((BREATH + 8 - age) / 5, 0, 1);
        for (int n = 0; n < 13 && grow > 0; n++) {
            Random random = new Random(n * 17L + 3);
            double angle = TAU * n / 13 + random.nextDouble() * 0.3;
            Vec3 base = mark.feet().add(DragonArt.around(angle, 0.75 + random.nextDouble() * 0.55, -0.1));
            Vec3 tip = base.add(DragonArt.around(angle, 0.45, 0)).add(0, (0.9 + random.nextDouble() * 1.3) * grow, 0);
            if (layer == Layer.SOLID) {
                spike(base, tip, 0.20 + 0.08 * random.nextDouble(), 0, n % 3 == 0 ? 0xE8FAFF : 0x8FD8F8, "plain", 0.88 * shown);
            } else {
                art.billboard(tip, 0.35, 0.35, 0, "glow", 0xBFF0FF, 0.6 * hit);
            }
        }
        if (layer == Layer.GLOW) {
            art.flat(mark.feet().add(0, 0.08, 0), 2.6 * grow, 0, "crack_glow", 0x9FE8FF, 0.9 * hit);
        }
    }

    private void venom(Vec3 from, Vec3 to, double reach, double fade, double hit, double t) {
        line(from, from.lerp(to, reach), 0.20, 0.55, 0x2FD060, 0.45 * fade);
        for (int n = 0; n < 60; n++) {
            Random random = new Random(n * 29L);
            double k = (random.nextDouble() + t * 0.055) % 1;
            if (k > reach) {
                continue;
            }
            Vec3 at = from.lerp(to, k).add(loose(random).scale(0.06 + 0.42 * k)).add(0, -0.7 * Math.sin(k * Math.PI), 0);
            double size = 0.28 + 0.80 * k;
            if (layer == Layer.SOLID) {
                art.billboard(at, size, size, t * 0.08 + n, "dust" + n % 2, n % 3 == 0 ? 0x7CF05A : 0x1F8A3A, 0.9 * fade);
            } else if (n % 2 == 0) {
                art.billboard(at, size * 0.8, size * 0.8, n, "dust0", 0x3CFF6A, 0.45 * fade);
            }
        }
        for (int n = 0; n < 40; n++) {
            Random random = new Random(n * 67L);
            double angle = random.nextDouble() * TAU + t * (0.05 + 0.06 * random.nextDouble());
            Vec3 at = to.add(DragonArt.around(angle, 0.4 + 1.3 * random.nextDouble(), -1.0 + 2.2 * random.nextDouble()));
            double size = 0.55 + 0.65 * random.nextDouble();
            if (layer == Layer.SOLID) {
                art.billboard(at, size, size, n + t * 0.04, "dust" + n % 2, n % 3 == 0 ? 0x66E04A : 0x1A7A32, 0.75 * hit);
            } else if (n % 3 == 0) {
                art.billboard(at.add(0, (t * 0.04 + random.nextDouble()) % 1, 0), 0.14, 0.14, 0, "bubble", 0xA8FF7A, hit);
            }
        }
    }

    private void bolt(Vec3 from, Vec3 to, double wild, double wide, long seed, double alpha) {
        int steps = 13;
        Random random = new Random(seed);
        Vec3[] path = new Vec3[steps + 1];
        double[] core = new double[steps + 1];
        double[] halo = new double[steps + 1];
        for (int j = 0; j <= steps; j++) {
            double k = j / (double) steps;
            path[j] = from.lerp(to, k).add(loose(random).scale(wild * Math.sin(Math.PI * k)));
            core[j] = wide;
            halo[j] = wide * 4.5;
        }
        art.ribbon(path, halo, "glow_band", 0x4A7AFF, 0.7 * alpha);
        art.ribbon(path, core, "glow_band", 0xFFFFFF, alpha);
        for (int fork = 0; fork < 3; fork++) {
            int at = 3 + random.nextInt(steps - 4);
            Vec3 a = path[at];
            Vec3 b = a.add(loose(random).scale(0.55));
            Vec3 c = b.add(loose(random).scale(0.45));
            art.ribbon(new Vec3[]{a, b, c}, new double[]{wide * 2, wide * 1.4, 0.01}, "glow_band", 0xA8C4FF, alpha);
        }
    }

    private void storm(Vec3 from, Vec3 to, Mark mark, double reach, double fade, double hit, double t) {
        if (layer != Layer.GLOW) {
            return;
        }
        long beat = (long) (t / 2);
        double flicker = 0.7 + 0.3 * new Random(beat * 7).nextDouble();
        Vec3 end = from.lerp(to, reach);
        for (int n = 0; n < 3; n++) {
            bolt(from, end, 0.30 + 0.12 * n, 0.09 - 0.02 * n, beat * 31 + n, fade * flicker);
        }
        // The sky answers.
        if (hit > 0) {
            bolt(mark.feet().add(0, 22, 0), mark.feet(), 0.75, 0.16, beat * 13, hit * flicker);
            art.flat(mark.feet().add(0, 0.09, 0), 3.0, 0.7, "crack_glow", 0xA8C4FF, hit * flicker);
            art.billboard(mark.feet().add(0, 0.6, 0), 3.4, 3.4, 0, "glow", 0xC8D8FF, 0.8 * hit * flicker);
        }
    }

    private void acid(Vec3 from, Vec3 to, Mark mark, double reach, double fade, double hit, double t) {
        double arc = 0.6 + from.distanceTo(to) * 0.13;
        int steps = 16;
        Vec3[] path = new Vec3[steps + 1];
        double[] wide = new double[steps + 1];
        for (int j = 0; j <= steps; j++) {
            double k = j / (double) steps * reach;
            path[j] = from.lerp(to, k).add(0, Math.sin(k * Math.PI) * arc, 0);
            wide[j] = 0.17 + 0.20 * k + 0.05 * Math.sin(k * 24 - t * 1.4);
        }
        if (layer == Layer.SOLID) {
            art.ribbon(path, wide, "glow_band", 0xB4B81E, 0.95 * fade);
        } else {
            art.ribbon(path, wide, "glow_band", 0xEFFF3A, 0.75 * fade);
        }
        for (int n = 0; n < 44; n++) {
            Random random = new Random(n * 43L);
            double k = (random.nextDouble() + t * 0.07) % 1;
            if (k > reach) {
                continue;
            }
            double fall = random.nextDouble();
            Vec3 at = from.lerp(to, k).add(0, Math.sin(k * Math.PI) * arc - fall * fall * 1.1 * k, 0).add(loose(random).scale(0.16));
            double size = 0.08 + 0.14 * random.nextDouble();
            if (layer == Layer.SOLID) {
                art.billboard(at, size, size, 0, "bubble", 0xE6F03A, fade);
            } else {
                art.billboard(at, size * 1.7, size * 1.7, 0, "glow", 0xE8FF3A, 0.8 * fade);
            }
        }
        if (layer == Layer.SOLID) {
            for (int n = 0; n < 7; n++) {
                art.flat(mark.feet().add(DragonArt.around(n * 2.4, 0.5 + 0.17 * n, 0.05 + n * 0.012)), 0.9 * hit, n, "dust" + n % 2, 0xC8D21E, hit);
            }
        }
        for (int n = 0; n < 26; n++) {
            Random random = new Random(n * 61L);
            double k = (random.nextDouble() + t * 0.04) % 1;
            Vec3 at = mark.feet().add(DragonArt.around(random.nextDouble() * TAU, 1.5 * random.nextDouble(), 0.1 + 1.9 * k));
            double size = 0.10 + 0.14 * random.nextDouble();
            if (layer == Layer.SOLID && n % 2 == 0) {
                art.billboard(at, 0.5 * k + 0.2, 0.5 * k + 0.2, n, "dust0", 0xB8C43A, 0.5 * hit * (1 - k));
            } else if (layer == Layer.GLOW) {
                art.billboard(at, size, size, 0, "bubble", 0xF0FF5A, hit * (1 - k));
            }
        }
    }
}
