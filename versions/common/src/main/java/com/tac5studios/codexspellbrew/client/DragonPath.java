package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.wish.Summoning;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The one line Aurelios flies along: through the aurora, down and round the caller, and into the lying eight he rests in.
 * His head goes first and his body follows over the same line. Here x is ahead of the caller, y up and z to the right.
 */
final class DragonPath {
    /** Across the sky, then down and round the caller one and a half times. */
    private static final double[][] FLIGHT = {
            {64, 61, 6}, {61, 59, 25}, {50, 57, 34}, {42, 54, 23}, {43, 51, 4}, {46, 54, -15}, {41, 51, -31}, {31, 48, -27}, {31, 46, -10}, {35, 45, 6},
            {31, 42, 23}, {17, 36, 34}, {0, 30, 34}, {-15, 24, 23}, {-22, 18, 4}, {-17, 15, -16}, {0, 17, -25}, {17, 21, -18}, {24, 18, 0}, {17, 13, 18}, {0, 15, 26},
            {-17, 20, 18}, {-25, 21, -1}, {-17, 16, -20}, {0, 13, -30}, {14, 13, -29}};
    /** The eight: half its width, half its height, and where its middle is. */
    private static final double WIDE = 18;
    private static final double TALL = 8.5;
    private static final double MIDDLE = 20;
    private static final double BACK = 23.5;
    /** How far it comes forward from the first crossing to the last, so he lies over himself instead of through himself. */
    private static final double LAYERS = 6.6;
    /** Where on the eight his tail ends up, before the first crossing. */
    private static final double TAIL = -1.0;
    private static final Vec3 HEAD = new Vec3(8.5, 11.5, 0);
    private static final double SAMPLE = 0.5;

    private static final double DRIFT = 0.05;
    private static final double SPEEDS_UP = 45;
    private static final double SLOWS_DOWN = 120;

    private static final Vec3[] POINTS;
    /** Which way his back points. */
    private static final Vec3[] BACKS;
    /** From nose to tail. */
    static final double LENGTH;
    private static final double TOP_SPEED;

    static {
        List<Vec3> rough = new ArrayList<>();
        for (int i = 0; i + 1 < FLIGHT.length; i++) {
            for (int k = 0; k < 24; k++) {
                rough.add(curve(i, k / 24.0));
            }
        }
        int flown = rough.size();
        for (int i = 0; i <= 480; i++) {
            rough.add(eight(Mth.lerp(i / 480.0, TAIL, Math.PI * 2)));
        }
        // The neck: out of the last crossing, forward and down to the caller.
        Vec3 from = rough.getLast();
        Vec3 out = from.subtract(rough.get(rough.size() - 2)).normalize().scale(17);
        Vec3 in = new Vec3(-1, -0.95, 0).normalize().scale(15);
        for (int i = 1; i <= 60; i++) {
            double k = i / 60.0;
            double kk = k * k;
            double kkk = kk * k;
            rough.add(from.scale(2 * kkk - 3 * kk + 1).add(out.scale(kkk - 2 * kk + k)).add(HEAD.scale(3 * kk - 2 * kkk)).add(in.scale(kkk - kk)));
        }
        // Even steps, so that a step along it is always the same distance.
        List<Vec3> even = new ArrayList<>();
        double carried = 0;
        double restsFrom = 0;
        for (int i = 0; i + 1 < rough.size(); i++) {
            Vec3 a = rough.get(i);
            Vec3 b = rough.get(i + 1);
            double far = a.distanceTo(b);
            if (i == flown) {
                restsFrom = even.size() * SAMPLE;
            }
            while (carried < far) {
                even.add(a.lerp(b, carried / far));
                carried += SAMPLE;
            }
            carried -= far;
        }
        POINTS = even.toArray(Vec3[]::new);
        LENGTH = (POINTS.length - 1) * SAMPLE - restsFrom;
        TOP_SPEED = ((POINTS.length - 1) * SAMPLE - LENGTH - DRIFT * (Summoning.WAKE - Summoning.FORM)) / (Summoning.FLIGHT - SPEEDS_UP / 2 - SLOWS_DOWN / 2);
        BACKS = new Vec3[POINTS.length];
        Vec3 last = new Vec3(0, 1, 0);
        for (int i = 0; i < POINTS.length; i++) {
            Vec3 along = way(i);
            Vec3 lean = new Vec3(0, 1, 0);
            double resting = DragonArt.ease((i * SAMPLE - restsFrom + 4) / 14);
            double necks = DragonArt.ease((i - (POINTS.length - 1) + 44) / 26.0);
            if (resting > 0) {
                // In the eight his back is on the outside of each loop; over the crossings it turns past the caller.
                Vec3 p = POINTS[i];
                double side = Math.abs(p.z) / WIDE;
                Vec3 loop = new Vec3(p.x, MIDDLE, Math.signum(p.z) * WIDE * 0.62);
                Vec3 outside = p.subtract(loop);
                outside = outside.lengthSqr() < 1.0E-6 ? lean : outside.normalize();
                Vec3 across = new Vec3(-0.75, 0.65, 0);
                Vec3 there = across.lerp(outside, DragonArt.ease((side - 0.10) / 0.30));
                lean = lean.lerp(there, resting * (1 - necks));
            }
            Vec3 now = lean.subtract(along.scale(lean.dot(along)));
            // Never a sudden twist.
            Vec3 kept = last.subtract(along.scale(last.dot(along)));
            now = kept.normalize().scale(0.90).add(now.scale(0.10));
            now = now.subtract(along.scale(now.dot(along))).normalize();
            BACKS[i] = now;
            last = now;
        }
    }

