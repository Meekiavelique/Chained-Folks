package com.linkedup.game;

import com.linkedup.LinkedUp;
import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.BigMessageS2CPacket;
import com.linkedup.network.packet.GameEndS2CPacket;
import com.linkedup.network.packet.GameStateS2CPacket;
import com.linkedup.network.packet.GraceTimerS2CPacket;
import com.linkedup.util.ToastUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.DimensionDataStorage;

import java.util.UUID;

public class GameStateManager {
    private static final double WAITING_BORDER_SIZE = 50.0;
    private static final double GAME_BORDER_SIZE = 2000.0;
    private static final int GRACE_PERIOD_TICKS = 2400;
    private static final long BORDER_GROWTH_TICKS = GRACE_PERIOD_TICKS;

    private final MinecraftServer server;
    private final GameStateSavedData data;

    private GameStateManager(MinecraftServer server, GameStateSavedData data) {
        this.server = server;
        this.data = data;
    }

    public static GameStateManager create(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        DimensionDataStorage storage = overworld.getDataStorage();
        GameStateSavedData data = storage.computeIfAbsent(GameStateSavedData.TYPE);
        return new GameStateManager(server, data);
    }

    public void tick() {
        switch (data.currentState) {
            case WAITING -> {
                enforceWaitingBorder();
            }
            case GRACE -> {
                data.graceTicksRemaining--;
                data.setDirty();

                if (data.graceTicksRemaining % 20 == 0) {
                    syncGraceTimer();
                }

                if (data.graceTicksRemaining <= 0) {
                    transitionToRunning();
                }
            }
            case RUNNING -> {
            }
            case ENDED -> {
                data.graceTicksRemaining--;
                if (data.graceTicksRemaining <= 0) {
                    transitionTo(GameState.WAITING);
                }
            }
        }
    }

    public void transitionTo(GameState newState) {
        if (data.currentState == newState) return;

        GameState oldState = data.currentState;
        data.currentState = newState;

        LinkedUp.LOGGER.info("Game state transition: {} -> {}", oldState, newState);

        switch (newState) {
            case WAITING -> enterWaiting();
            case GRACE -> enterGrace();
            case RUNNING -> enterRunning();
            case ENDED -> enterEnded();
        }

        syncToAllClients();
        data.setDirty();
    }

    private void enterWaiting() {
        ServerLevel overworld = server.overworld();

        WorldBorder border = overworld.getWorldBorder();
        var spawn = overworld.getRespawnData().pos();
        border.setCenter(spawn.getX() + 0.5, spawn.getZ() + 0.5);
        border.setSize(WAITING_BORDER_SIZE);

        LinkedUp.getTeamManager().reset();
        if (LinkedUp.getChainManager() != null) {
            LinkedUp.getChainManager().clear();
        }
        if (LinkedUp.getReviveManager() != null) {
            LinkedUp.getReviveManager().clear();
        }
        if (LinkedUp.getPlaceholderManager() != null) {
            LinkedUp.getPlaceholderManager().clear();
        }

        data.winningTeamId = -1;
        data.hasTriggeredWin = false;
        data.firstTeamInDimension.clear();
        data.eliminatedPlayers.clear();

        GameRules rules = overworld.getGameRules();
        rules.set(GameRules.IMMEDIATE_RESPAWN, data.doImmediateRespawnBefore, server);

        LinkedUp.LOGGER.info("Entered WAITING state - border set to {}", WAITING_BORDER_SIZE);
    }

    private void enterGrace() {
        ServerLevel overworld = server.overworld();

        WorldBorder border = overworld.getWorldBorder();
        var spawn = overworld.getRespawnData().pos();
        border.setCenter(spawn.getX() + 0.5, spawn.getZ() + 0.5);
        border.setSize(WAITING_BORDER_SIZE);
        border.lerpSizeBetween(WAITING_BORDER_SIZE, GAME_BORDER_SIZE, BORDER_GROWTH_TICKS, overworld.getGameTime());

        data.graceTicksRemaining = GRACE_PERIOD_TICKS;
        data.hasTriggeredWin = false;
        data.firstTeamInDimension.clear();
        data.eliminatedPlayers.clear();

        GameRules rules = overworld.getGameRules();
        data.keepInventoryBefore = rules.get(GameRules.KEEP_INVENTORY);
        rules.set(GameRules.KEEP_INVENTORY, true, server);

        data.doImmediateRespawnBefore = rules.get(GameRules.IMMEDIATE_RESPAWN);
        rules.set(GameRules.IMMEDIATE_RESPAWN, true, server);

        LinkedUp.getTeamManager().lockTeams();

        LinkedUp.getChainManager().initializeChains(LinkedUp.getTeamManager().getAllTeams());

        LinkedUp.LOGGER.info("Entered GRACE state - {}s invulnerability period", GRACE_PERIOD_TICKS / 20);
        syncGraceTimer();
    }

    private void enterRunning() {
        ServerLevel overworld = server.overworld();

        GameRules rules = overworld.getGameRules();
        rules.set(GameRules.KEEP_INVENTORY, data.keepInventoryBefore, server);

        LinkedUp.LOGGER.info("Entered RUNNING state - PVP enabled, revive system active");
    }

