package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ToastS2CPacket(String messageJson, int durationTicks, int color) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ToastS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "toast"));

    public static final StreamCodec<ByteBuf, ToastS2CPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            ToastS2CPacket::messageJson,
            ByteBufCodecs.VAR_INT,
            ToastS2CPacket::durationTicks,
            ByteBufCodecs.VAR_INT,
            ToastS2CPacket::color,
            ToastS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

