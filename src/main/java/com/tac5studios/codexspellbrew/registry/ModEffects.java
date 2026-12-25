package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.effect.DragonEffect;
import com.tac5studios.codexspellbrew.effect.FrozenEffect;
import com.tac5studios.codexspellbrew.effect.HeldEffect;
import com.tac5studios.codexspellbrew.effect.NightshadeEffect;
import com.tac5studios.codexspellbrew.effect.WraithEffect;
import com.tac5studios.codexspellbrew.potion.ArcanePotion;
import com.tac5studios.codexspellbrew.potion.PotionEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, CodexSpellbrew.MOD_ID);

    public static final DeferredHolder<MobEffect, FrozenEffect> FROZEN = EFFECTS.register("frozen", FrozenEffect::new);
    public static final DeferredHolder<MobEffect, NightshadeEffect> NIGHTSHADE = EFFECTS.register("nightshade", NightshadeEffect::new);

    public static final DeferredHolder<MobEffect, HeldEffect> ROOTED = EFFECTS.register("rooted", () -> new HeldEffect("rooted", 0x6FBF6A));
    public static final DeferredHolder<MobEffect, HeldEffect> STUNNED = EFFECTS.register("stunned", () -> new HeldEffect("stunned", 0xE8D27A));
    public static final DeferredHolder<MobEffect, WraithEffect> WRAITH = EFFECTS.register("wraith", WraithEffect::new);

    public static final DeferredHolder<MobEffect, DragonEffect> FAFNIR = EFFECTS.register("fafnir", () -> new DragonEffect(DragonEffect.Kind.FAFNIR, 0xFFC83A));
    public static final DeferredHolder<MobEffect, DragonEffect> CYCLONE_EYE = EFFECTS.register("cyclone_eye", () -> new DragonEffect(DragonEffect.Kind.CYCLONE_EYE, 0x35D6B0));
    public static final DeferredHolder<MobEffect, DragonEffect> NIDHOGGR = EFFECTS.register("nidhoggr", () -> new DragonEffect(DragonEffect.Kind.NIDHOGGR, 0x2E7A4A));
    public static final DeferredHolder<MobEffect, DragonEffect> CORRODED = EFFECTS.register("corroded", () -> new DragonEffect(DragonEffect.Kind.CORRODED, 0xC8D23A));

    /** The potions that last a while. */
    public static final Map<ArcanePotion, DeferredHolder<MobEffect, PotionEffect>> POTIONS = new EnumMap<>(ArcanePotion.class);

    static {
        for (ArcanePotion potion : ArcanePotion.values()) {
            if (potion.seconds() != null) {
                POTIONS.put(potion, EFFECTS.register(potion.id(), () -> new PotionEffect(potion)));
            }
        }
    }

    private ModEffects() {
    }
}
