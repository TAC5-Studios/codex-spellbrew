package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.EnchantSettings;
import com.tac5studios.codexspellbrew.registry.ModParticles;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

/** Rimefang: frozen to the spot and slower to attack. Mobs don't use the attack speed attribute; FrozenAttacks slows theirs. */
public class FrozenEffect extends MobEffect {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "frozen");

    public FrozenEffect() {
        super(MobEffectCategory.HARMFUL, 0x9FE6FF);
    }

    @Override
    public @NotNull ParticleOptions createParticleOptions(@NotNull MobEffectInstance instance) {
        return ModParticles.FROST_SHARD.get();
    }

    // Set here rather than at registration, so the settings can be reloaded.
    @Override
    public void addAttributeModifiers(@NotNull AttributeMap attributes, int amplifier) {
        slow(attributes, Attributes.MOVEMENT_SPEED, EnchantSettings.rimefangMoveSlow);
        slow(attributes, Attributes.FLYING_SPEED, EnchantSettings.rimefangMoveSlow);
        slow(attributes, Attributes.JUMP_STRENGTH, EnchantSettings.rimefangMoveSlow);
        slow(attributes, Attributes.ATTACK_SPEED, EnchantSettings.rimefangAttackSlow);
    }

    @Override
    public void removeAttributeModifiers(@NotNull AttributeMap attributes) {
        remove(attributes, Attributes.MOVEMENT_SPEED);
        remove(attributes, Attributes.FLYING_SPEED);
        remove(attributes, Attributes.JUMP_STRENGTH);
        remove(attributes, Attributes.ATTACK_SPEED);
    }

    private static void slow(AttributeMap attributes, Holder<Attribute> attribute, double percent) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(ID, -percent / 100, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void remove(AttributeMap attributes, Holder<Attribute> attribute) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance != null) {
            instance.removeModifier(ID);
        }
    }
}
