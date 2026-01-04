package com.linkedup.event;

import com.linkedup.LinkedUp;
import com.linkedup.game.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class SwapPartnersEvent extends GameEvent {

    public SwapPartnersEvent() {
        super(
                "Swap",
                "SWAP",
                "Positions swapped!",
                200,
                0xFF55FF,
                1
        );
    }

    @Override
    public void onStart(MinecraftServer server) {
        if (LinkedUp.getTeamManager() == null || LinkedUp.getReviveManager() == null) return;

        for (Team team : LinkedUp.getTeamManager().getAllTeams()) {
            if (team == null || !team.isFull()) continue;

            ServerPlayer a = server.getPlayerList().getPlayer(team.getPlayer1());
            ServerPlayer b = server.getPlayerList().getPlayer(team.getPlayer2());
            if (a == null || b == null) continue;
            if (a.level() != b.level()) continue;

            if (LinkedUp.getReviveManager().isPlayerDowned(a.getUUID()) || LinkedUp.getReviveManager().isPlayerDowned(b.getUUID()))
                continue;
            if (LinkedUp.getReviveManager().isPlayerRespawning(a.getUUID()) || LinkedUp.getReviveManager().isPlayerRespawning(b.getUUID()))
                continue;

            ServerLevel level = a.level();

            Vec3 posA = a.position();
            Vec3 posB = b.position();
            float yawA = a.getYRot();
            float pitchA = a.getXRot();
            float yawB = b.getYRot();
            float pitchB = b.getXRot();

            a.stopRiding();
            b.stopRiding();

            a.teleportTo(level, posB.x, posB.y, posB.z, java.util.Set.of(), yawA, pitchA, false);
            b.teleportTo(level, posA.x, posA.y, posA.z, java.util.Set.of(), yawB, pitchB, false);

            level.playSound(null, a.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.2f);
            level.playSound(null, b.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.2f);
        }
    }

    @Override
    public void onTick(MinecraftServer server) {

    }

    @Override
    public void onEnd(MinecraftServer server) {

    }
}
