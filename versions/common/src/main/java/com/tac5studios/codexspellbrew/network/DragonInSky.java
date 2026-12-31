package com.tac5studios.codexspellbrew.network;

import com.tac5studios.codexspellbrew.CodexSpellbrew;
import com.tac5studios.codexspellbrew.client.AureliosShow;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Where Aurelios was called and how far along he is.
 *
 * @param age      ticks since the stars rose
 * @param leaving  ticks since he started to leave, -1 while he stays
 * @param seenFrom how far away the sky still changes
 */
public record DragonInSky(Vec3 at, float yaw, int age, int leaving, int seenFrom) implements CustomPacketPayload {
    public static final Type<DragonInSky> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CodexSpellbrew.MOD_ID, "dragon_in_sky"));
    private static final StreamCodec<ByteBuf, DragonInSky> CODEC = StreamCodec.of((buf, d) -> {
        buf.writeDouble(d.at.x).writeDouble(d.at.y).writeDouble(d.at.z);
        buf.writeFloat(d.yaw).writeInt(d.age).writeInt(d.leaving).writeInt(d.seenFrom);
    }, buf -> new DragonInSky(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat(), buf.readInt(), buf.readInt(), buf.readInt()));

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (dragon, context) -> AureliosShow.show(dragon));
    }

    @Override
    public @NotNull Type<DragonInSky> type() {
        return TYPE;
    }
}
