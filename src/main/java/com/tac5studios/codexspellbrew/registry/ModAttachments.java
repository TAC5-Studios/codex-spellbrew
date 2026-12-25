package com.tac5studios.codexspellbrew.registry;

import com.mojang.serialization.Codec;
import com.tac5studios.codexspellbrew.CodexSpellbrew;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What chunks remember. */
public final class ModAttachments {
    private static final DeferredRegister<AttachmentType<?>> TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CodexSpellbrew.MOD_ID);

    /** This chunk had its turn at growing wild herbs. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> HERBS_SOWN = TYPES.register("herbs_sown", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build());

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    private ModAttachments() {
    }
}
