package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;


public record GameEndS2CPacket(
        int winningTeamId,
        UUID player1,
        UUID player2,
        String player1Name,
        String player2Name
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<GameEndS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "game_end"));

    public static final StreamCodec<ByteBuf, GameEndS2CPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            GameEndS2CPacket::winningTeamId,
            UUIDUtil.STREAM_CODEC,
            GameEndS2CPacket::player1,
            UUIDUtil.STREAM_CODEC,
            GameEndS2CPacket::player2,
            ByteBufCodecs.STRING_UTF8,
            GameEndS2CPacket::player1Name,
            ByteBufCodecs.STRING_UTF8,
            GameEndS2CPacket::player2Name,
            GameEndS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
