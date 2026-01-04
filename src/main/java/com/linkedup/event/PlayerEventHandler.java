package com.linkedup.event;

import com.linkedup.util.ToastUtil;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PlayerEventHandler {

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer player = handler.getPlayer();
            Component msg = Component.literal(player.getName().getString() + " disconnected")
                    .withStyle(ChatFormatting.GRAY);
            ToastUtil.sendToast(server.getPlayerList().getPlayers(), msg);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            String oldDim = oldPlayer.level().dimension().identifier().toString();
            String newDim = newPlayer.level().dimension().identifier().toString();

            if (!oldDim.equals(newDim)) {
                String dimensionName = getDimensionDisplayName(newDim);
                Component msg = Component.literal(newPlayer.getName().getString() + " entered " + dimensionName)
                        .withStyle(ChatFormatting.AQUA);
                var server = newPlayer.level().getServer();
                if (server != null) {
                    ToastUtil.sendToast(server.getPlayerList().getPlayers(), msg);
                }
            }
        });
    }

    private static String getDimensionDisplayName(String dimensionKey) {
        if (dimensionKey.contains("nether")) {
            return "the Nether";
        } else if (dimensionKey.contains("end")) {
            return "the End";
        } else if (dimensionKey.contains("overworld")) {
            return "the Overworld";
        } else {

            int lastSlash = dimensionKey.lastIndexOf('/');
            if (lastSlash >= 0) {
                return dimensionKey.substring(lastSlash + 1);
            }
            return dimensionKey;
        }
    }
}
