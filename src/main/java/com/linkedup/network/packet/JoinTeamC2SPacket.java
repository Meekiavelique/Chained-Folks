package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record JoinTeamC2SPacket(int teamId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<JoinTeamC2SPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "join_team"));

    public static final StreamCodec<ByteBuf, JoinTeamC2SPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            JoinTeamC2SPacket::teamId,
            JoinTeamC2SPacket::new
    );

    public static void handle(JoinTeamC2SPacket packet, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            if (LinkedUp.getTeamManager() != null) {
                LinkedUp.getTeamManager().joinTeam(context.player().getUUID(), packet.teamId);
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
