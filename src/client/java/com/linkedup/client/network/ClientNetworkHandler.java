package com.linkedup.client.network;

import com.linkedup.LinkedUp;
import com.linkedup.client.LinkedUpClient;
import com.linkedup.client.hud.ToastOverlay;
import com.linkedup.game.GameState;
import com.linkedup.network.packet.*;
import com.linkedup.util.ComponentJsonUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.*;

public class ClientNetworkHandler {

    public static void registerPacketHandlers() {

        ClientPlayNetworking.registerGlobalReceiver(GameStateS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                LinkedUpClient.getClientGameState().setGameState(packet.state());
                LinkedUp.LOGGER.info("Client received game state: {}", packet.state());

                if (packet.state() == GameState.WAITING || packet.state() == GameState.ENDED) {
                    LinkedUpClient.getClientGameState().clearReviveStatus();
                    LinkedUpClient.getClientGameState().clearChains();
                    LinkedUpClient.getClientGameState().clearActiveEvent();
                    LinkedUpClient.getClientGameState().setRespawnCountdownTicks(0);
                }
                if (packet.state() == GameState.WAITING) {
                    LinkedUpClient.getClientGameState().clearGameEndInfo();
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(TeamsSnapshotS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                LinkedUpClient.getClientGameState().updateTeams(
                        packet.teams(),
                        packet.playerToTeam(),
                        packet.locked()
                );
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(GraceTimerS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                LinkedUpClient.getClientGameState().setGraceTimer(packet.ticksRemaining());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ChainPairsS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                LinkedUpClient.getClientGameState().setChainPairs(packet.chainPairs());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ReviveStatusS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                if (packet.progress() <= 0.0f) {
                    LinkedUpClient.getClientGameState().clearReviveStatus();
                } else {
                    LinkedUpClient.getClientGameState().setReviveStatus(
                            packet.downedPlayer(),
                            packet.reviverPlayer(),
                            packet.progress()
                    );
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ProtectionBubbleS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                Map<UUID, BlockPos> centers = new HashMap<>();
                for (ProtectionBubbleS2CPacket.Bubble bubble : packet.bubbles()) {
                    centers.put(bubble.ownerId(), bubble.center());
                }
                LinkedUpClient.getClientGameState().setPlaceholderCenters(centers);
                LinkedUpClient.getBubbleRenderer().updateBubbles(centers.values().stream().toList());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(GameEndS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                LinkedUpClient.getClientGameState().setGameEndInfo(
                        packet.winningTeamId(),
                        packet.player1Name(),
                        packet.player2Name()
                );
                LinkedUp.LOGGER.info("Client received game end - winners: {} & {}",
                        packet.player1Name(), packet.player2Name());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(BigMessageS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                com.linkedup.client.hud.BigMessageOverlay.showMessage(
                        packet.message(),
                        packet.subtitle(),
                        packet.durationTicks(),
                        packet.color()
                );
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ToastS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                Component msg = ComponentJsonUtil.fromJson(packet.messageJson());
                ToastOverlay.enqueue(msg, packet.durationTicks(), packet.color());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(EventStatusS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                LinkedUpClient.getClientGameState().setActiveEvent(packet.eventName(), packet.ticksRemaining());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(RespawnCountdownS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                LinkedUpClient.getClientGameState().setRespawnCountdownTicks(packet.ticksRemaining());
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(ModsListRequestS2CPacket.TYPE, (packet, context) -> {
            context.client().execute(() -> {
                List<String> mods = new ArrayList<>();
                for (var container : FabricLoader.getInstance().getAllMods()) {
                    var meta = container.getMetadata();
                    mods.add(meta.getId() + "@" + meta.getVersion().getFriendlyString());
                }
                mods.sort(String::compareToIgnoreCase);
                ClientPlayNetworking.send(new ModsListResponseC2SPacket(packet.requestId(), mods));
            });
        });

        LinkedUp.LOGGER.info("Client network handlers registered");
    }
}
