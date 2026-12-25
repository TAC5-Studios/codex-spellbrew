package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.wish.Blessings;
import com.tac5studios.codexspellbrew.wish.Wish;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** The blessings of one player, and the colour of their eyes or -1. */
public record BlessingList(UUID player, Set<Wish> wishes, int gaze) implements CustomPacketPayload {
    public static final Type<BlessingList> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "blessing_list"));
    private static final StreamCodec<ByteBuf, Set<Wish>> WISHES = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(128))
            .map(ids -> ids.stream().map(Wish::byId).filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new)), set -> List.copyOf(set.stream().map(Wish::id).toList()));
    private static final StreamCodec<ByteBuf, BlessingList> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, BlessingList::player, WISHES, BlessingList::wishes, ByteBufCodecs.INT, BlessingList::gaze, BlessingList::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (news, context) -> Blessings.learn(news.player, news.wishes, news.gaze));
    }

    @Override
    public @NotNull Type<BlessingList> type() {
        return TYPE;
    }
}
