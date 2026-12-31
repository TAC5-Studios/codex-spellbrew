package com.tac5studios.codexspellbrew.client;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The ice that grips a frozen body: a clear block around it and crystals bursting out of the ground. Feet at 0, 0, 0. */
final class IceShape {
    /** Corners in order, and how dense and how bright the face is. */
    record Face(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float alpha, float light) {
        /** True when the camera, at the given spot, looks at the front of this face. */
        boolean faces(Vec3 camera) {
            return b.subtract(a).cross(c.subtract(a)).dot(camera.subtract(a)) > 0;
        }
    }

    private record Crystal(double angle, double distance, double lean, double height, double thickness, double delay) {
    }

    private static final int CRYSTALS = 13;

    private final double half;
    private final double height;
    private final List<Crystal> crystals = new ArrayList<>();

    IceShape(double width, double height, long seed) {
        this.half = width * 0.5 + 0.09;
        this.height = height;
        Random random = new Random(seed);
        for (int i = 0; i < CRYSTALS; i++) {
            boolean tall = i % 3 == 0;
            crystals.add(new Crystal((i + random.nextDouble() * 0.6) * Math.PI * 2 / CRYSTALS, half * (1.0 + random.nextDouble() * 0.28),
                    0.16 + random.nextDouble() * 0.30, height * (tall ? 0.62 + random.nextDouble() * 0.30 : 0.24 + random.nextDouble() * 0.28),
                    (tall ? 0.105 : 0.075) * (0.7 + width * 0.5), random.nextDouble() * 0.35));
        }
    }

    /** grown runs from 0 to 1 as the ice shoots up. */
    List<Face> faces(double grown) {
        List<Face> out = new ArrayList<>();
        for (Crystal crystal : crystals) {
            double k = Math.min(1, Math.max(0, (grown - crystal.delay()) / 0.65));
            if (k > 0) {
                crystal(out, crystal, 1 - (1 - k) * (1 - k));
            }
        }
        double top = height * 0.93 * (1 - (1 - grown) * (1 - grown));
        if (top > 0.02) {
            box(out, top);
        }
        return out;
    }

    private void box(List<Face> out, double top) {
        double high = half * 0.88;
        Vec3[] base = square(half, 0, Math.PI / 4);
        Vec3[] lid = square(high, top, Math.PI / 4);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            out.add(new Face(base[j], base[i], lid[i], lid[j], 0.46F, i % 2 == 0 ? 0.92F : 0.78F));
        }
        out.add(new Face(lid[3], lid[2], lid[1], lid[0], 0.55F, 1F));
    }

    private static void crystal(List<Face> out, Crystal c, double k) {
        Vec3 foot = new Vec3(Math.cos(c.angle()) * c.distance(), 0, Math.sin(c.angle()) * c.distance());
        Vec3 along = new Vec3(Math.cos(c.angle()) * c.lean(), 1, Math.sin(c.angle()) * c.lean()).normalize();
        Vec3 shoulder = foot.add(along.scale(c.height() * k * 0.68));
        Vec3 tip = foot.add(along.scale(c.height() * k));
        Vec3[] ring = square(c.thickness() * k * 1.41, 0, c.angle());
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            float light = i == 0 ? 1F : i == 2 ? 0.66F : 0.84F;
            Vec3 a = foot.add(ring[i]);
            Vec3 b = foot.add(ring[j]);
            Vec3 sa = shoulder.add(ring[i].scale(0.86));
            Vec3 sb = shoulder.add(ring[j].scale(0.86));
            out.add(new Face(b, a, sa, sb, 0.94F, light));
            out.add(new Face(sb, sa, tip, tip, 0.97F, Math.min(1F, light + 0.12F)));
        }
    }

    // Four corners around the middle; reach is the distance to a side for the block, to a corner for crystals.
    private static Vec3[] square(double reach, double y, double turn) {
        Vec3[] out = new Vec3[4];
        double r = reach * (turn == Math.PI / 4 ? Math.sqrt(2) : 1);
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2;
            out[i] = new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
        }
        return out;
    }
}
