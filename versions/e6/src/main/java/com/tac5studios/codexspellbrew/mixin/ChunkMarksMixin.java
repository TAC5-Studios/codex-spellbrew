package com.tac5studios.codexspellbrew.mixin;

import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Worlds from 1.21.5 and before keep "herbs sown" as a bare yes or no. Since 1.21.6 NeoForge only takes a compound
 * there, and drops the whole chunk otherwise. So the old mark is wrapped before the chunk is read.
 */
@SuppressWarnings("unused") // called by the game
@Mixin(SerializableChunkData.class)
public abstract class ChunkMarksMixin {
    @ModifyVariable(method = "parse", at = @At("HEAD"), argsOnly = true)
    private static CompoundTag spellbrew$wrapOldMark(CompoundTag chunk) {
        if (chunk.get("neoforge:attachments") instanceof CompoundTag marks && marks.get("codex_spellbrew:herbs_sown") instanceof ByteTag sown) {
            CompoundTag wrapped = new CompoundTag();
            wrapped.put("value", sown);
            marks.put("codex_spellbrew:herbs_sown", wrapped);
        }
        return chunk;
    }
}
