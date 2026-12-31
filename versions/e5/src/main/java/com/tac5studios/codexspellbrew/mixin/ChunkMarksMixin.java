package com.tac5studios.codexspellbrew.mixin;

import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;

/** Nothing to do on 1.21.5, which keeps a chunk's marks as 1.21.1 did. versions/e6 has the one that does something. */
@SuppressWarnings("unused") // listed in the mixin config
@Mixin(SerializableChunkData.class)
public abstract class ChunkMarksMixin {
}
