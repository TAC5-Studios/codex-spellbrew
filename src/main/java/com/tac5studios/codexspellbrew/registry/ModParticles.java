package com.tac5studios.codexspellbrew.registry;

import com.mojang.serialization.MapCodec;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, CodexSpellbrew.MOD_ID);

    /** Flies along its velocity to where the drained life goes. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLOOD_WISP = simple("blood_wisp");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NIGHTSHADE_SPORE = simple("nightshade_spore");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FROST_SHARD = simple("frost_shard");
    /** Ice around a frozen body; the velocity is its width, its height and how many ticks it lasts. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ICE_BLOCK = simple("ice_block");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FEATHER = simple("feather");
    /** An outline around a body; the velocity is its width and height. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SECOND_SKIN = simple("second_skin");
    /** A lightning arc from its position to position + velocity, in the given colour. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> STORM_ARC = colored("storm_arc", true);
    /** One glowing rune out of the set, picked at random. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> RUNE = colored("rune", false);
    /** A rune drifting up around a Magus tower, seen from afar. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> RISING_RUNE = colored("rising_rune", true);
    /** A small rune drifting up out of an open book. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> PAGE_RUNE = colored("page_rune", false);
    /** A ring on the ground; the velocity is its radius, how many ticks it takes, and 1 to run outward or -1 to close in. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> PULSE_RING = colored("pulse_ring", true);
    /** A turning circle of runes on the ground; the velocity is its radius and how many ticks it stays. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> RUNE_CIRCLE = colored("rune_circle", true);
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> MOTE = colored("mote", false);
    /** Light that flies along its velocity to where that points. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> STREAM = colored("stream", false);
    /** Winds upward around a body; the velocity is the radius, the height and the angle it starts at. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> POTION_SWIRL = colored("potion_swirl", false);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GHOST = simple("ghost");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> EMBER = simple("ember");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PAGE = simple("page");
    /** Signs over a head; the velocity is the body's height and how many ticks the sign stays. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GRUDGE_MARK = simple("grudge_mark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HEX_MARK = simple("hex_mark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> OATH_MARK = simple("oath_mark");
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STUN_MARK = simple("stun_mark");

    /** A particle that comes in any color. */
    private static final class Colored extends ParticleType<ColorParticleOption> {
        private Colored(boolean alwaysShown) {
            super(alwaysShown);
        }

        @Override
        public @NotNull MapCodec<ColorParticleOption> codec() {
            return ColorParticleOption.codec(this);
        }

        @Override
        public @NotNull StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
            return ColorParticleOption.streamCodec(this);
        }
    }

    private static DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> colored(String name, boolean alwaysShown) {
        return PARTICLES.register(name, () -> new Colored(alwaysShown));
    }

    private static DeferredHolder<ParticleType<?>, SimpleParticleType> simple(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(false));
    }

    private ModParticles() {
    }
}
