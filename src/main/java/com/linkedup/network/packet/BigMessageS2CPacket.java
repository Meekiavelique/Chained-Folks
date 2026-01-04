package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record BigMessageS2CPacket(String message, String subtitle, int durationTicks,
                                  int color) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BigMessageS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "big_message"));

    public static final StreamCodec<ByteBuf, BigMessageS2CPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            BigMessageS2CPacket::message,
            ByteBufCodecs.STRING_UTF8,
            BigMessageS2CPacket::subtitle,
            ByteBufCodecs.VAR_INT,
            BigMessageS2CPacket::durationTicks,
            ByteBufCodecs.VAR_INT,
            BigMessageS2CPacket::color,
            BigMessageS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
