package com.linkedup.util;

import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.ToastS2CPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;


public class ToastUtil {

    private static final int DEFAULT_DURATION_TICKS = 60;
    private static final int DEFAULT_COLOR = 0xFFFFFF;

    public static void sendToast(ServerPlayer player, Component message) {
        if (player == null || message == null) return;
        String json = ComponentJsonUtil.toJson(message);
        NetworkHandler.sendToClient(player, new ToastS2CPacket(json, DEFAULT_DURATION_TICKS, DEFAULT_COLOR));
    }

    public static void sendToast(Iterable<ServerPlayer> players, Component message) {
        if (players == null || message == null) return;
        String json = ComponentJsonUtil.toJson(message);
        ToastS2CPacket packet = new ToastS2CPacket(json, DEFAULT_DURATION_TICKS, DEFAULT_COLOR);
        for (ServerPlayer player : players) {
            if (player != null) {
                NetworkHandler.sendToClient(player, packet);
            }
        }
    }

    public static void sendToast(ServerPlayer player, String message) {
        sendToast(player, Component.literal(message));
    }

    public static void sendToast(Iterable<ServerPlayer> players, String message) {
        sendToast(players, Component.literal(message));
    }
}