    private static Vec3 curve(int i, double k) {
        double[] a = FLIGHT[Math.max(0, i - 1)];
        double[] b = FLIGHT[i];
        double[] c = FLIGHT[i + 1];
        Vec3 first = eight(TAIL);
        Vec3 next = eight(TAIL + 0.35);
        // The last stretch runs smoothly into the eight.
        double[] d = i + 2 < FLIGHT.length ? FLIGHT[i + 2] : new double[]{next.x, next.y, next.z};
        if (i + 2 == FLIGHT.length) {
            c = new double[]{first.x, first.y, first.z};
        }
        double[] v = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            v[axis] = 0.5 * (2 * b[axis] + (c[axis] - a[axis]) * k + (2 * a[axis] - 5 * b[axis] + 4 * c[axis] - d[axis]) * k * k + (3 * b[axis] - a[axis] - 3 * c[axis] + d[axis]) * k * k * k);
        }
        return new Vec3(v[0], v[1], v[2]);
    }

    /** The lying eight, once round for a full turn, starting and ending in its middle. Both loops hang at the same distance, so they look the same size. */
    static Vec3 eight(double turn) {
        return new Vec3(BACK - LAYERS / 2 * (DragonArt.ease(turn / (Math.PI / 2)) + DragonArt.ease((turn - Math.PI * 1.5) / (Math.PI / 2))), MIDDLE + TALL * Math.sin(2 * turn), WIDE * Math.sin(turn));
    }

    private static Vec3 way(int i) {
        return POINTS[Math.min(POINTS.length - 1, i + 1)].subtract(POINTS[Math.max(0, i - 1)]).normalize();
    }

    /** How far along the line his nose is. */
    static double nose(double time) {
        double drift = DRIFT * Mth.clamp(time - Summoning.FORM, 0, Summoning.WAKE - Summoning.FORM);
        double t = Mth.clamp(time - Summoning.WAKE, 0, Summoning.FLIGHT);
        double cruise = Summoning.FLIGHT - SPEEDS_UP - SLOWS_DOWN;
        double flown = ramp(Math.min(1, t / SPEEDS_UP)) * SPEEDS_UP + Mth.clamp(t - SPEEDS_UP, 0, cruise);
        double k = Mth.clamp((t - SPEEDS_UP - cruise) / SLOWS_DOWN, 0, 1);
        flown += (k - ramp(k)) * SLOWS_DOWN;
        return LENGTH + drift + flown * TOP_SPEED;
    }

    /** The distance covered while the speed rises smoothly from nothing to 1. */
    private static double ramp(double k) {
        return k * k * k - k * k * k * k / 2;
    }

    /** 0 while he flies, 1 when he has come to rest. */
    static double settled(double time) {
        return DragonArt.ease((time - Summoning.WAKE - Summoning.FLIGHT + 45) / 60);
    }

    /** How hard he works through the air, 0 to 1. */
    static double effort(double time) {
        return DragonArt.ease((time - Summoning.WAKE) / 40) * (1 - DragonArt.ease((time - Summoning.WAKE - Summoning.FLIGHT + 90) / 90));
    }

    private static Vec3 pick(Vec3[] from, double distance) {
        double p = Mth.clamp(distance / SAMPLE, 0, from.length - 1.001);
        int i = (int) p;
        return from[i].lerp(from[i + 1], p - i);
    }

    static Vec3 along(double distance) {
        return pick(POINTS, distance + 1).subtract(pick(POINTS, distance - 1)).normalize();
    }

    static Vec3 back(double distance) {
        return pick(BACKS, distance);
    }

    /** A point of his body, from the nose (0) to the tail (1), with the waves that carry him through the air. */
    static Vec3 body(double u, double time) {
        double at = nose(time) - u * LENGTH;
        Vec3 along = along(at);
        Vec3 back = back(at);
        Vec3 side = along.cross(back);
        double effort = effort(time);
        // Waves run from the head to the tail and grow on the way.
        double wave = u * LENGTH / 24 * Math.PI * 2 - time * 0.21;
        double grows = DragonArt.ease(u / 0.22) * (0.75 + 0.6 * u);
        double sway = Math.sin(wave) * 2.3 * effort * grows;
        double heave = Math.sin(wave * 0.8 + 1.2) * 1.5 * effort * grows;
        // At rest he only breathes.
        double calm = (1 - effort) * DragonArt.ease(u / 0.12);
        sway += Math.sin(u * 19 - time * 0.045) * 0.28 * calm;
        heave += Math.sin(u * 15 - time * 0.038 + 2) * 0.30 * calm;
        return pick(POINTS, at).add(side.scale(sway)).add(back.scale(heave)).add(0, Math.sin(time * 0.035) * 0.4, 0);
    }

    private DragonPath() {
    }
}
