package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.wish.Dragon;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** How a dragonling looks this frame. */
final class DragonlingState extends LivingEntityRenderState {
    Dragon dragon = Dragon.values()[0];
    boolean flies;
    boolean sits;
}
