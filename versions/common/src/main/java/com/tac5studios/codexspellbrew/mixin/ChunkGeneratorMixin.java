package com.tac5studios.codexspellbrew.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.datafixers.util.Pair;
import com.tac5studios.codexspellbrew.tower.OldLand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets /locate and anything else that searches for structures find Magus towers. */
@SuppressWarnings("unused") // called by the game
@Mixin(ChunkGenerator.class)
public class ChunkGeneratorMixin {
    @ModifyReturnValue(method = "findNearestMapStructure", at = @At("RETURN"))
    private Pair<BlockPos, Holder<Structure>> spellbrew$towers(Pair<BlockPos, Holder<Structure>> found, ServerLevel level, HolderSet<Structure> wanted, BlockPos from, int radius, boolean skipKnown) {
        return OldLand.nearest(level, wanted, from, radius, skipKnown, found);
    }
}
