package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.network.Vision.Kind;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** The shapes of the God enchants' visuals. Everything is measured from the spot or the feet of the body it belongs to. */
final class DragonArt {
    /** Solid parts cover what is behind them, glowing parts add light. Each is drawn in a pass of its own. */
    enum Layer { SOLID, GLOW }

    /** Where the shapes end up: the game's particle buffer, or a picture when they are checked outside of it. */
    interface Brush {
        /** The camera, measured from the same spot as the shapes. */
        Vec3 eye();

        /** Corners run a (left bottom), b (right bottom), c (right top), d (left top). */
        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, String sprite, int rgb, double alpha);
    }

    /** Another body the visual reaches for: where its feet are and how tall it is. */
    record Mark(Vec3 feet, double height) {
    }

    /** What is known about the thing being drawn. Angles in degrees, sizes in blocks. */
    record Scene(Kind kind, double time, double life, Vec3 detail, double width, double height, double yaw, double pitch, boolean inside, List<Mark> marks) {
        double k() {
            return Mth.clamp(time / Math.max(1, life), 0, 1);
        }
    }

    private static final double TAU = Math.PI * 2;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private final Brush brush;
    private final Vec3 eye;

    DragonArt(Brush brush) {
        this.brush = brush;
        eye = brush.eye();
    }

    static void draw(Scene s, Layer layer, Brush brush) {
        DragonArt art = new DragonArt(brush);
        switch (s.kind) {
            case OUROBOROS -> art.ouroboros(s, layer);
            case SUN_CHARGE -> art.sunCharge(s, layer);
            case SUN -> art.sun(s, layer);
            case BLAST -> art.blast(s, layer);
            case LEVIATHAN -> art.leviathan(s, layer);
            case TIAMAT -> new TiamatArt(art, brush).draw(s, layer);
            case FAFNIR -> art.fafnir(s, layer);
            case CYCLONE -> art.cyclone(s, layer);
            case ROOTS -> art.roots(s, layer);
            case SERPENT_RING -> art.serpentRing(s, layer);
            case ECLIPSE -> art.eclipse(s, layer);
            case EYES -> art.eyes(s, layer);
            case CRUMBLE -> art.crumble(s, layer);
            case SHOCKWAVE -> art.shockwave(s, layer);
            case ATTUNE -> new AttuneArt(art).draw(s, layer);
        }
    }

    // Tools

    static double ease(double k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** 0 to 1 over the first ticks and back to 0 over the last. */
    private static double fade(Scene s, double in, double out) {
        return Mth.clamp(Math.min(s.time / in, (s.life - s.time) / out), 0, 1);
    }

    static Vec3 around(double angle, double radius, double y) {
        return new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    static Vec3 facing(double yaw) {
        return Vec3.directionFromRotation(0, (float) yaw);
    }

    static int mix(int a, int b, double k) {
        k = Mth.clamp(k, 0, 1);
        int r = (int) Mth.lerp(k, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(k, a >> 8 & 255, b >> 8 & 255);
        int bl = (int) Mth.lerp(k, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }

    private Vec3 screenRight(Vec3 at) {
        Vec3 way = at.subtract(eye).cross(UP);
        return way.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : way.normalize();
    }

    /** A picture turned to the camera. A negative width mirrors it. */
    void billboard(Vec3 at, double halfWidth, double halfHeight, double roll, String sprite, int rgb, double alpha) {
        if (alpha <= 0.004) {
            return;
        }
        Vec3 right = screenRight(at);
        Vec3 up = right.cross(at.subtract(eye)).normalize();
        double c = Math.cos(roll);
        double s = Math.sin(roll);
        Vec3 x = right.scale(c).add(up.scale(s)).scale(halfWidth);
        Vec3 y = up.scale(c).subtract(right.scale(s)).scale(halfHeight);
        brush.quad(at.subtract(x).subtract(y), at.add(x).subtract(y), at.add(x).add(y), at.subtract(x).add(y), sprite, rgb, alpha);
    }

    /** A picture lying on the ground. */
    void flat(Vec3 at, double radius, double turn, String sprite, int rgb, double alpha) {
        if (alpha > 0.004) {
            brush.quad(at.add(around(turn + TAU * 0.625, radius * 1.4142, 0)), at.add(around(turn + TAU * 0.875, radius * 1.4142, 0)),
                    at.add(around(turn + TAU * 0.125, radius * 1.4142, 0)), at.add(around(turn + TAU * 0.375, radius * 1.4142, 0)), sprite, rgb, alpha);
        }
    }

    /** A band along the points, turned to the camera, with one tile of the picture per step. */
    void ribbon(Vec3[] points, double[] halfWidths, String sprite, int rgb, double alpha) {
        Vec3[] sides = new Vec3[points.length];
        for (int i = 0; i < points.length; i++) {
            Vec3 along = points[Math.min(points.length - 1, i + 1)].subtract(points[Math.max(0, i - 1)]);
            Vec3 side = along.cross(points[i].subtract(eye));
            sides[i] = side.lengthSqr() < 1.0E-9 ? new Vec3(0, halfWidths[i], 0) : side.normalize().scale(halfWidths[i]);
            // Never lets the band flip over between two steps.
            if (i > 0 && sides[i].dot(sides[i - 1]) < 0) {
                sides[i] = sides[i].scale(-1);
            }
        }
        for (int i = 0; i + 1 < points.length; i++) {
            brush.quad(points[i].subtract(sides[i]), points[i + 1].subtract(sides[i + 1]), points[i + 1].add(sides[i + 1]), points[i].add(sides[i]), sprite, rgb, alpha);
        }
    }

    /** A dragon's head at the end of a band, looking the way it goes. */
    private void head(Vec3 at, Vec3 way, double size, int rgb, double alpha, int eyeColor, Layer layer, Layer skin) {
        Vec3 right = screenRight(at);
        Vec3 up = right.cross(at.subtract(eye)).normalize();
        double x = way.dot(right);
        double y = way.dot(up);
        boolean left = x < 0;
        double roll = Math.atan2(y, Math.abs(x) + 1.0E-6);
        roll = Mth.clamp(roll, -1.35, 1.35) * (left ? -1 : 1);
        if (layer == skin) {
            billboard(at, left ? -size : size, size, roll, "head", rgb, alpha);
        }
        if (layer == Layer.GLOW) {
            billboard(at, left ? -size : size, size, roll, "head_eye", eyeColor, Math.min(1, alpha * 1.6));
        }
    }

    // Ouroboros: winds up around the body, closes into a ring, bites its tail and bursts into light.

    private void ouroboros(Scene s, Layer layer) {
        double close = 34;
        double headAngle = ease(s.time / close) * TAU * 3.2;
        double after = Mth.clamp((s.time - close) / (s.life - close), 0, 1);
        double radius = (s.width * 0.5 + 0.62) * (1 + 0.25 * Math.sin(after * Math.PI)) * (1 - 0.35 * after * after);
        int steps = 44;
        Vec3[] points = new Vec3[steps + 1];
        double[] widths = new double[steps + 1];
        int count = 0;
        for (int i = steps; i >= 0; i--) {
            double back = i / (double) steps;
            double angle = headAngle - back * TAU * 0.96;
            if (angle < 0) {
                continue;
            }
            points[count] = around(angle, radius, 0.15 + (s.height * 0.62) * Math.min(1, angle / (TAU * 2)));
            widths[count++] = 0.15 * Math.min(1, (1.03 - back) * 3.2) * (1 - after * 0.6);
        }
        if (count < 2) {
            return;
        }
        Vec3[] body = Arrays.copyOf(points, count);
        double[] wide = Arrays.copyOf(widths, count);
        double solid = 1 - after;
        if (layer == Layer.SOLID) {
            ribbon(body, wide, "scale", 0xFFC93A, solid);
        } else {
            for (int i = 0; i < wide.length; i++) {
                wide[i] *= 2.6;
            }
            ribbon(body, wide, "glow_band", 0xFF9A1E, 0.35 + 0.55 * Math.sin(after * Math.PI));
        }
        Vec3 way = body[count - 1].subtract(body[count - 2]).normalize();
        head(body[count - 1].add(way.scale(0.16)), way, 0.36 * (1 - 0.5 * after), 0xFFD65A, solid, 0xFF5A1E, layer, Layer.SOLID);
        if (layer == Layer.GLOW && after > 0) {
            Vec3 middle = new Vec3(0, s.height * 0.62, 0);
            billboard(middle, 3.2 * ease(after), 3.2 * ease(after), 0, "glow", 0xFFD76A, Math.sin(after * Math.PI));
            Random random = new Random(7);
            for (int i = 0; i < 34; i++) {
                Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.8 + 0.3, random.nextGaussian()).normalize().scale(after * (1.4 + random.nextDouble() * 2.4));
                double size = 0.10 * (1 - after);
                billboard(middle.add(out).add(0, -after * after * 1.2, 0), size, size, 0, "glow", 0xFFE79A, 1 - after);
            }
        }
    }

    // Bahamut

    private Vec3 hand(Scene s) {
        return new Vec3(0, s.height * 0.85, 0).add(Vec3.directionFromRotation((float) s.pitch, (float) s.yaw).scale(1.7)).add(0, s.inside ? 0.75 : 0.45, 0);
    }

    private void sunCharge(Scene s, Layer layer) {
        double k = Mth.clamp(s.time / Math.max(1, s.detail.x), 0, 1);
        // Smaller for whoever holds it, so it never hides what they aim at.
        double size = (0.10 + 0.36 * ease(k)) * (1 + 0.04 * Math.sin(s.time * 0.9)) * (s.inside ? 0.5 : 1);
        Vec3 at = hand(s);
        ball(at, size, s.time, layer);
        if (layer == Layer.GLOW) {
            // Embers falling into it.
            for (int i = 0; i < 16; i++) {
                double phase = (s.time * 0.055 + i * 0.377) % 1;
                Random random = new Random(i * 31L + (long) (s.time * 0.055 + i * 0.377));
                Vec3 from = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale((1 - phase) * (1 - phase) * 2.0 + size * 0.5);
                billboard(at.add(from), 0.07, 0.07, 0, "glow", mix(0xFF7A1E, 0xFFE9A8, phase), phase);
            }
        }
    }

    private void ball(Vec3 at, double size, double time, Layer layer) {
        if (layer == Layer.SOLID) {
            billboard(at, size * 1.75, size * 1.75, time * 0.10, "sun_shell", 0xFFFFFF, 1);
            billboard(at, size * 1.55, size * 1.55, -time * 0.16, "sun_shell", 0xC9B0FF, 0.7);
        } else {
            billboard(at, size * 1.35, size * 1.35, 0, "sun_core", 0xFFFFFF, 1);
            billboard(at, size * 3.0, size * 3.0, 0, "glow", 0x8A46FF, 0.55);
            billboard(at, size * 2.0, size * 2.0, 0, "glow", 0xFFB84A, 0.6);
        }
    }

    private void sun(Scene s, Layer layer) {
        Vec3 at = s.detail.scale(s.time);
        if (layer == Layer.GLOW) {
            Vec3 back = s.detail.normalize().scale(-1);
            double length = Math.min(9, at.length());
            for (int i = 0; i < 46; i++) {
                Random random = new Random(i * 97L);
                double behind = length * ((i / 46.0 + s.time * 0.09) % 1);
                double fade = 1 - behind / 9;
                Vec3 off = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(0.16 + behind * 0.07);
                double size = (0.10 + 0.16 * random.nextDouble()) * fade;
                billboard(at.add(back.scale(behind)).add(off), size, size, 0, "glow", mix(0xFFE7A0, 0xFF6A14, behind / 7), fade);
            }
        }
        ball(at, 1.0 + 0.05 * Math.sin(s.time), s.time, layer);
    }

    private void blast(Scene s, Layer layer) {
        double t = s.time;
        double k = s.k();
        double reach = 15 * (1 - Math.pow(1 - Mth.clamp(t / 26, 0, 1), 2.2));
        if (layer == Layer.GLOW) {
            double flash = Mth.clamp(1 - t / 12, 0, 1);
            billboard(new Vec3(0, 1, 0), 34, 34, 0, "glow", 0xFFFFFF, flash);
            billboard(new Vec3(0, 1, 0), 15, 15, 0, "sun_core", 0xFFFFFF, Mth.clamp(1.4 - t / 7, 0, 1));
            billboard(Vec3.ZERO, 11, 11, 0, "glow", 0xFFB04A, Mth.clamp(1 - t / 22, 0, 1));
            flat(new Vec3(0, 0.3, 0), reach * 1.06, 0, "ring", 0xFFB44A, 1 - k);
            flat(new Vec3(0, 0.5, 0), reach * 0.8, 0, "ring", 0xFFFFFF, Mth.clamp(1 - t / 18, 0, 1));
        }
        int puffs = 44;
        for (int i = 0; i < puffs; i++) {
            Random random = new Random(i * 53L);
            double angle = TAU * i / puffs + random.nextDouble() * 0.12;
            double size = (1.1 + random.nextDouble() * 0.9) * (0.6 + 0.8 * k);
            // The ring of fire rolls outward: every puff turns over as it goes.
            Vec3 at = around(angle, reach * (0.9 + random.nextDouble() * 0.12), size * 0.75 + Math.sin(t * 0.3 + i) * 0.2);
            if (layer == Layer.SOLID) {
                billboard(at.add(0, 0.5 + k * 2.2, 0), size * 1.35, size * 1.35, t * 0.05 + i, "dust" + i % 2, mix(0x5A4238, 0x2A2526, k), 0.85 * Mth.clamp((1 - k) * 1.6, 0, 1) * Mth.clamp(t / 5, 0, 1));
            } else {
                billboard(at, size, size, -t * 0.12 + i, "dust" + i % 2, mix(0xFFD27A, 0xFF4A10, t / 24), Mth.clamp(1.15 - t / 30, 0, 1));
            }
        }
        for (int i = 0; i < 26; i++) {
            Random random = new Random(i * 19L + 5);
            Vec3 out = new Vec3(random.nextGaussian() * 0.8, Math.abs(random.nextGaussian()) + 0.25, random.nextGaussian() * 0.8).normalize();
            Vec3 at = out.scale((2 + random.nextDouble() * 5) * ease(t / 16)).add(0, t * 0.09, 0);
            double size = (1.5 + random.nextDouble() * 1.5) * (0.5 + 0.8 * k);
            if (layer == Layer.SOLID) {
                billboard(at, size, size, t * 0.04 * (i % 2 == 0 ? 1 : -1) + i, "dust" + i % 2, mix(0x6A4A3A, 0x1E1C20, k * 1.3), Mth.clamp((1 - k) * 1.7, 0, 0.9));
            } else {
                billboard(at, size * 0.8, size * 0.8, i, "dust" + (i + 1) % 2, 0xFF7A20, Mth.clamp(0.95 - t / 20, 0, 1));
            }
        }
    }

    // Leviathan: a whirlpool, a serpent of water that rears up and crashes down, and rings that roll out.

    private static final double CRASH = 24;

    private void leviathan(Scene s, Layer layer) {
        double t = s.time;
        double range = s.detail.x;
        double open = ease(t / 10) * Mth.clamp((s.life - t) / 14, 0, 1);
        if (layer == Layer.SOLID) {
            flat(new Vec3(0, 0.08, 0), 5.2 * open, -t * 0.16, "whirl", 0x1F6FC0, 0.95 * open);
        } else {
            flat(new Vec3(0, 0.14, 0), 4.6 * open, -t * 0.22, "whirl", 0x9FE8FF, 0.6 * open);
        }
        double rise = ease(t / 13);
        double crash = ease((t - 13) / (CRASH - 13));
        double gone = Mth.clamp((t - CRASH) / 9, 0, 1);
        if (gone < 1) {
            Vec3 way = facing(s.detail.y);
            int steps = 26;
            Vec3[] body = new Vec3[steps + 1];
            double[] wide = new double[steps + 1];
            double[] halo = new double[steps + 1];
            Vec3 at = new Vec3(0, -0.4 - gone * 5, 0);
            double length = 11.5 * rise;
            for (int i = 0; i <= steps; i++) {
                double k = i / (double) steps;
                body[i] = at;
                wide[i] = (1.05 - 0.45 * k) * (0.4 + 0.6 * rise);
                halo[i] = wide[i] * 1.7;
                double lean = Math.sin(k * 5 + t * 0.25) * 0.35 * (1 - crash) + (0.55 * rise + 2.35 * crash) * k * k + crash * 0.25 * k;
                at = at.add(way.scale(Math.sin(lean) * length / steps)).add(0, Math.cos(lean) * length / steps, 0);
            }
            Vec3 aim = body[steps].subtract(body[steps - 1]);
            aim = aim.lengthSqr() < 1.0E-9 ? UP : aim.normalize();
            if (layer == Layer.SOLID) {
                ribbon(body, wide, "scale", 0x2F8FE0, 0.88 * (1 - gone));
            } else {
                ribbon(body, halo, "glow_band", 0x3FB8FF, 0.5 * (1 - gone));
            }
            head(body[steps].add(aim.scale(0.7)), aim, 1.75 * (0.4 + 0.6 * rise), 0x6FC4FF, 0.96 * (1 - gone), 0xF0FFFF, layer, Layer.SOLID);
        }
        if (t > CRASH) {
            for (int ring = 0; ring < 3; ring++) {
                double k = (t - CRASH - ring * 7) / 24;
                if (k <= 0 || k >= 1) {
                    continue;
                }
                double radius = range * (0.12 + 0.88 * Math.sqrt(k));
                double tall = (2.6 - ring * 0.6) * (1 - k * 0.75);
                int parts = 40;
                if (layer == Layer.SOLID) {
                    for (int i = 0; i < parts; i++) {
                        double a = TAU * i / parts;
                        double b = TAU * (i + 1) / parts;
                        brush.quad(around(a, radius, 0), around(b, radius, 0), around(b, radius * 1.05, tall), around(a, radius * 1.05, tall), "wave", 0xFFFFFF, (1 - k) * 0.95);
                    }
                } else {
                    flat(new Vec3(0, 0.1, 0), radius * 1.12, 0, "ring", 0x7FDCFF, (1 - k) * 0.8);
                }
            }
        }
        if (layer == Layer.GLOW) {
            for (int i = 0; i < 60; i++) {
                Random random = new Random(i * 11L);
                double born = random.nextDouble() * 34 + 4;
                double age = t - born;
                if (age < 0) {
                    continue;
                }
                Vec3 at = around(random.nextDouble() * TAU, 1 + random.nextDouble() * (range * 0.75), 0.3 + random.nextDouble() * 2.6 + age * 0.03);
                double size = 0.08 + random.nextDouble() * 0.17;
                billboard(at.add(Math.sin(t * 0.1 + i) * 0.1, 0, 0), size, size, 0, "bubble", 0xBFEFFF, Mth.clamp(age / 5, 0, 1) * Mth.clamp((s.life - t) / 12, 0, 1) * 0.85);
            }
        }
    }

    // Fafnir: golden plates over legs and back, a dull cracked patch where he can be hurt.

    private void fafnir(Scene s, Layer layer) {
        double shown = s.time / 12;
        double gone = Mth.clamp((s.life - s.time) / 12, 0, 1);
        double back = Math.toRadians(s.yaw) - Math.PI / 2;
        double radius = s.width * 0.5 + 0.10;
        int rows = 8;
        for (int row = 0; row < rows; row++) {
            double y = 0.12 + row * s.height * 0.105;
            // The legs are covered all around, higher up only the back is.
            boolean legs = row < 4;
            if (s.inside && !legs) {
                continue;
            }
            int plates = 12;
            for (int i = 0; i < plates; i++) {
                double angle = TAU * (i + (row % 2) * 0.5) / plates;
                double off = Math.abs(Mth.wrapDegrees(Math.toDegrees(angle - back)));
                if (!legs && off > 78) {
                    continue;
                }
                boolean weak = off < 24 && row >= 4 && row <= 6;
                double pop = ease((shown - row / (double) rows) * 2.2);
                if (pop <= 0) {
                    continue;
                }
                double size = 0.135 * (0.5 + 0.5 * pop) * (s.width / 0.6);
                Vec3 out = around(angle, 1, 0);
                Vec3 at = out.scale(radius + 0.25 * (1 - pop)).add(0, y, 0);
                Vec3 across = new Vec3(-out.z, 0, out.x).scale(-size);
                Vec3 up = new Vec3(out.x * -0.16, 1, out.z * -0.16).normalize().scale(size * 1.15);
                double shine = Math.pow(Math.max(0, Math.sin(s.time * 0.14 - row * 0.55 + Math.cos(angle) * 0.8)), 6);
                if (layer == Layer.SOLID) {
                    brush.quad(at.subtract(across).subtract(up), at.add(across).subtract(up), at.add(across).add(up), at.subtract(across).add(up),
                            weak ? "plate_cracked" : "plate", weak ? 0x6E6458 : mix(0xE79A1A, 0xFFE07A, shine), pop * gone);
                } else if (!weak) {
                    Vec3 wideX = across.scale(1.5);
                    Vec3 wideY = up.scale(1.5);
                    brush.quad(at.subtract(wideX).subtract(wideY), at.add(wideX).subtract(wideY), at.add(wideX).add(wideY), at.subtract(wideX).add(wideY),
                            "glow", 0xFFB52A, (0.10 + 0.65 * shine) * pop * gone);
                }
            }
        }
    }

    // Quetzalcoatl: a calm breath, then the cyclone bursts outward.

    private void cyclone(Scene s, Layer layer) {
        double t = s.time;
        double calm = 30;
        double grow = ease((t - calm) / 9);
        double end = Mth.clamp((s.life - t) / 14, 0, 1);
        double radius = (1.5 + (s.detail.x - 1.5) * grow) * (1 + 0.5 * (1 - end));
        double tall = 3.5 + (s.detail.y + 1 - 3.5) * grow;
        double strength = Mth.clamp(t / 12, 0, 1) * end;
        // From inside the eye the wind stays thin enough to see through.
        boolean within = eye.horizontalDistance() < radius * 0.6 && eye.y < tall;
        double wall = strength * (within ? 0.4 : 1);
        if (layer == Layer.GLOW) {
            flat(new Vec3(0, 0.1, 0), radius * 0.95, -t * (0.10 + 0.12 * grow), "whirl", 0x4FF0D0, 0.55 * strength);
            // The calm eye.
            billboard(new Vec3(0, tall * 0.93, 0), 1.1 + 1.5 * grow, 1.1 + 1.5 * grow, 0, "glow", 0xBFFFF0, 0.55 * strength);
            flat(new Vec3(0, tall, 0), radius * 1.05, -t * 0.16, "whirl", 0xA8FFE8, 0.45 * strength);
        }
        int bands = 9;
        for (int band = 0; band < bands; band++) {
            int steps = 30;
            Vec3[] wind = new Vec3[steps + 1];
            double[] wide = new double[steps + 1];
            for (int i = 0; i <= steps; i++) {
                double k = i / (double) steps;
                double angle = TAU * band / bands + k * TAU * 1.15 + t * (0.17 + 0.05 * (band % 3));
                double funnel = radius * (0.38 + 0.62 * k * k) * (0.92 + 0.08 * Math.sin(t * 0.2 + band * 2 + k * 9));
                wind[i] = around(angle, funnel, tall * k);
                wide[i] = (0.28 + (0.25 + 1.15 * k) * grow) * Math.sin(Math.PI * Mth.clamp(k * 1.05, 0.02, 0.98));
            }
            if (layer == Layer.SOLID) {
                ribbon(wind, wide, "glow_band", mix(0x9FD8CC, 0xE8FFF8, band / 9.0), 0.34 * wall);
            } else {
                ribbon(wind, wide, "glow_band", band % 2 == 0 ? 0x1FC79A : 0x23B8D8, 0.36 * wall);
            }
        }
        int feathers = 40 + (int) (60 * grow);
        for (int i = 0; i < feathers; i++) {
            Random random = new Random(i * 71L);
            double k = (random.nextDouble() + t * (0.006 + 0.006 * random.nextDouble())) % 1;
            double angle = random.nextDouble() * TAU + t * (0.16 + 0.10 * random.nextDouble());
            double funnel = radius * (0.38 + 0.62 * k * k) * (0.85 + 0.3 * random.nextDouble());
            Vec3 at = around(angle, funnel, tall * k);
            double size = 0.30 + 0.32 * random.nextDouble();
            if (layer == Layer.SOLID) {
                int color = switch (i % 4) {
                    case 0 -> 0x16A878;
                    case 1 -> 0x28D6C2;
                    case 2 -> 0x0F8FB0;
                    default -> 0x7CF0A8;
                };
                billboard(at, size, size, angle * 0.7 + t * 0.12 + i, "feather", color, strength * Mth.clamp(Math.sin(k * Math.PI) * 5, 0, 1) * Mth.clamp((at.distanceTo(eye) - 1.4) / 2, 0, 1));
            }
        }
    }

    // Nidhoggr: black roots burst out of the ground and close over the body.

    private void roots(Scene s, Layer layer) {
        double up = ease(s.time / 11);
        double down = ease((s.time - (s.life - 13)) / 13);
        double wide = s.detail.x * 0.75 + 0.55;
        double tall = Math.max(1.1, s.detail.y * 1.15);
        int count = 9;
        for (int root = 0; root < count; root++) {
            Random random = new Random(root * 41L);
            double base = TAU * root / count + random.nextDouble() * 0.4;
            double turn = (random.nextBoolean() ? 1 : -1) * (0.7 + random.nextDouble() * 0.9);
            double height = tall * (0.75 + random.nextDouble() * 0.45);
            int steps = 16;
            Vec3[] points = new Vec3[steps + 1];
            double[] widths = new double[steps + 1];
            double[] halo = new double[steps + 1];
            for (int i = 0; i <= steps; i++) {
                double k = i / (double) steps * up;
                double close = 1 - 0.78 * ease(k * 1.1);
                points[i] = around(base + turn * k, wide * close + 0.08 * Math.sin(k * 11 + root), height * Math.pow(k, 0.85) - 0.15 - down * (height + 0.5));
                widths[i] = Math.max(0.012, 0.17 * (1 - k * 0.85));
                halo[i] = widths[i] * 1.9;
            }
            if (layer == Layer.SOLID) {
                ribbon(points, widths, "root", 0x3A332E, 1);
            } else {
                ribbon(points, halo, "glow_band", 0x1FA052, 0.22 * (1 - down));
            }
        }
        double smoke = Mth.clamp(s.time / 8, 0, 1) * Mth.clamp((s.life - s.time) / 10, 0, 1);
        for (int i = 0; i < 18; i++) {
            Random random = new Random(i * 23L);
            double k = (random.nextDouble() + s.time * 0.028) % 1;
            Vec3 at = around(random.nextDouble() * TAU, wide * (0.3 + 0.7 * random.nextDouble()), k * tall * 1.25);
            double size = 0.28 + 0.4 * k;
            if (layer == Layer.SOLID) {
                billboard(at, size, size, s.time * 0.05 + i, "dust" + i % 2, 0x16301F, smoke * (1 - k) * 0.8);
            } else if (i % 3 == 0) {
                billboard(at, 0.06, 0.06, 0, "glow", 0x5CFF8A, smoke * (1 - k));
            }
        }
    }

    // Jormungandr: a see-through ring at knee height, the head raised behind whoever called it.

    private void serpentRing(Scene s, Layer layer) {
        double shown = fade(s, 14, 14);
        double coil = ease(s.time / 16);
        double radius = s.detail.x;
        Vec3 back = facing(s.detail.y).scale(-1);
        double behind = Math.atan2(back.z, back.x);
        double sway = Math.sin(s.time * 0.05) * 0.10;
        int steps = 72;
        Vec3[] body = new Vec3[steps + 1];
        double[] wide = new double[steps + 1];
        double[] halo = new double[steps + 1];
        double neck = 0.16;
        for (int i = 0; i <= steps; i++) {
            double k = i / (double) steps;
            double angle = behind + sway - 0.35 + TAU * (k - 1 + neck) * coil;
            double lift = Math.max(0, (k - (1 - neck)) / neck);
            double ripple = Math.sin(k * 26 - s.time * 0.16) * 0.10 * (1 - lift);
            body[i] = around(Math.min(angle, behind + sway + 0.35), radius + ripple - 0.75 * lift * lift, 0.45 + 0.05 * Math.sin(k * 18 + s.time * 0.1) + 2.1 * ease(lift));
            wide[i] = 0.30 * Math.min(1, k * 7) * (1 - 0.25 * lift);
            halo[i] = wide[i] * 1.6;
        }
        if (layer == Layer.SOLID) {
            ribbon(body, wide, "scale", 0x2FBF96, 0.42 * shown);
        } else {
            ribbon(body, halo, "glow_band", 0x36E0B0, 0.26 * shown);
            flat(new Vec3(0, 0.06, 0), radius * 1.08, s.time * 0.01, "ring", 0x2FD6A0, 0.30 * shown);
        }
        Vec3 inward = body[steps].scale(-1).multiply(1, 0, 1).normalize();
        head(body[steps].add(inward.scale(0.25)).add(0, 0.12, 0), inward.add(0, -0.12, 0), 0.85 * coil, 0x5FE0B8, 0.60 * shown, 0xE8FF6A, layer, Layer.SOLID);
    }

    // Apophis: an eclipse over the head.

    private void eclipse(Scene s, Layer layer) {
        double shown = fade(s, 12, 14);
        Vec3 at = new Vec3(0, s.height + 1.05 + 0.05 * Math.sin(s.time * 0.08), 0);
        double size = 0.95 * ease(s.time / 12) * (1 + 0.03 * Math.sin(s.time * 0.31));
        if (layer == Layer.SOLID) {
            billboard(at, size, size, 0, "eclipse", 0xFFFFFF, shown);
        } else {
            billboard(at, size, size, s.time * 0.012, "corona", 0xE01A00, shown);
            billboard(at, size * 1.22, size * 1.22, -s.time * 0.018, "corona", 0x8A0600, 0.8 * shown);
            billboard(at, size * 2.3, size * 2.3, 0, "glow", 0x700400, 0.5 * shown);
            flat(new Vec3(0, 0.07, 0), 1.7, s.time * 0.03, "whirl", 0xB01020, 0.55 * shown);
        }
    }

    private void eyes(Scene s, Layer layer) {
        double alpha = Mth.clamp((s.life - s.time) / 3 + 0.4, 0, 1);
        Vec3 front = facing(s.yaw);
        Vec3 right = new Vec3(-front.z, 0, front.x);
        double scale = Math.min(1.8, s.width / 0.6);
        Vec3 face = front.scale(0.27 * scale + 0.02).add(0, s.height * 0.872, 0);
        // Hidden when looking at the back of the head.
        if (eye.subtract(face).dot(front) > 0 && layer == Layer.GLOW) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 at = face.add(right.scale(0.115 * scale * side));
                billboard(at, 0.085 * scale, 0.045 * scale, 0, "eye", (int) s.detail.x, alpha);
                billboard(at, 0.19 * scale, 0.12 * scale, 0, "glow", (int) s.detail.x, alpha * 0.7);
            }
        }
        if (s.detail.y > 0 && layer == Layer.SOLID) {
            for (int i = 0; i < 5; i++) {
                Random random = new Random(i * 13L + (long) s.life);
                double k = (random.nextDouble() + s.time / s.life) % 1;
                billboard(around(random.nextDouble() * TAU, s.width * 0.5, k * s.height), 0.22 + 0.15 * k, 0.22 + 0.15 * k, i + s.time * 0.05, "dust" + i % 2, 0x1C4A2C, 0.55 * (1 - k));
            }
        }
    }

    // Vritra

    private void crumble(Scene s, Layer layer) {
        if (layer == Layer.GLOW) {
            billboard(new Vec3(0, s.detail.y * 0.5, 0), s.detail.y * 1.3, s.detail.y * 1.3, 0, "glow", 0xFFCF7A, Mth.clamp(1 - s.time / 9, 0, 1) * 0.8);
            return;
        }
        double gone = Mth.clamp((s.life - s.time) / 14, 0, 1);
        for (int i = 0; i < 90; i++) {
            Random random = new Random(i * 37L);
            double high = random.nextDouble();
            // The top crumbles first.
            double t = Math.max(0, s.time - (1 - high) * 12);
            double y = high * s.detail.y - 0.035 * t * t;
            double spread = s.detail.x * 0.5 * (0.6 + random.nextDouble() * 0.7);
            if (y < 0.05) {
                spread += Math.min(0.9, t * 0.05) * random.nextDouble();
                y = 0.05 + 0.16 * random.nextDouble() * Math.max(0, 1 - spread);
            }
            double size = 0.05 + 0.10 * random.nextDouble();
            billboard(around(random.nextDouble() * TAU, spread * Math.sqrt(random.nextDouble()) + 0.05, y), size, size, i, "grain", mix(0xD9BC82, 0x9A7A4A, random.nextDouble()), gone);
        }
        for (int i = 0; i < 12; i++) {
            Random random = new Random(i * 17L + 3);
            double k = Mth.clamp(s.time / s.life + random.nextDouble() * 0.2, 0, 1);
            billboard(around(random.nextDouble() * TAU, 0.3 + k * 1.3, 0.35 + k * 0.6), 0.45 + 0.6 * k, 0.45 + 0.6 * k, i + s.time * 0.02, "dust" + i % 2, 0xC9AA74, 0.6 * Mth.clamp(s.time / 8, 0, 1) * (1 - k));
        }
    }

    private void shockwave(Scene s, Layer layer) {
        double range = s.detail.x;
        double reach = Math.min(range, 0.8 + s.time / 1.2);
        double rolling = Mth.clamp((range * 1.2 + 10 - s.time) / 12, 0, 1);
        double gone = Mth.clamp((s.life - s.time) / 16, 0, 1);
        if (layer == Layer.GLOW) {
            flat(new Vec3(0, 0.12, 0), reach * 1.08, 0, "ring", 0xE08A3A, 0.55 * rolling);
            flat(new Vec3(0, 0.05, 0), reach, 0.4, "crack_glow", 0xFF7A20, 0.8 * Mth.clamp(1 - s.time / 26, 0, 1));
            return;
        }
        flat(new Vec3(0, 0.07, 0), reach, 0.4, "crack", 0xFFFFFF, gone);
        int puffs = 46;
        for (int i = 0; i < puffs; i++) {
            Random random = new Random(i * 29L);
            double angle = TAU * i / puffs + random.nextDouble() * 0.1;
            for (int high = 0; high < 2; high++) {
                double size = 0.85 + random.nextDouble() * 0.55;
                billboard(around(angle + high * 0.07, reach * (1 - 0.05 * high), size * 0.55 + high * 0.95), size, size, s.time * 0.14 + i + high, "dust" + (i + high) % 2,
                        mix(0xD8BE8C, 0x8A7048, random.nextDouble()), 0.92 * rolling);
            }
        }
    }
}
