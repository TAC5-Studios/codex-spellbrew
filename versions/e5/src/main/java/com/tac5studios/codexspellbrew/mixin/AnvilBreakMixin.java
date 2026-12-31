package com.tac5studios.codexspellbrew.mixin;

import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Wish;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Smith's Blessing: the anvil never wears. */
@SuppressWarnings("unused") // called by the game
@Mixin(AnvilMenu.class)
public abstract class AnvilBreakMixin {
    @ModifyConstant(method = "/^lambda\\$onTake\\$/", constant = @Constant(floatValue = 0.12F))
    private static float codex_spellbrew$holds(float chance, Player player, Level level, BlockPos pos) {
        return Blessings.has(player, Wish.SMITHS_BLESSING) ? 0 : chance;
    }
}
