package com.tac5studios.codexspellbrew.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Takes down what is drawn and hands it to the game, which draws everything later and in its own order. */
final class Spool implements MultiBufferSource {
    private final Map<RenderType, Strand> strands = new LinkedHashMap<>();

    @Override
    public @NotNull VertexConsumer getBuffer(@NotNull RenderType type) {
        return strands.computeIfAbsent(type, t -> new Strand());
    }

    void wind(SubmitNodeCollector out) {
        int turn = 0;
        for (Map.Entry<RenderType, Strand> one : strands.entrySet()) {
            Strand strand = one.getValue();
            if (strand.size > 0) {
                // What was drawn first stays below what came after it.
                out.order(turn++).submitCustomGeometry(new PoseStack(), one.getKey(), (pose, buffer) -> strand.play(buffer));
            }
        }
    }

    private static final class Strand implements VertexConsumer {
        /** Place, uv, normal, and as whole numbers color, overlay and light. */
        private static final int PLACES = 8;
        private static final int NUMBERS = 5;
        private float[] places = new float[PLACES * 64];
        private int[] numbers = new int[NUMBERS * 64];
        private int size;

        @Override
        public @NotNull VertexConsumer addVertex(float x, float y, float z) {
            if ((size + 1) * PLACES > places.length) {
                places = Arrays.copyOf(places, places.length * 2);
                numbers = Arrays.copyOf(numbers, numbers.length * 2);
            }
            int at = size++ * PLACES;
            places[at] = x;
            places[at + 1] = y;
            places[at + 2] = z;
            return this;
        }

        private VertexConsumer place(int from, float... values) {
            System.arraycopy(values, 0, places, (size - 1) * PLACES + from, values.length);
            return this;
        }

        private VertexConsumer number(int from, int... values) {
            System.arraycopy(values, 0, numbers, (size - 1) * NUMBERS + from, values.length);
            return this;
        }

        @Override
        public @NotNull VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return number(0, alpha << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255);
        }

        @Override
        public @NotNull VertexConsumer setColor(int color) {
            return number(0, color);
        }

        @Override
        public @NotNull VertexConsumer setUv(float u, float v) {
            return place(3, u, v);
        }

        @Override
        public @NotNull VertexConsumer setUv1(int u, int v) {
            return number(1, u, v);
        }

        @Override
        public @NotNull VertexConsumer setUv2(int u, int v) {
            return number(3, u, v);
        }

        @Override
        public @NotNull VertexConsumer setNormal(float x, float y, float z) {
            return place(5, x, y, z);
        }

        /** Nothing here is made of lines. */
        @Override
        public @NotNull VertexConsumer setLineWidth(float width) {
            return this;
        }

        private void play(VertexConsumer out) {
            for (int i = 0; i < size; i++) {
                int at = i * PLACES;
                int number = i * NUMBERS;
                out.addVertex(places[at], places[at + 1], places[at + 2]).setColor(numbers[number]).setUv(places[at + 3], places[at + 4])
                        .setUv1(numbers[number + 1], numbers[number + 2]).setUv2(numbers[number + 3], numbers[number + 4]).setNormal(places[at + 5], places[at + 6], places[at + 7]);
            }
        }
    }
}
