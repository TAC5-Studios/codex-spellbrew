package com.tac5studios.codexspellbrew.compat.v3;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.SeekerNeedle;
import com.tac5studios.codexspellbrew.compat.Looks;
import com.tac5studios.codexspellbrew.grimoire.RecipeItem;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.wish.DragonlingEggItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@SuppressWarnings("unused") // picked by name in Looks
public final class Looks3 implements Looks {
    @Override
    public void register(IEventBus modBus) {
        modBus.addListener(PadModel3::wrap);
        modBus.addListener((RegisterColorHandlersEvent.Item event) -> {
            event.register(DragonlingEggItem::tint, ModItems.DRAGONLING_EGG.get());
            event.register(RecipeItem::tint, ModItems.POTION_RECIPE.get());
        });
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ItemProperties.register(ModItems.STAR_SEEKER.get(), id("needle"), (stack, level, holder, seed) -> SeekerNeedle.needle(holder));
            ItemProperties.register(ModItems.STAR_SEEKER.get(), id("beat"), (stack, level, holder, seed) -> SeekerNeedle.isLit(holder) ? 1 : 0);
        }));
    }

    @Override
    public ParticleRenderType glow() {
        return GlowSheet3.INSTANCE;
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, name);
    }
}
