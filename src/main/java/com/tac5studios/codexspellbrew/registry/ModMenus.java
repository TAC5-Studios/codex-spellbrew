package com.tac5studios.codexspellbrew.registry;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.anvil.ArcaneAnvilMenu;
import com.tac5studios.codexspellbrew.cauldron.ArcaneCauldronMenu;
import com.tac5studios.codexspellbrew.table.ArcaneTableMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CodexSpellbrew.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ArcaneAnvilMenu>> ARCANE_ANVIL =
            MENUS.register("arcane_anvil", () -> new MenuType<>(ArcaneAnvilMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<ArcaneTableMenu>> ARCANE_TABLE =
            MENUS.register("arcane_table", () -> new MenuType<>(ArcaneTableMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<ArcaneCauldronMenu>> ARCANE_CAULDRON =
            MENUS.register("arcane_cauldron", () -> new MenuType<>(ArcaneCauldronMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {
    }
}
