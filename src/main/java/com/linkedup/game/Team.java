package com.linkedup.game;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;


public class Team {
    private final int id;
    @Nullable
    private UUID player1;
    @Nullable
    private UUID player2;

    public Team(int id) {
        this.id = id;
        this.player1 = null;
        this.player2 = null;
    }

    public static Team fromNbt(CompoundTag nbt) {
        Team team = new Team(nbt.getIntOr("Id", 0));
        team.player1 = nbt.read("Player1", UUIDUtil.CODEC).orElse(null);
        team.player2 = nbt.read("Player2", UUIDUtil.CODEC).orElse(null);
        return team;
    }

    public boolean isEmpty() {
        return player1 == null && player2 == null;
    }

    public boolean isFull() {
        return player1 != null && player2 != null;
    }

    public boolean hasPlayer(UUID playerId) {
        return playerId.equals(player1) || playerId.equals(player2);
    }

    public boolean addPlayer(UUID playerId) {
        if (isFull()) return false;
        if (hasPlayer(playerId)) return false;

        if (player1 == null) {
            player1 = playerId;
            return true;
        } else if (player2 == null) {
            player2 = playerId;
            return true;
        }

        return false;
    }

    public boolean removePlayer(UUID playerId) {
        if (playerId.equals(player1)) {
            player1 = null;
            return true;
        } else if (playerId.equals(player2)) {
            player2 = null;
            return true;
        }
        return false;
    }

    @Nullable
    public UUID getPartner(UUID playerId) {
        if (playerId.equals(player1)) return player2;
        if (playerId.equals(player2)) return player1;
        return null;
    }

    public int getId() {
        return id;
    }

    @Nullable
    public UUID getPlayer1() {
        return player1;
    }

    @Nullable
    public UUID getPlayer2() {
        return player2;
    }

    public CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("Id", id);
        nbt.storeNullable("Player1", UUIDUtil.CODEC, player1);
        nbt.storeNullable("Player2", UUIDUtil.CODEC, player2);
        return nbt;
    }

    public void clear() {
        player1 = null;
        player2 = null;
    }
}