    private void enterEnded() {
        LinkedUp.LOGGER.info("Entered ENDED state - game over");
        data.hasTriggeredWin = true;

        if (LinkedUp.getGameEventManager() != null) {
            LinkedUp.getGameEventManager().onGameEnd(server);
        }

        Team winningTeam = LinkedUp.getTeamManager().getTeam(data.winningTeamId);
        if (winningTeam != null && winningTeam.isFull()) {
            String player1Name = getPlayerName(winningTeam.getPlayer1());
            String player2Name = getPlayerName(winningTeam.getPlayer2());

            NetworkHandler.sendToAllClients(new GameEndS2CPacket(
                    data.winningTeamId,
                    winningTeam.getPlayer1(),
                    winningTeam.getPlayer2(),
                    player1Name,
                    player2Name
            ));

            Component winnerMessage = Component.literal("Victory").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            Component teamMessage = Component.literal(player1Name + " & " + player2Name + " defeated the Ender Dragon!")
                    .withStyle(ChatFormatting.YELLOW);

            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ToastUtil.sendToast(player, winnerMessage);
                server.execute(() -> {
                    try {
                        Thread.sleep(2000);
                        ToastUtil.sendToast(server.getPlayerList().getPlayers(), teamMessage);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });

                player.level().playSound(
                        null,
                        player.blockPosition(),
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundSource.PLAYERS,
                        1.0f,
                        1.0f
                );
            }
        }

        data.graceTicksRemaining = 200;
    }

    private void transitionToRunning() {
        transitionTo(GameState.RUNNING);

        NetworkHandler.sendToAllClients(new BigMessageS2CPacket(
                "GRACE PERIOD OVER",
                "PvP is now enabled!",
                80,
                0xFF5555
        ));

        if (LinkedUp.getGameEventManager() != null) {
            LinkedUp.getGameEventManager().onGameStart(server, server.overworld().getGameTime());
        }
    }

    private String getPlayerName(java.util.UUID playerId) {
        if (playerId == null) return "Unknown";
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            return player.getName().getString();
        }
        return "Player";
    }

    private void enforceWaitingBorder() {
        ServerLevel overworld = server.overworld();
        WorldBorder border = overworld.getWorldBorder();

        if (border.getSize() != WAITING_BORDER_SIZE) {
            var spawn = overworld.getRespawnData().pos();
            border.setCenter(spawn.getX() + 0.5, spawn.getZ() + 0.5);
            border.setSize(WAITING_BORDER_SIZE);
        }
    }

    private void syncToAllClients() {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            NetworkHandler.sendToClient(player, new GameStateS2CPacket(data.currentState));
        }
    }

    private void syncGraceTimer() {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            NetworkHandler.sendToClient(player, new GraceTimerS2CPacket(data.graceTicksRemaining));
        }
    }

    public void syncToPlayer(ServerPlayer player) {
        NetworkHandler.sendToClient(player, new GameStateS2CPacket(data.currentState));
        if (data.currentState == GameState.GRACE) {
            NetworkHandler.sendToClient(player, new GraceTimerS2CPacket(data.graceTicksRemaining));
        }
    }

    public GameState getCurrentState() {
        return data.currentState;
    }

    public int getGraceTicksRemaining() {
        return data.graceTicksRemaining;
    }

    public boolean isInGracePeriod() {
        return data.currentState == GameState.GRACE;
    }

    public boolean isPvpEnabled() {
        return data.currentState == GameState.RUNNING;
    }

    public boolean canStartGame() {
        return data.currentState == GameState.WAITING && LinkedUp.getTeamManager().canStartGame();
    }

    public void setWinningTeam(int teamId) {
        data.winningTeamId = teamId;
        data.setDirty();
    }

    public int getWinningTeamId() {
        return data.winningTeamId;
    }

    public boolean hasTriggeredWin() {
        return data.hasTriggeredWin;
    }

    public boolean tryTriggerWin() {
        if (data.hasTriggeredWin) return false;
        data.hasTriggeredWin = true;
        data.setDirty();
        return true;
    }

    public boolean tryMarkFirstTeamInDimension(String dimensionKey, int teamId) {
        if (dimensionKey == null || dimensionKey.isBlank()) return false;
        if (teamId < 0) return false;
        if (data.firstTeamInDimension.containsKey(dimensionKey)) return false;
        data.firstTeamInDimension.put(dimensionKey, teamId);
        data.setDirty();
        return true;
    }

    public boolean isPlayerEliminated(UUID playerId) {
        return playerId != null && data.eliminatedPlayers.contains(playerId);
    }

    public void markPlayerEliminated(UUID playerId) {
        if (playerId == null) return;
        if (data.eliminatedPlayers.add(playerId)) {
            data.setDirty();
        }
    }

    public void restartGame() {
        transitionTo(GameState.WAITING);
        data.hasTriggeredWin = false;
        data.winningTeamId = -1;
        data.eliminatedPlayers.clear();
        data.firstTeamInDimension.clear();
        data.setDirty();
    }

    public void forceEndGame() {
        data.hasTriggeredWin = true;
        data.setDirty();
        transitionTo(GameState.ENDED);
    }

    public boolean togglePvp() {
        data.pvpEnabled = !data.pvpEnabled;
        data.setDirty();
        return data.pvpEnabled;
    }
}
