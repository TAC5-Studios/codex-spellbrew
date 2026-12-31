package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.Tier;
import com.tac5studios.codexspellbrew.book.SpellEnchant;
import com.tac5studios.codexspellbrew.client.GrimoireScreen;
import com.tac5studios.codexspellbrew.config.EnchantSettings;
import com.tac5studios.codexspellbrew.effect.Discoveries;
import com.tac5studios.codexspellbrew.grimoire.EnchantPages;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What the reader has found, and the numbers of this server for exactly those enchants. */
public record GrimoirePages(List<String> enchants, List<String> potions, List<Integer> pages, List<String> fresh, Map<String, List<Double>> numbers) implements CustomPacketPayload {
    public static final Type<GrimoirePages> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "grimoire"));
    private static final StreamCodec<RegistryFriendlyByteBuf, List<String>> NAMES = ByteBufCodecs.STRING_UTF8.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list());
    private static final StreamCodec<RegistryFriendlyByteBuf, GrimoirePages> CODEC = StreamCodec.composite(
            NAMES, GrimoirePages::enchants,
            NAMES, GrimoirePages::potions,
            ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()), GrimoirePages::pages,
            NAMES, GrimoirePages::fresh,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8.cast(), ByteBufCodecs.DOUBLE.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list())), GrimoirePages::numbers,
            GrimoirePages::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (pages, context) -> GrimoireScreen.open(pages));
    }

    public static void open(ServerPlayer reader) {
        List<String> enchants = Discoveries.enchants(reader);
        Map<String, List<Double>> numbers = new HashMap<>();
        for (SpellEnchant enchant : SpellEnchant.all()) {
            if (enchants.contains(enchant.id().getPath())) {
                for (EnchantPages.Row row : EnchantPages.of(enchant.id().getPath(), enchant.start() == Tier.GOD)) {
                    numbers.put(row.path(), Arrays.stream(EnchantSettings.shown(row.path())).boxed().toList());
                }
            }
        }
        PacketDistributor.sendToPlayer(reader, new GrimoirePages(enchants, Discoveries.potions(reader), Discoveries.pages(reader), Discoveries.fresh(reader), numbers));
    }

    @Override
    public @NotNull Type<GrimoirePages> type() {
        return TYPE;
    }
}
