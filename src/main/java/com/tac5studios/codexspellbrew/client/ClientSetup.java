package com.tac5studios.codexspellbrew.client;

import com.tac5studios.codexspellbrew.grimoire.RecipeItem;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.book.GearEnchants;
import com.tac5studios.codexspellbrew.effect.ArmorSpells;
import com.tac5studios.codexspellbrew.effect.DragonWeapons;
import com.tac5studios.codexspellbrew.effect.Loan;
import com.tac5studios.codexspellbrew.registry.ModBlockEntities;
import com.tac5studios.codexspellbrew.registry.ModComponents;
import com.tac5studios.codexspellbrew.registry.ModEntities;
import com.tac5studios.codexspellbrew.registry.ModItems;
import com.tac5studios.codexspellbrew.registry.ModMenus;
import com.tac5studios.codexspellbrew.wish.DragonlingEggItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;
import java.util.Set;

@SuppressWarnings("unused") // created by NeoForge
@Mod(value = CodexSpellbrew.MOD_ID, dist = Dist.CLIENT)
public class ClientSetup {
    public ClientSetup(IEventBus modBus) {
        modBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(ModMenus.ARCANE_ANVIL.get(), ArcaneAnvilScreen::new);
            event.register(ModMenus.ARCANE_TABLE.get(), ArcaneTableScreen::new);
            event.register(ModMenus.ARCANE_CAULDRON.get(), ArcaneCauldronScreen::new);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(ModBlockEntities.ARCANE_TABLE.get(), ArcaneTableRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.LECTERN.get(), MaterialLecternRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.WARP_PAD.get(), context -> new WarpPadRenderer());
            event.registerEntityRenderer(ModEntities.CELESTIAL_STAR.get(), StarRenderer::new);
            event.registerBlockEntityRenderer(ModBlockEntities.WING_DISPLAY.get(), context -> new WingDisplayRenderer());
            event.registerEntityRenderer(ModEntities.DRAGONLING.get(), DragonlingRenderer::new);
        });
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(MagusHat.LAYER, MagusHat::create);
            event.registerLayerDefinition(DragonlingModel.LAYER, DragonlingModel::create);
        });
        modBus.addListener((RegisterColorHandlersEvent.Item event) -> {
            event.register(DragonlingEggItem::tint, ModItems.DRAGONLING_EGG.get());
            event.register(RecipeItem::tint, ModItems.POTION_RECIPE.get());
        });
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> {
            for (PlayerSkin.Model skin : event.getSkins()) {
                if (event.getSkin(skin) instanceof PlayerRenderer player) {
                    player.addLayer(new GazeLayer(player));
                    player.addLayer(new WingLayer<>(player));
                    player.addLayer(new ShoulderLayer(player, event.getEntityModels()));
                }
            }
            if (event.getRenderer(EntityType.ARMOR_STAND) instanceof ArmorStandRenderer stand) {
                stand.addLayer(new WingLayer<>(stand));
            }
            if (event.getRenderer(EntityType.VILLAGER) instanceof VillagerRenderer villager) {
                villager.addLayer(new MagusLook<>(villager, event.getEntityModels()));
            }
            if (event.getRenderer(EntityType.ZOMBIE_VILLAGER) instanceof ZombieVillagerRenderer zombie) {
                zombie.addLayer(new MagusLook<>(zombie, event.getEntityModels()));
            }
        });
        modBus.addListener(ClientSetup::hideVanillaBooks);
        modBus.addListener(EnchantParticles::register);
        modBus.addListener(PadModel::wrap);
        modBus.addListener(GodKey::register);
        NeoForge.EVENT_BUS.addListener(GodKey::onTick);
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(SeekerNeedle::register));
        NeoForge.EVENT_BUS.addListener(SeekerNeedle::onTick);
        NeoForge.EVENT_BUS.register(new AureliosShow());
        NeoForge.EVENT_BUS.register(new WishClient());
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelowAll(SecondSkinFlash.ID, SecondSkinFlash::render));
        ClientSettings.load();
        NeoForge.EVENT_BUS.addListener(ClientSetup::colorEnchants);
        NeoForge.EVENT_BUS.addListener(ProspectorSight::onTick);
        NeoForge.EVENT_BUS.addListener(ProspectorSight::onRender);
    }

    /** Shows Spellbrew enchants on gear in their tier colour, with plain numbers for the level. */
    private static void colorEnchants(ItemTooltipEvent event) {
        List<Component> lines = event.getToolTip();
        flavor(event);
        noteState(event);
        for (GearEnchants.Applied applied : GearEnchants.on(event.getItemStack())) {
            String vanilla = Enchantment.getFullname(applied.holder(), applied.level()).getString();
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).getString().equals(vanilla)) {
                    MutableComponent name = applied.enchant().name();
                    if (applied.enchant().maxLevel() > 1) {
                        name.append(" " + applied.level());
                    }
                    lines.set(i, name.withStyle(s -> s.withColor(applied.tier().color())));
                    break;
                }
            }
        }
    }

    /** Flavor text for the items that have no tooltip of their own, right under the name. */
    private static void flavor(ItemTooltipEvent event) {
        Item item = event.getItemStack().getItem();
        if (event.getToolTip().isEmpty() || !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(CodexSpellbrew.MOD_ID)) {
            return;
        }
        String key = item instanceof ItemNameBlockItem ? "item.codex_spellbrew.seeds.lore" : isPlain(item) ? item.getDescriptionId() + ".lore" : null;
        if (key != null) {
            event.getToolTip().add(1, Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }

    private static boolean isPlain(Item item) {
        return Set.of(ModItems.ESSENCE_OF_MAGIC.get(), ModItems.DRAGON_SCALE_TRIM.get(), ModItems.ARCANE_ANVIL.get(), ModItems.ARCANE_TABLE.get(),
                ModItems.ARCANE_CAULDRON.get(), ModItems.LECTERN.get(), ModItems.RUNED_OBSIDIAN.get(), ModItems.RUNE_HEART.get()).contains(item);
    }

    /** What Spellthief borrowed for this item, how many glyphs a shield holds and what Ouroboros added. */
    private static void noteState(ItemTooltipEvent event) {
        Loan loan = event.getItemStack().get(ModComponents.LOAN.get());
        HolderLookup.Provider registries = event.getContext().registries();
        if (loan != null && !loan.over() && registries != null) {
            registries.lookupOrThrow(Registries.ENCHANTMENT).get(ResourceKey.create(Registries.ENCHANTMENT, loan.enchant())).ifPresent(enchant ->
                    event.getToolTip().add(Component.translatable("tooltip.codex_spellbrew.borrowed", Enchantment.getFullname(enchant, loan.level()), loan.secondsLeft())
                            .withStyle(ChatFormatting.LIGHT_PURPLE)));
        }
        Integer rebirths = event.getItemStack().get(ModComponents.REBIRTHS.get());
        if (rebirths != null) {
            event.getToolTip().add(Component.translatable("tooltip.codex_spellbrew.rebirths", rebirths, (int) DragonWeapons.rebirthBonus(event.getItemStack())).withStyle(ChatFormatting.GOLD));
        }
        Integer glyphs = event.getItemStack().get(ModComponents.GLYPHS.get());
        if (glyphs != null) {
            event.getToolTip().add(Component.translatable("tooltip.codex_spellbrew.glyphs", glyphs, ArmorSpells.glyphsNeeded()).withStyle(ChatFormatting.AQUA));
        }
    }

    /** The game lists a vanilla enchanted book for every enchantment; ours only exist as their own books. */
    private static void hideVanillaBooks(BuildCreativeModeTabContentsEvent event) {
        for (ItemStack stack : List.copyOf(event.getParentEntries())) {
            if (isOurs(stack)) {
                event.remove(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
            }
        }
        for (ItemStack stack : List.copyOf(event.getSearchEntries())) {
            if (isOurs(stack)) {
                event.remove(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY);
            }
        }
    }

    private static boolean isOurs(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK) && !GearEnchants.on(stack).isEmpty();
    }
}
