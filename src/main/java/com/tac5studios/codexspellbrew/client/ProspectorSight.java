package com.tac5studios.codexspellbrew.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.potion.PotionPowers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Prospector: outlines the ores around the player through the rock. */
final class ProspectorSight {
    private record Ore(BlockPos pos, int rgb) {
    }

    private static final int SCAN_TICKS = 10;
    private static final int OTHER = 0xD9A6FF;
    /** By a word in the ore's name; anything else is light purple. */
    private static final Map<String, Integer> COLORS = Map.ofEntries(Map.entry("diamond", 0x4FF3FF), Map.entry("emerald", 0x3CFF7A), Map.entry("gold", 0xFFD53C),
            Map.entry("iron", 0xF0C2A0), Map.entry("copper", 0xFF8A4A), Map.entry("redstone", 0xFF3030), Map.entry("lapis", 0x4A74FF), Map.entry("coal", 0x9A9A9A),
            Map.entry("quartz", 0xFFF4EA), Map.entry("debris", 0xC07A5A));

    private static final List<Ore> ORES = new ArrayList<>();
    private static int wait;

    @SuppressWarnings("unused") // called by the event bus
    static void onTick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.level == null || !PotionPowers.has(game.player, ArcanePotion.PROSPECTOR)) {
            ORES.clear();
            wait = 0;
            return;
        }
        if (--wait > 0) {
            return;
        }
        wait = SCAN_TICKS;
        ORES.clear();
        int range = Stat.PROSPECTOR_RANGE.shown();
        BlockPos center = game.player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-range, -range, -range), center.offset(range, range, range))) {
            BlockState state = game.level.getBlockState(pos);
            if (!state.isAir() && pos.distSqr(center) <= range * range && state.is(Tags.Blocks.ORES)) {
                ORES.add(new Ore(pos.immutable(), color(state)));
            }
        }
    }

    private static int color(BlockState state) {
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        for (Map.Entry<String, Integer> entry : COLORS.entrySet()) {
            if (name.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return OTHER;
    }

    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || ORES.isEmpty()) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        float pulse = 0.75F + 0.25F * Mth.sin((System.currentTimeMillis() % 100000) / 350F);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        RenderSystem.lineWidth(2.5F);
        BufferBuilder lines = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        for (Ore ore : ORES) {
            double x = ore.pos.getX() - eye.x;
            double y = ore.pos.getY() - eye.y;
            double z = ore.pos.getZ() - eye.z;
            LevelRenderer.renderLineBox(pose, lines, x + 0.03, y + 0.03, z + 0.03, x + 0.97, y + 0.97, z + 0.97,
                    (ore.rgb >> 16 & 255) / 255F, (ore.rgb >> 8 & 255) / 255F, (ore.rgb & 255) / 255F, pulse);
        }
        MeshData mesh = lines.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.lineWidth(1);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private ProspectorSight() {
    }
}
