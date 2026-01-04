package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.UUID;

public record ProtectionBubbleS2CPacket(List<Bubble> bubbles) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ProtectionBubbleS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "protection_bubble"));
    public static final StreamCodec<ByteBuf, ProtectionBubbleS2CPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.<ByteBuf, Bubble>list().apply(Bubble.CODEC),
            ProtectionBubbleS2CPacket::bubbles,
            ProtectionBubbleS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Bubble(UUID ownerId, BlockPos center) {
        public static final StreamCodec<ByteBuf, Bubble> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC,
                Bubble::ownerId,
                BlockPos.STREAM_CODEC,
                Bubble::center,
                Bubble::new
        );
    }
}
