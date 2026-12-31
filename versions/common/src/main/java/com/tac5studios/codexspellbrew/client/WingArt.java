package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.wish.Dragon;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The shape of a pair of dragon wings. Measured in blocks from between the shoulder blades: x to the side, y up, z away from the back. */
final class WingArt {
    /** Takes the finished faces. The corners' places on the sheet run from 0 to 1. */
    interface Sink {
        void face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] u, float[] v);
    }

    /**
     * How the wings are held.
     *
     * @param open from shut at 0 to wide at 1
     * @param lift of the beat, in degrees
     * @param air  how much of it the skin has caught
     * @param lies 1 for a body that lies in the air, so that beating means away from the back; 0 for one that stands upright, so that it means up along it
     */
    record Hold(double open, double lift, double air, double lies) {
    }

    /** Skin between fingers, feathers, or skin with spines that stand out. */
    private enum Kind { SKIN, FEATHERS, FIN }

    private static final float SHEET_WIDTH = 96;
    private static final float SHEET_HEIGHT = 64;
    private static final int STEPS = 4;
    private static final int ACROSS = 4;
    private static final double[] OPEN = {14, -16, -43, -70};
    private static final double[] SHUT = {-64, -73, -82, -91};
    private static final double[] LENGTHS = {1.42, 1.30, 1.10, 0.86};

    private final Sink sink;
    private final Kind kind;
    private final Hold hold;
    private final double side;
    private final double scallop;
    private final double sweep;

    private WingArt(Dragon dragon, Hold hold, double side, Sink sink) {
        this.sink = sink;
        this.hold = hold;
        this.side = side;
        kind = switch (dragon) {
            case QUETZALCOATL -> Kind.FEATHERS;
            case LEVIATHAN, JORMUNGANDR -> Kind.FIN;
            default -> Kind.SKIN;
        };
        scallop = kind == Kind.FIN ? 0.30 : dragon == Dragon.NIDHOGGR || dragon == Dragon.VRITRA ? 0.12 : 0.20;
        sweep = Mth.lerp(hold.open, 34, 16);
    }

    static void draw(Dragon dragon, Hold hold, Sink sink) {
        new WingArt(dragon, hold, 1, sink).wing();
        new WingArt(dragon, hold, -1, sink).wing();
    }

    /** From flat on the wing (out, up, thickness) into place on the back. */
    private Vec3 place(double out, double up, double depth) {
        double turn = Math.toRadians(sweep);
        double lift = Math.toRadians(hold.lift * hold.open * Mth.lerp(hold.lies, 0.4, 1));
        double raise = Math.toRadians(hold.lift * hold.open * (1 - hold.lies) * 0.85) * Mth.clamp(0.4 + out * 0.5, 0.4, 1);
        double level = out;
        out = level * Math.cos(raise) - up * Math.sin(raise);
        up = level * Math.sin(raise) + up * Math.cos(raise);
        // The tips move most, the shoulder hardly at all.
        double beat = lift * Mth.clamp(out / 1.2, 0.25, 1.25);
        double x = out * Math.cos(beat);
        double back = depth + out * Math.sin(beat);
        return new Vec3(side * (0.07 + x * Math.cos(turn) - back * Math.sin(turn)), up, 0.04 + x * Math.sin(turn) + back * Math.cos(turn));
    }

    private static double[] step(double[] from, double degrees, double length) {
        return new double[] {from[0] + Math.cos(Math.toRadians(degrees)) * length, from[1] + Math.sin(Math.toRadians(degrees)) * length};
    }

    private void wing() {
        double open = hold.open;
        double[] shoulder = {0, 0};
        double[] elbow = step(shoulder, Mth.lerp(open, 38, 34), 0.42);
        double[] wrist = step(elbow, Mth.lerp(open, 80, 46), Mth.lerp(open, 0.5, 0.62));
        double[] hip = {0.02, Mth.lerp(open, -0.62, -0.58)};
        bone(shoulder, elbow, 0.062, 0.05);
        bone(elbow, wrist, 0.05, 0.04);
        claw(wrist, Mth.lerp(open, 100, 82), 0.20, 0.035);
        if (kind == Kind.FEATHERS) {
            feathers(shoulder, elbow, wrist);
            return;
        }
        double[][][] fingers = new double[LENGTHS.length][STEPS + 1][];
        for (int f = 0; f < fingers.length; f++) {
            double at = Mth.lerp(open, SHUT[f], OPEN[f]);
            fingers[f][0] = wrist;
            for (int i = 1; i <= STEPS; i++) {
                // Each finger bends a little further down towards its tip.
                fingers[f][i] = step(fingers[f][i - 1], at - (i - 1.5) * 7 * open, LENGTHS[f] / STEPS);
            }
            for (int i = 0; i < STEPS; i++) {
                bone(fingers[f][i], fingers[f][i + 1], 0.034 - i * 0.006, 0.028 - i * 0.006);
            }
            claw(fingers[f][STEPS], at - 2.5 * 7 * open, kind == Kind.FIN ? 0.17 : 0.09, 0.013);
        }
        for (int f = 0; f + 1 < fingers.length; f++) {
            panel(f, fingers[f], fingers[f + 1]);
        }
        // The last piece of skin runs from the short finger back along the arm to the body.
        double[][] arm = {wrist, mid(wrist, elbow, 0.6), elbow, mid(shoulder, hip, 0.25), hip};
        panel(4, fingers[LENGTHS.length - 1], arm);
    }

    private static double[] mid(double[] a, double[] b, double k) {
        return new double[] {Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1])};
    }

    private Vec3 skin(double[][] a, double[][] b, double along, double across) {
        // Between two fingers the edge swings back in.
        along *= 1 - scallop * 4 * across * (1 - across) * Mth.lerp(hold.open, 0.5, 1);
        double at = along * STEPS;
        int i = Math.min(STEPS - 1, (int) at);
        double[] p = mid(mid(a[i], a[i + 1], at - i), mid(b[i], b[i + 1], at - i), across);
        double belly = Math.sin(Math.PI * across) * along * (0.05 + hold.air * 0.12);
        // Shut wings fall into folds.
        belly += (1 - hold.open) * 0.05 * Math.sin(Math.PI * across) * along;
        return place(p[0], p[1], belly);
    }

    private void panel(int number, double[][] a, double[][] b) {
        for (int i = 0; i < STEPS; i++) {
            for (int j = 0; j < ACROSS; j++) {
                double t0 = i / (double) STEPS;
                double t1 = (i + 1) / (double) STEPS;
                double s0 = j / (double) ACROSS;
                double s1 = (j + 1) / (double) ACROSS;
                float u0 = (number + (float) s0) * 16 / SHEET_WIDTH;
                float u1 = (number + (float) s1) * 16 / SHEET_WIDTH;
                float v0 = (float) t0 * 32 / SHEET_HEIGHT;
                float v1 = (float) t1 * 32 / SHEET_HEIGHT;
                sink.face(skin(a, b, t0, s0), skin(a, b, t0, s1), skin(a, b, t1, s1), skin(a, b, t1, s0), new float[] {u0, u1, u1, u0}, new float[] {v0, v0, v1, v1});
            }
        }
    }

    private void bone(double[] from, double[] to, double thick, double thin) {
        limb(from, to, thick, thin, 0, 32, 8, 16);
    }

    private void claw(double[] from, double degrees, double length, double thick) {
        limb(from, step(from, degrees, length), thick, 0.004, 8, 32, 8, 16);
    }

    /** A four-sided stick that gets thinner. */
    private void limb(double[] from, double[] to, double thick, double thin, int x, int y, int width, int height) {
        double dx = to[0] - from[0];
        double dy = to[1] - from[1];
        double length = Math.max(1.0E-6, Math.sqrt(dx * dx + dy * dy));
        double nx = -dy / length;
        double ny = dx / length;
        Vec3[] near = new Vec3[4];
        Vec3[] far = new Vec3[4];
        for (int i = 0; i < 4; i++) {
            double out = i == 0 || i == 3 ? -1 : 1;
            double deep = i < 2 ? -1 : 1;
            near[i] = place(from[0] + nx * out * thick, from[1] + ny * out * thick, deep * thick);
            far[i] = place(to[0] + nx * out * thin, to[1] + ny * out * thin, deep * thin);
        }
        float v0 = y / SHEET_HEIGHT;
        float v1 = (y + height) / SHEET_HEIGHT;
        for (int i = 0; i < 4; i++) {
            int next = (i + 1) % 4;
            float u0 = (x + i % 2 * width / 2F) / SHEET_WIDTH;
            float u1 = u0 + width / 2F / SHEET_WIDTH;
            sink.face(near[i], near[next], far[next], far[i], new float[] {u0, u1, u1, u0}, new float[] {v0, v0, v1, v1});
        }
    }

    // Feathers

    private void feathers(double[] shoulder, double[] elbow, double[] wrist) {
        double open = hold.open;
        double[] tip = step(wrist, Mth.lerp(open, -70, 18), 0.30);
        bone(wrist, tip, 0.04, 0.02);
        row(shoulder, elbow, wrist, tip, 13, 1.38, 0.60, 0, 0.000, 0.115);
        row(shoulder, elbow, wrist, tip, 12, 0.84, 0.44, 1, 0.022, 0.105);
        row(shoulder, elbow, wrist, tip, 12, 0.46, 0.30, 2, 0.044, 0.095);
    }

    /** One row of feathers from the tip of the wing to the shoulder, the outer ones long and reaching out, the inner ones short and hanging. */
    private void row(double[] shoulder, double[] elbow, double[] wrist, double[] tip, int count, double longest, double shortest, int picture, double over, double half) {
        double open = hold.open;
        for (int i = 0; i < count; i++) {
            double k = i / (count - 1.0);
            double at = k * 3;
            double[] root = at < 1 ? mid(tip, wrist, at) : at < 2 ? mid(wrist, elbow, at - 1) : mid(elbow, shoulder, at - 2);
            double degrees = Mth.lerp(open, Mth.lerp(k, -80, -96), Mth.lerp(Math.pow(k, 0.8), 6, -98));
            double length = Mth.lerp(Math.pow(k, 0.9), longest, shortest);
            double[] end = step(root, degrees, length);
            double nx = Math.cos(Math.toRadians(degrees + 90)) * half;
            double ny = Math.sin(Math.toRadians(degrees + 90)) * half;
            // Every feather lies a little over the next one, on both faces of the wing.
            for (int face = over == 0 ? 1 : -1; face <= 1; face += 2) {
                double lie = face * (over + 0.004) + i * 0.0015;
                double bend = hold.air * 0.10 * length;
                float u0 = (16 + picture * 8) / SHEET_WIDTH;
                float u1 = u0 + 8 / SHEET_WIDTH;
                float v0 = 32 / SHEET_HEIGHT;
                float v1 = (32 + (picture == 2 ? 24 : 32)) / SHEET_HEIGHT;
                sink.face(place(root[0] - nx, root[1] - ny, lie), place(root[0] + nx, root[1] + ny, lie), place(end[0] + nx, end[1] + ny, lie + bend), place(end[0] - nx, end[1] - ny, lie + bend),
                        new float[] {u0, u1, u1, u0}, new float[] {v0, v0, v1, v1});
            }
        }
    }
}
