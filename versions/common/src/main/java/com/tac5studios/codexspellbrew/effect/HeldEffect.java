package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Holds its target in place. Stunned ones can't attack either. */
public class HeldEffect extends MobEffect {
    public HeldEffect(String name, int color) {
        super(MobEffectCategory.HARMFUL, color);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, name);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.FLYING_SPEED, id, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, id, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
