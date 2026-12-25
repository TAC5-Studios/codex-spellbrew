package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Turns the seeker's needle and lets it beat, faster the closer a star is. */
public final class SeekerNeedle {
    private static final long STALE = 1500;
    private static final int SLOWEST = 44;
    private static final int FASTEST = 5;
    private static final int LIT = 3;
    private static final float EASE = 0.3F;

    private static float heading;
    private static float close = -1;
    private static long heard;
    /** Where the needle stands on the dial, 0 up, clockwise to 360. */
    private static float needle;
    private static int untilBeat;
    private static int lit;

    public static void point(float to, float nearness) {
        heading = to;
        close = nearness;
        heard = Util.getMillis();
    }

    /** What the item models look at: which of the 16 needles, and whether it is lit by a beat. */
    static void register() {
        ItemProperties.register(ModItems.STAR_SEEKER.get(), ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "needle"),
                (stack, level, holder, seed) -> holder == Minecraft.getInstance().player && holder != null ? (Math.round(needle / 22.5F) & 15) / 16F : 0);
        ItemProperties.register(ModItems.STAR_SEEKER.get(), ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "beat"),
                (stack, level, holder, seed) -> lit > 0 && holder == Minecraft.getInstance().player && holder != null ? 1 : 0);
    }

    static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (lit > 0) {
            lit--;
        }
        if (player == null || Minecraft.getInstance().isPaused() || !player.getMainHandItem().is(ModItems.STAR_SEEKER.get()) && !player.getOffhandItem().is(ModItems.STAR_SEEKER.get())) {
            return;
        }
        if (close < 0 || Util.getMillis() - heard > STALE) {
            // Nothing to find: it drifts around slowly and stays silent.
            needle = Mth.positiveModulo(needle + 1.5F, 360);
            return;
        }
        needle = Mth.positiveModulo(needle + Mth.wrapDegrees(heading - player.getYRot() - needle) * EASE, 360);
        if (--untilBeat <= 0) {
            untilBeat = Math.round(Mth.lerp(close, SLOWEST, FASTEST));
            lit = LIT;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.SEEKER_BEAT.get(), 0.85F + close * 0.35F, 0.25F + close * 0.35F));
        }
    }

    private SeekerNeedle() {
    }
}
