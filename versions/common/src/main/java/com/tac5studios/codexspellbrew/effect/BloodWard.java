package com.tac5studios.codexspellbrew.effect;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.EnchantSettings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Bloodwake's fading absorption. Absorption from elsewhere, like golden apples, is left alone. */
final class BloodWard {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "bloodwake");
    private static final Map<LivingEntity, BloodWard> ACTIVE = new HashMap<>();

    private float left;
    private float perTick;
    private float lastTotal;

    static void add(LivingEntity entity, float amount) {
        AttributeInstance max = entity.getAttribute(Attributes.MAX_ABSORPTION);
        float cap = (float) (EnchantSettings.bloodwakeAbsorption * 2);
        if (max == null || cap <= 0) {
            return;
        }
        BloodWard ward = ACTIVE.computeIfAbsent(entity, e -> new BloodWard());
        ward.settle(entity);
        float added = Math.min(amount, cap - ward.left);
        if (added > 0) {
            max.addOrUpdateTransientModifier(new AttributeModifier(ID, cap, AttributeModifier.Operation.ADD_VALUE));
            entity.setAbsorptionAmount(entity.getAbsorptionAmount() + added);
            ward.left += added;
        }
        ward.perTick = ward.left / Math.max(1, Math.round(EnchantSettings.bloodwakeFade * 20));
        ward.lastTotal = entity.getAbsorptionAmount();
    }

    /** Damage since the last look comes out of the ward first. */
    private void settle(LivingEntity entity) {
        float total = entity.getAbsorptionAmount();
        if (total < lastTotal) {
            left = Math.max(0, left - (lastTotal - total));
        }
        left = Math.min(left, total);
        lastTotal = total;
    }

    static void tick() {
        for (Iterator<Map.Entry<LivingEntity, BloodWard>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<LivingEntity, BloodWard> entry = it.next();
            LivingEntity entity = entry.getKey();
            BloodWard ward = entry.getValue();
            ward.settle(entity);
            float fade = Math.min(ward.left, ward.perTick);
            ward.left -= fade;
            if (fade > 0) {
                entity.setAbsorptionAmount(entity.getAbsorptionAmount() - fade);
                ward.lastTotal = entity.getAbsorptionAmount();
            }
            if (ward.left <= 0.001F || entity.isRemoved() || !entity.isAlive()) {
                ward.end(entity);
                it.remove();
            }
        }
    }

    /** Called before a player is saved, so none of it stays behind. */
    static void remove(LivingEntity entity) {
        BloodWard ward = ACTIVE.remove(entity);
        if (ward != null) {
            ward.settle(entity);
            ward.end(entity);
        }
    }

    private void end(LivingEntity entity) {
        if (left > 0) {
            entity.setAbsorptionAmount(entity.getAbsorptionAmount() - left);
        }
        AttributeInstance max = entity.getAttribute(Attributes.MAX_ABSORPTION);
        if (max != null) {
            max.removeModifier(ID);
        }
    }

    static void clear() {
        ACTIVE.clear();
    }
}
