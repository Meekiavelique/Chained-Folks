package com.linkedup.client;

import com.linkedup.game.GameState;
import com.linkedup.game.Team;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClientGameState {
    private GameState currentState = GameState.WAITING;
    private GameState previousState = GameState.WAITING;
    private int graceTicksRemaining = 0;
    private int graceSecondsLast = -1;
    private long graceSecondsAnimStartGameTime = -1L;
    private int graceSecondsAnimFrom = -1;
    private int graceSecondsAnimTo = -1;
    private Map<Integer, Team> teams = new HashMap<>();
    private Map<UUID, Integer> playerToTeam = new HashMap<>();
    private boolean teamsLocked = false;
    private Map<UUID, UUID> chainPairs = new HashMap<>();
    private Map<UUID, BlockPos> placeholderCenters = new HashMap<>();
    @Nullable
    private UUID currentDownedPlayer = null;
    @Nullable
    private UUID currentReviver = null;
    private float reviveProgress = 0.0f;
    private int winningTeamId = -1;
    @Nullable
    private String winner1Name = null;
    @Nullable
    private String winner2Name = null;
    private int matchStartCountdownTicks = 0;
    private int hudPopTicks = 0;
    private long downedStartGameTime = -1L;
    private String activeEventName = "";
    private int activeEventTicksRemaining = 0;
    private int respawnCountdownTicks = 0;

    public GameState getGameState() {
        return currentState;
    }

    public void setGameState(GameState state) {
        this.previousState = this.currentState;
        this.currentState = state;

        if (previousState == GameState.WAITING && state == GameState.GRACE) {
            this.matchStartCountdownTicks = 80;
            this.hudPopTicks = 18;
        }

        if (previousState == GameState.GRACE && state == GameState.RUNNING) {
            this.hudPopTicks = 18;
        }
    }

    public void setGraceTimer(int ticks) {
        this.graceTicksRemaining = ticks;
        int seconds = ticks / 20;
        if (seconds != graceSecondsLast) {
            graceSecondsAnimFrom = graceSecondsLast < 0 ? seconds : graceSecondsLast;
            graceSecondsAnimTo = seconds;
            graceSecondsLast = seconds;
            graceSecondsAnimStartGameTime = Minecraft.getInstance().level != null
                    ? Minecraft.getInstance().level.getGameTime()
                    : -1L;
        }
    }

    public int getGraceTicksRemaining() {
        return graceTicksRemaining;
    }

    public int getGraceSecondsRemaining() {
        return graceTicksRemaining / 20;
    }

    public int getGraceSecondsAnimFrom() {
        return graceSecondsAnimFrom;
    }

    public int getGraceSecondsAnimTo() {
        return graceSecondsAnimTo;
    }

    public long getGraceSecondsAnimStartGameTime() {
        return graceSecondsAnimStartGameTime;
    }

    public void updateTeams(Map<Integer, Team> teams, Map<UUID, Integer> playerToTeam, boolean locked) {
        this.teams = new HashMap<>(teams);
        this.playerToTeam = new HashMap<>(playerToTeam);
        this.teamsLocked = locked;
    }

    public Map<Integer, Team> getTeams() {
        return teams;
    }

    public Map<UUID, Integer> getPlayerToTeam() {
        return playerToTeam;
    }

    public boolean areTeamsLocked() {
        return teamsLocked;
    }

    public Map<UUID, UUID> getChainPairs() {
        return chainPairs;
    }

    public void setChainPairs(Map<UUID, UUID> pairs) {
        this.chainPairs = new HashMap<>(pairs);
    }

    public void clearChains() {
        this.chainPairs = new HashMap<>();
    }

    public void setPlaceholderCenters(Map<UUID, BlockPos> centers) {
        this.placeholderCenters = new HashMap<>(centers);
    }

    @Nullable
    public BlockPos getPlaceholderCenter(UUID ownerId) {
        return placeholderCenters.get(ownerId);
    }

    public boolean canOpenTeamMenu() {
        return currentState == GameState.WAITING && !teamsLocked;
    }

    public boolean isInGracePeriod() {
        return currentState == GameState.GRACE;
    }

    public boolean isGameRunning() {
        return currentState == GameState.RUNNING || currentState == GameState.GRACE;
    }

    public void setReviveStatus(UUID downedPlayer, UUID reviver, float progress) {
        this.currentDownedPlayer = downedPlayer;
        this.currentReviver = reviver;
        this.reviveProgress = progress;
    }

    public void clearReviveStatus() {
        this.currentDownedPlayer = null;
        this.currentReviver = null;
        this.reviveProgress = 0.0f;
    }

    @Nullable
    public UUID getCurrentDownedPlayer() {
        return currentDownedPlayer;
    }

    @Nullable
    public UUID getCurrentReviver() {
        return currentReviver;
    }

    public float getReviveProgress() {
        return reviveProgress;
    }

    public boolean hasActiveRevive() {
        return currentDownedPlayer != null && reviveProgress > 0.0f;
    }

    public void setGameEndInfo(int winningTeamId, String winner1Name, String winner2Name) {
        this.winningTeamId = winningTeamId;
        this.winner1Name = winner1Name;
        this.winner2Name = winner2Name;
    }

    public void clearGameEndInfo() {
        this.winningTeamId = -1;
        this.winner1Name = null;
        this.winner2Name = null;
    }

    public int getWinningTeamId() {
        return winningTeamId;
    }

    @Nullable
    public String getWinner1Name() {
        return winner1Name;
    }

    @Nullable
    public String getWinner2Name() {
        return winner2Name;
    }

    public boolean hasWinner() {
        return winningTeamId >= 0;
    }

    public void clientTick() {
        if (matchStartCountdownTicks > 0) {
            matchStartCountdownTicks--;
        }
        if (hudPopTicks > 0) {
            hudPopTicks--;
        }
        if (activeEventTicksRemaining > 0) {
            activeEventTicksRemaining--;
            if (activeEventTicksRemaining < 0) activeEventTicksRemaining = 0;
        }
        if (respawnCountdownTicks > 0) {
            respawnCountdownTicks--;
            if (respawnCountdownTicks < 0) respawnCountdownTicks = 0;
        }
    }

    public int getMatchStartCountdownTicks() {
        return matchStartCountdownTicks;
    }

    public int getHudPopTicks() {
        return hudPopTicks;
    }

    public long getDownedStartGameTime() {
        return downedStartGameTime;
    }

    public void setDownedStartGameTime(long downedStartGameTime) {
        this.downedStartGameTime = downedStartGameTime;
    }

    public void setActiveEvent(String name, int ticksRemaining) {
        this.activeEventName = name == null ? "" : name;
        this.activeEventTicksRemaining = Math.max(0, ticksRemaining);
    }

    public boolean hasActiveEvent() {
        return activeEventName != null && !activeEventName.isEmpty() && activeEventTicksRemaining > 0;
    }

    public String getActiveEventName() {
        return activeEventName;
    }

    public int getActiveEventTicksRemaining() {
        return activeEventTicksRemaining;
    }

    public void clearActiveEvent() {
        this.activeEventName = "";
        this.activeEventTicksRemaining = 0;
    }

    public int getRespawnCountdownTicks() {
        return respawnCountdownTicks;
    }

    public void setRespawnCountdownTicks(int ticksRemaining) {
        this.respawnCountdownTicks = Math.max(0, ticksRemaining);
    }
}
