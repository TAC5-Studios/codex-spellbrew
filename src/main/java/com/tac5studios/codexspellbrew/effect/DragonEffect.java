package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.SpellNumbers;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/** The lasting effects behind the God enchants. What they do beyond attributes is in GodSpells. */
public class DragonEffect extends MobEffect {
    public enum Kind { FAFNIR, CYCLONE_EYE, NIDHOGGR, CORRODED }

    private final Kind kind;

    public DragonEffect(Kind kind, int color) {
        super(kind == Kind.CORRODED ? MobEffectCategory.HARMFUL : MobEffectCategory.BENEFICIAL, color);
        this.kind = kind;
    }

    private ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "god_" + kind.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public void addAttributeModifiers(@NotNull AttributeMap attributes, int amplifier) {
        switch (kind) {
            case CYCLONE_EYE -> {
                add(attributes, Attributes.MOVEMENT_SPEED, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                add(attributes, Attributes.JUMP_STRENGTH, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
                add(attributes, Attributes.KNOCKBACK_RESISTANCE, 1, AttributeModifier.Operation.ADD_VALUE);
            }
            case CORRODED -> add(attributes, Attributes.ARMOR, -SpellNumbers.get("tiamat.acid_armor") / 100, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            default -> {
            }
        }
    }

    @Override
    public void removeAttributeModifiers(@NotNull AttributeMap attributes) {
        for (Holder<Attribute> attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH, Attributes.KNOCKBACK_RESISTANCE, Attributes.ARMOR)) {
            AttributeInstance instance = attributes.getInstance(attribute);
            if (instance != null) {
                instance.removeModifier(id());
            }
        }
    }

    private void add(AttributeMap attributes, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance != null) {
            instance.addOrUpdateTransientModifier(new AttributeModifier(id(), amount, operation));
        }
    }
}
