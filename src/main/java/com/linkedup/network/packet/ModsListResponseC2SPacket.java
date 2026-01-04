package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import com.linkedup.network.ClientModsQueryService;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record ModsListResponseC2SPacket(UUID requestId, List<String> mods) implements CustomPacketPayload {
    public static final Type<ModsListResponseC2SPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "mods_list_response"));

    private static final StreamCodec<ByteBuf, List<String>> MODS_CODEC =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(2048));

    public static final StreamCodec<ByteBuf, ModsListResponseC2SPacket> CODEC = StreamCodec.composite(
            ModsListRequestS2CPacket.UUID_CODEC,
            ModsListResponseC2SPacket::requestId,
            MODS_CODEC,
            packet -> packet.mods == null ? List.of() : packet.mods,
            ModsListResponseC2SPacket::new
    );

    public static void handle(ModsListResponseC2SPacket packet, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            List<String> mods = packet.mods == null ? List.of() : new ArrayList<>(packet.mods);
            ClientModsQueryService.handleResponse(context.player(), packet.requestId, mods);
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

