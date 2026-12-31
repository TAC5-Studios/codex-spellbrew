package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.config.PotionSettings;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/** The server's potion settings, so tooltips show what the potions really do there. */
public record PotionNumbers(List<Integer> values) implements CustomPacketPayload {
    public static final Type<PotionNumbers> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "potion_numbers"));
    private static final StreamCodec<ByteBuf, PotionNumbers> CODEC =
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(256)).map(PotionNumbers::new, PotionNumbers::values);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (numbers, context) ->
                PotionSettings.show(numbers.values.stream().mapToInt(Integer::intValue).toArray()));
    }

    private static PotionNumbers current() {
        return new PotionNumbers(Arrays.stream(PotionSettings.values()).boxed().toList());
    }

    /** On joining and on /reload. */
    public static void onSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(player -> send(player, current()));
    }

    public static void sendToAll() {
        PacketDistributor.sendToAllPlayers(current());
    }

    private static void send(ServerPlayer player, PotionNumbers numbers) {
        PacketDistributor.sendToPlayer(player, numbers);
    }

    @Override
    public @NotNull Type<PotionNumbers> type() {
        return TYPE;
    }
}
