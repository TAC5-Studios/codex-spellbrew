package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.grimoire.GrimoireRecipe;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Recipes from the Grimoire need to know who is standing at the crafting table. */
@Mixin(CraftingMenu.class)
@SuppressWarnings("unused") // called by the game
public abstract class CraftingMenuMixin {
    @Inject(method = "slotChangedCraftingGrid", at = @At("HEAD"))
    private static void codex_spellbrew$remember(AbstractContainerMenu menu, ServerLevel level, Player player, CraftingContainer grid, ResultContainer result, RecipeHolder<CraftingRecipe> last, CallbackInfo ci) {
        GrimoireRecipe.craftingFor(player);
    }

    @Inject(method = "slotChangedCraftingGrid", at = @At("RETURN"))
    private static void codex_spellbrew$forget(AbstractContainerMenu menu, ServerLevel level, Player player, CraftingContainer grid, ResultContainer result, RecipeHolder<CraftingRecipe> last, CallbackInfo ci) {
        GrimoireRecipe.craftingFor(null);
    }
}
