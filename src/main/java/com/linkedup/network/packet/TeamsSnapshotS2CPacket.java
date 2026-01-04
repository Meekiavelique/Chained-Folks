package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import com.linkedup.game.Team;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public record TeamsSnapshotS2CPacket(
        Map<Integer, Team> teams,
        Map<UUID, Integer> playerToTeam,
        boolean locked
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<TeamsSnapshotS2CPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "teams_snapshot"));

    public static final StreamCodec<ByteBuf, TeamsSnapshotS2CPacket> CODEC = new StreamCodec<>() {
        @Override
        public TeamsSnapshotS2CPacket decode(ByteBuf buf) {

            int teamCount = ByteBufCodecs.VAR_INT.decode(buf);
            Map<Integer, Team> teams = new HashMap<>();
            for (int i = 0; i < teamCount; i++) {
                int teamId = ByteBufCodecs.VAR_INT.decode(buf);
                UUID player1 = buf.readBoolean() ? UUIDUtil.STREAM_CODEC.decode(buf) : null;
                UUID player2 = buf.readBoolean() ? UUIDUtil.STREAM_CODEC.decode(buf) : null;

                Team team = new Team(teamId);
                if (player1 != null) team.addPlayer(player1);
                if (player2 != null) team.addPlayer(player2);
                teams.put(teamId, team);
            }


            int playerCount = ByteBufCodecs.VAR_INT.decode(buf);
            Map<UUID, Integer> playerToTeam = new HashMap<>();
            for (int i = 0; i < playerCount; i++) {
                UUID playerId = UUIDUtil.STREAM_CODEC.decode(buf);
                int teamId = ByteBufCodecs.VAR_INT.decode(buf);
                playerToTeam.put(playerId, teamId);
            }

            boolean locked = buf.readBoolean();

            return new TeamsSnapshotS2CPacket(teams, playerToTeam, locked);
        }

        @Override
        public void encode(ByteBuf buf, TeamsSnapshotS2CPacket packet) {

            ByteBufCodecs.VAR_INT.encode(buf, packet.teams.size());
            for (Map.Entry<Integer, Team> entry : packet.teams.entrySet()) {
                Team team = entry.getValue();
                ByteBufCodecs.VAR_INT.encode(buf, team.getId());


                buf.writeBoolean(team.getPlayer1() != null);
                if (team.getPlayer1() != null) {
                    UUIDUtil.STREAM_CODEC.encode(buf, team.getPlayer1());
                }


                buf.writeBoolean(team.getPlayer2() != null);
                if (team.getPlayer2() != null) {
                    UUIDUtil.STREAM_CODEC.encode(buf, team.getPlayer2());
                }
            }


            ByteBufCodecs.VAR_INT.encode(buf, packet.playerToTeam.size());
            for (Map.Entry<UUID, Integer> entry : packet.playerToTeam.entrySet()) {
                UUIDUtil.STREAM_CODEC.encode(buf, entry.getKey());
                ByteBufCodecs.VAR_INT.encode(buf, entry.getValue());
            }

            buf.writeBoolean(packet.locked);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
