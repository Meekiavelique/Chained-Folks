package com.linkedup.game;

import com.linkedup.LinkedUp;
import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.TeamsSnapshotS2CPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;


public class TeamManager {
    private static final int MAX_TEAMS = 12;

    private final Map<Integer, Team> teams = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> playerToTeam = new ConcurrentHashMap<>();
    private boolean teamsLocked = false;

    public TeamManager() {

    }


    public int calculateRequiredTeams(int playerCount) {
        return Math.min((playerCount + 1) / 2, MAX_TEAMS);
    }


    public void updateTeamSlots(int onlinePlayerCount) {
        if (teamsLocked) return;

        int requiredTeams = calculateRequiredTeams(onlinePlayerCount);


        for (int i = 0; i < requiredTeams; i++) {
            teams.putIfAbsent(i, new Team(i));
        }


        List<Integer> teamsToRemove = new ArrayList<>();
        for (int i = requiredTeams; i < MAX_TEAMS; i++) {
            Team team = teams.get(i);
            if (team != null && team.isEmpty()) {
                teamsToRemove.add(i);
            }
        }
        teamsToRemove.forEach(teams::remove);
    }


    public boolean joinTeam(UUID playerId, int teamId) {
        if (teamsLocked) return false;
        if (teamId < 0 || teamId >= MAX_TEAMS) return false;

        Team targetTeam = teams.get(teamId);
        if (targetTeam == null) return false;
        if (targetTeam.isFull()) return false;


        leaveTeam(playerId);


        if (targetTeam.addPlayer(playerId)) {
            playerToTeam.put(playerId, teamId);
            syncToAllClients();
            return true;
        }

        return false;
    }


    public boolean leaveTeam(UUID playerId) {
        if (teamsLocked) return false;

        Integer currentTeamId = playerToTeam.remove(playerId);
        if (currentTeamId != null) {
            Team team = teams.get(currentTeamId);
            if (team != null) {
                team.removePlayer(playerId);
                syncToAllClients();
                return true;
            }
        }

        return false;
    }


    public boolean canStartGame() {
        if (teamsLocked) return false;

        int totalPlayers = playerToTeam.size();
        if (totalPlayers == 0 || totalPlayers % 2 != 0) {
            return false;
        }


        for (Team team : teams.values()) {
            if (!team.isEmpty() && !team.isFull()) {
                return false;
            }
        }

        return true;
    }


    public void lockTeams() {
        teamsLocked = true;
        LinkedUp.LOGGER.info("Teams locked for game start");
    }


    public void reset() {
        teams.clear();
        playerToTeam.clear();
        teamsLocked = false;
        LinkedUp.LOGGER.info("Teams reset");
    }


    @Nullable
    public Team getPlayerTeam(UUID playerId) {
        Integer teamId = playerToTeam.get(playerId);
        return teamId != null ? teams.get(teamId) : null;
    }


    @Nullable
    public UUID getPartner(UUID playerId) {
        Team team = getPlayerTeam(playerId);
        return team != null ? team.getPartner(playerId) : null;
    }


    public Collection<Team> getAllTeams() {
        return teams.values();
    }


    @Nullable
    public Team getTeam(int teamId) {
        return teams.get(teamId);
    }


    public boolean areTeamsLocked() {
        return teamsLocked;
    }


    public void syncToAllClients() {
        if (LinkedUp.getServer() == null) return;

        for (ServerPlayer player : LinkedUp.getServer().getPlayerList().getPlayers()) {
            syncToPlayer(player);
        }
    }


    public void syncToPlayer(ServerPlayer player) {
        NetworkHandler.sendToClient(player, new TeamsSnapshotS2CPacket(
                teams,
                playerToTeam,
                teamsLocked
        ));
    }


    public CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();

        ListTag teamsList = new ListTag();
        for (Team team : teams.values()) {
            teamsList.add(team.toNbt());
        }
        nbt.put("Teams", teamsList);
        nbt.putBoolean("Locked", teamsLocked);

        return nbt;
    }


    public void fromNbt(CompoundTag nbt) {
        teams.clear();
        playerToTeam.clear();

        ListTag teamsList = nbt.getListOrEmpty("Teams");
        for (int i = 0; i < teamsList.size(); i++) {
            CompoundTag teamTag = teamsList.getCompound(i).orElse(null);
            if (teamTag == null) continue;

            Team team = Team.fromNbt(teamTag);
            teams.put(team.getId(), team);


            if (team.getPlayer1() != null) {
                playerToTeam.put(team.getPlayer1(), team.getId());
            }
            if (team.getPlayer2() != null) {
                playerToTeam.put(team.getPlayer2(), team.getId());
            }
        }

        teamsLocked = nbt.getBooleanOr("Locked", false);
    }
}
