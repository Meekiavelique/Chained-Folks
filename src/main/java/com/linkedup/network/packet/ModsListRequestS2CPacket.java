package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.UUID;

public record ModsListRequestS2CPacket(UUID requestId) implements CustomPacketPayload {
    public static final Type<ModsListRequestS2CPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "mods_list_request"));

    public static final StreamCodec<ByteBuf, UUID> UUID_CODEC = StreamCodec.of(
            (buf, uuid) -> {
                buf.writeLong(uuid.getMostSignificantBits());
                buf.writeLong(uuid.getLeastSignificantBits());
            },
            buf -> new UUID(buf.readLong(), buf.readLong())
    );

    public static final StreamCodec<ByteBuf, ModsListRequestS2CPacket> CODEC = StreamCodec.composite(
            UUID_CODEC,
            ModsListRequestS2CPacket::requestId,
            ModsListRequestS2CPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

