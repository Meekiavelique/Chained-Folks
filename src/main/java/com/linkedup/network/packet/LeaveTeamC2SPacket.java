package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record LeaveTeamC2SPacket() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LeaveTeamC2SPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "leave_team"));

    public static final StreamCodec<ByteBuf, LeaveTeamC2SPacket> CODEC = new StreamCodec<>() {
        @Override
        public LeaveTeamC2SPacket decode(ByteBuf buf) {
            return new LeaveTeamC2SPacket();
        }

        @Override
        public void encode(ByteBuf buf, LeaveTeamC2SPacket packet) {

        }
    };

    public static void handle(LeaveTeamC2SPacket packet, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {
            if (LinkedUp.getTeamManager() != null) {
                LinkedUp.getTeamManager().leaveTeam(context.player().getUUID());
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
