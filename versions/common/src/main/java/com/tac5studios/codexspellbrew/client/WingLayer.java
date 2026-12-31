package com.tac5studios.codexspellbrew.client;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import com.tac5studios.codexspellbrew.compat.SpellLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tac5studios.codexspellbrew.wish.Dragon;
import com.tac5studios.codexspellbrew.wish.Wings;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;

/** Wings on a back. They stay folded, open for a run or a stretch, and beat in the air. */
final class WingLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends SpellLayer<S, M> {
    private static final double TAU = Math.PI * 2;
    /** Every so often somebody who stands still stretches them. */
    private static final int STRETCH_EVERY = 520;
    private static final int STRETCH_LASTS = 70;

    private static final class State {
        private double seen = -1;
        private double open;
        private double lift;
        private double air;
        private double beat;
        private double left;
        private double lies;
    }

    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    WingLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @Override
    protected void draw(@NotNull PoseStack pose, @NotNull MultiBufferSource buffers, int light, @NotNull LivingEntity wearer, @NotNull S state, float partialTick, float headYaw, float headPitch) {
        Dragon dragon = Wings.on(wearer);
        if (dragon == null || wearer.isInvisible()) {
            return;
        }
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0, 0.16, wearer.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0.125 : 0.18);
        pose.scale(1, -1, 1);
        WingRenderer.draw(pose, buffers, light, OverlayTexture.NO_OVERLAY, dragon, hold(wearer, state.ageInTicks));
        pose.popPose();
    }

    private static WingArt.Hold hold(LivingEntity wearer, double now) {
        if (wearer instanceof ArmorStand) {
            return new WingArt.Hold(0.92, 4 + 2 * Math.sin(now * 0.03), 0.3, 0);
        }
        State state = STATES.computeIfAbsent(wearer, w -> new State());
        double passed = state.seen < 0 ? 100 : Mth.clamp(now - state.seen, 0, 100);
        state.seen = now;
        boolean up = !wearer.onGround() && !wearer.isInWater() && !wearer.onClimbable() && !wearer.isPassenger() && !wearer.isSleeping();
        state.left = up ? state.left + passed : 0;
        double sinks = wearer.getY() - wearer.yo;
        double open;
        double lift;
        double air;
        double speed = 0;
        if (wearer.isFallFlying()) {
            // Strong beats on the way up, slow ones when it is level, and half shut in a dive.
            boolean dives = sinks < -0.55;
            boolean climbs = sinks > 0.02;
            open = dives ? 0.62 : 1;
            speed = dives ? 0 : climbs ? 0.46 : 0.17;
            lift = dives ? 10 : climbs ? 36 : 17;
            air = dives ? 0.3 : 0.9;
        } else if (state.left > 7 && sinks < -0.45) {
            open = 0.95;
            speed = 0.6;
            lift = 5;
            air = 1.4;
        } else if (state.left > 7) {
            open = 1;
            speed = 0.36;
            lift = 30;
            air = 0.5;
        } else if (wearer.isSprinting() && !wearer.isSwimming()) {
            open = 0.34;
            speed = 0.5;
            lift = 5;
            air = 0.5;
        } else {
            double turn = (now + (wearer.getId() * 97L) % STRETCH_EVERY) % STRETCH_EVERY;
            double stretch = wearer.walkAnimation.speed() < 0.05 && !wearer.isCrouching() && turn < STRETCH_LASTS ? Math.sin(Math.PI * turn / STRETCH_LASTS) : 0;
            open = 0.04 + 0.025 * Math.sin(now * 0.07) + stretch * 0.9;
            lift = stretch * 8;
            air = stretch * 0.5;
        }
        double quick = 1 - Math.exp(-passed * 0.22);
        state.open += (open - state.open) * quick;
        state.lift += (lift - state.lift) * quick;
        state.air += (air - state.air) * quick;
        state.lies += ((wearer.isFallFlying() ? 1 : 0) - state.lies) * quick;
        state.beat = (state.beat + speed * passed) % TAU;
        // The way down is quicker than the way up.
        double wave = Math.sin(state.beat + 0.35 * Math.sin(state.beat));
        return new WingArt.Hold(state.open, speed == 0 ? state.lift : state.lift * wave, state.air * (0.6 + 0.4 * Math.cos(state.beat)), state.lies);
    }
}
