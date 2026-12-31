package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.DragonVisions;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows one of the God enchants' big visuals to everyone near it.
 *
 * @param body  the entity it moves with, -1 for none
 * @param ticks how long it lasts
 */
public record Vision(Kind kind, int body, Vec3 at, Vec3 detail, int ticks, List<Integer> others) implements CustomPacketPayload {
    public enum Kind {
        OUROBOROS, SUN_CHARGE, SUN, BLAST, LEVIATHAN, TIAMAT, FAFNIR, CYCLONE, ROOTS, SERPENT_RING, ECLIPSE, EYES, CRUMBLE, SHOCKWAVE, ATTUNE
    }

    public static final Type<Vision> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "vision"));
    private static final double SEEN_FROM = 160;
    private static final StreamCodec<ByteBuf, Vision> CODEC = StreamCodec.of((buf, v) -> {
        buf.writeByte(v.kind.ordinal());
        buf.writeInt(v.body);
        write(buf, v.at);
        write(buf, v.detail);
        buf.writeInt(v.ticks);
        buf.writeByte(v.others.size());
        v.others.forEach(buf::writeInt);
    }, buf -> new Vision(Kind.values()[Math.floorMod(buf.readByte(), Kind.values().length)], buf.readInt(), read(buf), read(buf), buf.readInt(), ids(buf)));

    /** Other bodies the visual reaches for, -1 for none. */
    private static List<Integer> ids(ByteBuf buf) {
        List<Integer> out = new ArrayList<>();
        for (int left = buf.readUnsignedByte(); left > 0; left--) {
            out.add(buf.readInt());
        }
        return out;
    }

    private static void write(ByteBuf buf, Vec3 v) {
        buf.writeDouble(v.x).writeDouble(v.y).writeDouble(v.z);
    }

    private static Vec3 read(ByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (vision, context) -> DragonVisions.show(vision));
    }

    public static void at(ServerLevel level, Kind kind, Vec3 at, Vec3 detail, int ticks) {
        send(level, new Vision(kind, -1, at, detail, ticks, List.of()));
    }

    public static void at(ServerLevel level, Kind kind, Vec3 at, Vec3 detail, int ticks, List<Integer> others) {
        send(level, new Vision(kind, -1, at, detail, ticks, others));
    }

    public static void on(ServerLevel level, Kind kind, Entity body, Vec3 detail, int ticks) {
        on(level, kind, body, detail, ticks, List.of());
    }

    public static void on(ServerLevel level, Kind kind, Entity body, Vec3 detail, int ticks, List<Integer> others) {
        send(level, new Vision(kind, body.getId(), body.position(), detail, ticks, others));
    }

    private static void send(ServerLevel level, Vision vision) {
        PacketDistributor.sendToPlayersNear(level, null, vision.at.x, vision.at.y, vision.at.z, SEEN_FROM, vision);
    }

    @Override
    public @NotNull Type<Vision> type() {
        return TYPE;
    }
}
