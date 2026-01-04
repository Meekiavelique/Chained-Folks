package com.linkedup.network;

import com.linkedup.LinkedUp;
import com.linkedup.network.packet.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class NetworkHandler {

    public static void registerPackets() {

        PayloadTypeRegistry.playS2C().register(GameStateS2CPacket.TYPE, GameStateS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(TeamsSnapshotS2CPacket.TYPE, TeamsSnapshotS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(GraceTimerS2CPacket.TYPE, GraceTimerS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ChainPairsS2CPacket.TYPE, ChainPairsS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ReviveStatusS2CPacket.TYPE, ReviveStatusS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ProtectionBubbleS2CPacket.TYPE, ProtectionBubbleS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(GameEndS2CPacket.TYPE, GameEndS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(BigMessageS2CPacket.TYPE, BigMessageS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ToastS2CPacket.TYPE, ToastS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(EventStatusS2CPacket.TYPE, EventStatusS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(RespawnCountdownS2CPacket.TYPE, RespawnCountdownS2CPacket.CODEC);
        PayloadTypeRegistry.playS2C().register(ModsListRequestS2CPacket.TYPE, ModsListRequestS2CPacket.CODEC);


        PayloadTypeRegistry.playC2S().register(JoinTeamC2SPacket.TYPE, JoinTeamC2SPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(LeaveTeamC2SPacket.TYPE, LeaveTeamC2SPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(StartGameC2SPacket.TYPE, StartGameC2SPacket.CODEC);
        PayloadTypeRegistry.playC2S().register(ModsListResponseC2SPacket.TYPE, ModsListResponseC2SPacket.CODEC);


        ServerPlayNetworking.registerGlobalReceiver(JoinTeamC2SPacket.TYPE, JoinTeamC2SPacket::handle);
        ServerPlayNetworking.registerGlobalReceiver(LeaveTeamC2SPacket.TYPE, LeaveTeamC2SPacket::handle);
        ServerPlayNetworking.registerGlobalReceiver(StartGameC2SPacket.TYPE, StartGameC2SPacket::handle);
        ServerPlayNetworking.registerGlobalReceiver(ModsListResponseC2SPacket.TYPE, ModsListResponseC2SPacket::handle);

        LinkedUp.LOGGER.info("Network packets registered");
    }

    public static void sendToClient(ServerPlayer player, CustomPacketPayload packet) {
        ServerPlayNetworking.send(player, packet);
    }

    public static void sendToAllClients(CustomPacketPayload packet) {
        if (LinkedUp.getServer() != null) {
            for (ServerPlayer player : LinkedUp.getServer().getPlayerList().getPlayers()) {
                sendToClient(player, packet);
            }
        }
    }
}
