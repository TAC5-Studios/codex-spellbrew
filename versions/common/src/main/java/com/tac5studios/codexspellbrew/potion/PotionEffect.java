package com.tac5studios.codexspellbrew.potion;

import net.minecraft.server.level.ServerLevel;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.PotionSettings.Stat;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** The status effect of an Arcane Cauldron potion. What isn't an attribute happens in PotionPowers. */
public class PotionEffect extends MobEffect {
    private static final List<Holder<Attribute>> TOUCHED = List.of(Attributes.KNOCKBACK_RESISTANCE, Attributes.MOVEMENT_EFFICIENCY, Attributes.SCALE,
            Attributes.BLOCK_INTERACTION_RANGE, Attributes.ENTITY_INTERACTION_RANGE, Attributes.ATTACK_DAMAGE, Attributes.MAX_HEALTH);

    private final ArcanePotion potion;
    private final ResourceLocation id;

    public PotionEffect(ArcanePotion potion) {
        super(MobEffectCategory.BENEFICIAL, potion.color());
        this.potion = potion;
        id = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, potion.id());
    }

    // Set here rather than at registration, so the settings can be reloaded. Saved with the player, like vanilla's.
    @Override
    public void addAttributeModifiers(@NotNull AttributeMap attributes, int amplifier) {
        switch (potion) {
            case STONESKIN -> set(attributes, Attributes.KNOCKBACK_RESISTANCE, 1, Operation.ADD_VALUE);
            case SUREFOOT -> set(attributes, Attributes.MOVEMENT_EFFICIENCY, 1, Operation.ADD_VALUE);
            case TITAN -> {
                set(attributes, Attributes.SCALE, Stat.TITAN_MORE_SIZE.get() / 100.0, Operation.ADD_MULTIPLIED_BASE);
                set(attributes, Attributes.BLOCK_INTERACTION_RANGE, Stat.TITAN_MORE_REACH.get() / 100.0, Operation.ADD_MULTIPLIED_TOTAL);
                set(attributes, Attributes.ENTITY_INTERACTION_RANGE, Stat.TITAN_MORE_REACH.get() / 100.0, Operation.ADD_MULTIPLIED_TOTAL);
                set(attributes, Attributes.ATTACK_DAMAGE, Stat.TITAN_MORE_ATTACK.get() / 100.0, Operation.ADD_MULTIPLIED_TOTAL);
                set(attributes, Attributes.MAX_HEALTH, Stat.TITAN_MORE_HEALTH.get() / 100.0, Operation.ADD_MULTIPLIED_TOTAL);
            }
            default -> {
            }
        }
    }

    @Override
    public void removeAttributeModifiers(@NotNull AttributeMap attributes) {
        for (Holder<Attribute> attribute : TOUCHED) {
            AttributeInstance instance = attributes.getInstance(attribute);
            if (instance != null) {
                instance.removeModifier(id);
            }
        }
    }

    private void set(AttributeMap attributes, Holder<Attribute> attribute, double amount, Operation operation) {
        AttributeInstance instance = attributes.getInstance(attribute);
        if (instance != null) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    @Override
    public void onEffectStarted(@NotNull LivingEntity entity, int amplifier) {
        super.onEffectStarted(entity, amplifier);
        PotionPowers.started(potion, entity);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return switch (potion) {
            case MAGNETISM, SUREFOOT -> true;
            case KINSHIP -> duration % (20 * Stat.KINSHIP_HEAL_EVERY.get()) == 0;
            case DOMINION -> duration % 10 == 0;
            default -> false;
        };
    }

    @Override
    public boolean applyEffectTick(@NotNull ServerLevel level, @NotNull LivingEntity entity, int amplifier) {
        PotionPowers.tick(potion, entity);
        return true;
    }
}
