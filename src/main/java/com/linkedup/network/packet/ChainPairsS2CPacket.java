package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public record ChainPairsS2CPacket(Map<UUID, UUID> chainPairs) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ChainPairsS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "chain_pairs"));

    public static final StreamCodec<ByteBuf, ChainPairsS2CPacket> CODEC = new StreamCodec<>() {
        @Override
        public ChainPairsS2CPacket decode(ByteBuf buf) {
            int count = ByteBufCodecs.VAR_INT.decode(buf);
            Map<UUID, UUID> pairs = new HashMap<>();
            for (int i = 0; i < count; i++) {
                UUID player1 = UUIDUtil.STREAM_CODEC.decode(buf);
                UUID player2 = UUIDUtil.STREAM_CODEC.decode(buf);
                pairs.put(player1, player2);
            }
            return new ChainPairsS2CPacket(pairs);
        }

        @Override
        public void encode(ByteBuf buf, ChainPairsS2CPacket packet) {
            ByteBufCodecs.VAR_INT.encode(buf, packet.chainPairs.size());
            for (Map.Entry<UUID, UUID> entry : packet.chainPairs.entrySet()) {
                UUIDUtil.STREAM_CODEC.encode(buf, entry.getKey());
                UUIDUtil.STREAM_CODEC.encode(buf, entry.getValue());
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
