package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record GraceTimerS2CPacket(int ticksRemaining) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GraceTimerS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "grace_timer"));

    public static final StreamCodec<ByteBuf, GraceTimerS2CPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            GraceTimerS2CPacket::ticksRemaining,
            GraceTimerS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
