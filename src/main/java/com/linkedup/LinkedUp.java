package com.linkedup;

import com.linkedup.command.ModCommands;
import com.linkedup.event.PlayerEventHandler;
import com.linkedup.game.*;
import com.linkedup.network.ClientModsQueryService;
import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.ProtectionBubbleS2CPacket;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LinkedUp implements ModInitializer {
    public static final String MOD_ID = "linkedup";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static MinecraftServer serverInstance;
    private static GameStateManager gameStateManager;
    private static TeamManager teamManager;
    private static ChainManager chainManager;
    private static ReviveManager reviveManager;
    private static PlaceholderManager placeholderManager;
    private static com.linkedup.event.GameEventManager gameEventManager;
    private int bubbleSyncTick = 0;

    public static MinecraftServer getServer() {
        return serverInstance;
    }

    public static GameStateManager getGameStateManager() {
        return gameStateManager;
    }

    public static TeamManager getTeamManager() {
        return teamManager;
    }

    public static ChainManager getChainManager() {
        return chainManager;
    }

    public static ReviveManager getReviveManager() {
        return reviveManager;
    }

    public static PlaceholderManager getPlaceholderManager() {
        return placeholderManager;
    }

    public static com.linkedup.event.GameEventManager getGameEventManager() {
        return gameEventManager;
    }

    @Override
    public void onInitialize() {
        LOGGER.info("LinkedUp initializing...");


        NetworkHandler.registerPackets();


        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                ModCommands.register(dispatcher));


        PlayerEventHandler.register();


        WaitingLobbyManager.register();


        PlaceholderManager.register();


        ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);


        ServerTickEvents.END_SERVER_TICK.register(this::onServerTick);

        LOGGER.info("LinkedUp initialized!");
    }

    private void onServerStarted(MinecraftServer server) {
        serverInstance = server;


        server.setDifficulty(Difficulty.EASY, true);


        gameStateManager = GameStateManager.create(server);
        teamManager = new TeamManager();
        chainManager = new ChainManager();
        reviveManager = new ReviveManager();
        placeholderManager = new PlaceholderManager();
        gameEventManager = new com.linkedup.event.GameEventManager();
    }

    private void onServerStopping(MinecraftServer server) {

        if (server.overworld() != null) {
            server.overworld().getDataStorage().saveAndJoin();
        }


        serverInstance = null;
        gameStateManager = null;
        teamManager = null;
        chainManager = null;
        reviveManager = null;
        placeholderManager = null;
        gameEventManager = null;
    }

    private void onServerTick(MinecraftServer server) {
        ClientModsQueryService.tick(server);
        if (gameStateManager != null) {
            gameStateManager.tick();
        }
        if (chainManager != null &&
                gameStateManager != null &&
                (gameStateManager.getCurrentState() == GameState.GRACE ||
                        gameStateManager.getCurrentState() == GameState.RUNNING)) {
            chainManager.tick(server);
        }
        if (reviveManager != null) {
            reviveManager.tick(server);
        }
        if (gameEventManager != null && gameStateManager != null &&
                gameStateManager.getCurrentState() == GameState.RUNNING) {
            gameEventManager.tick(server, server.overworld().getGameTime());
        }


        if (gameStateManager != null &&
                (gameStateManager.getCurrentState() == GameState.GRACE ||
                        gameStateManager.getCurrentState() == GameState.RUNNING)) {
            bubbleSyncTick++;
            if (bubbleSyncTick % 20 == 0) {
                if (placeholderManager != null) {
                    NetworkHandler.sendToAllClients(new ProtectionBubbleS2CPacket(placeholderManager.getBubbles()));
                }
            }
        } else {
            bubbleSyncTick = 0;
        }
    }
}
