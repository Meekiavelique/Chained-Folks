package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record EventStatusS2CPacket(String eventName, int ticksRemaining) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<EventStatusS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "event_status"));

    public static final StreamCodec<ByteBuf, EventStatusS2CPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            EventStatusS2CPacket::eventName,
            ByteBufCodecs.VAR_INT,
            EventStatusS2CPacket::ticksRemaining,
            EventStatusS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

