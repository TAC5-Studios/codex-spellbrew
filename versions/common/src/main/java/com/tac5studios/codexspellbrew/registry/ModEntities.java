package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.compat.Ids;
import com.tac5studios.codexspellbrew.wish.Dragonling;
import com.tac5studios.codexspellbrew.wish.StarEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CodexSpellbrew.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StarEntity>> CELESTIAL_STAR = ENTITIES.register("celestial_star",
            () -> EntityType.Builder.of(StarEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .clientTrackingRange(6)
                    .updateInterval(20)
                    .build(Ids.entity("celestial_star")));

    public static final DeferredHolder<EntityType<?>, EntityType<Dragonling>> DRAGONLING = ENTITIES.register("dragonling",
            () -> EntityType.Builder.of(Dragonling::new, MobCategory.MISC)
                    .sized(0.55F, 0.6F)
                    .eyeHeight(0.5F)
                    .fireImmune()
                    .clientTrackingRange(8)
                    .build(Ids.entity("dragonling")));

    private ModEntities() {
    }
}
