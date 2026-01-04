package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record GameStateS2CPacket(GameState state) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GameStateS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "game_state"));

    public static final StreamCodec<ByteBuf, GameStateS2CPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(GameState::byId, GameState::ordinal),
            GameStateS2CPacket::state,
            GameStateS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
