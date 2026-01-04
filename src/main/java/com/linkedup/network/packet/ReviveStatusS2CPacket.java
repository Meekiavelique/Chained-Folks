package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;

public record ReviveStatusS2CPacket(
        UUID downedPlayer,
        UUID reviverPlayer,
        float progress
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ReviveStatusS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "revive_status"));

    public static final StreamCodec<ByteBuf, ReviveStatusS2CPacket> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC,
            ReviveStatusS2CPacket::downedPlayer,
            UUIDUtil.STREAM_CODEC,
            ReviveStatusS2CPacket::reviverPlayer,
            ByteBufCodecs.FLOAT,
            ReviveStatusS2CPacket::progress,
            ReviveStatusS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
