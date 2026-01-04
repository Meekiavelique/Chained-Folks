package com.linkedup.client.gui;

import com.linkedup.client.LinkedUpClient;
import com.linkedup.game.Team;
import com.linkedup.network.packet.JoinTeamC2SPacket;
import com.linkedup.network.packet.StartGameC2SPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeamSelectScreen extends Screen {

    private final Map<Integer, Button> teamButtons = new HashMap<>();
    private Button startButton;

    public TeamSelectScreen() {
        super(Component.literal("Team Selection"));
    }

    @Override
    protected void init() {
        this.teamButtons.clear();
        Map<Integer, Team> teams = LinkedUpClient.getClientGameState().getTeams();

        int buttonWidth = 200;
        int buttonHeight = 20;
        int padding = 4;

        int totalHeight = (teams.size() * (buttonHeight + padding));
        int startY = (this.height - totalHeight) / 2 - 20;
        int centerX = this.width / 2 - (buttonWidth / 2);

        int index = 0;
        for (Map.Entry<Integer, Team> entry : teams.entrySet()) {
            int teamId = entry.getKey();

            Button btn = Button.builder(Component.literal("Loading..."), button -> {
                        ClientPlayNetworking.send(new JoinTeamC2SPacket(teamId));
                    })
                    .bounds(centerX, startY + (index * (buttonHeight + padding)), buttonWidth, buttonHeight)
                    .build();

            this.addRenderableWidget(btn);
            this.teamButtons.put(teamId, btn);
            index++;
        }

        this.startButton = Button.builder(Component.literal("Start Game"), button -> {
                    ClientPlayNetworking.send(new StartGameC2SPacket());
                    this.onClose();
                })
                .bounds(this.width / 2 - 50, this.height - 40, 100, 20)
                .build();

        if (hasOpPermission()) {
            this.addRenderableWidget(startButton);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0xAA000000);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);

        updateButtonStates();

        super.render(graphics, mouseX, mouseY, delta);
    }

    private void updateButtonStates() {
        Map<Integer, Team> teams = LinkedUpClient.getClientGameState().getTeams();
        UUID localId = minecraft.player.getUUID();
        boolean allReady = true;

        for (Map.Entry<Integer, Button> entry : teamButtons.entrySet()) {
            int id = entry.getKey();
            Button button = entry.getValue();
            Team team = teams.get(id);

            if (team == null) continue;

            StringBuilder label = new StringBuilder("Team " + (id + 1) + ": ");

            if (team.isEmpty()) {
                label.append(ChatFormatting.GRAY).append("(Empty)");
            } else {
                label.append(ChatFormatting.YELLOW).append(getPlayerName(team.getPlayer1()));
                if (team.getPlayer2() != null) {
                    label.append(", ").append(getPlayerName(team.getPlayer2()));
                }
            }

            boolean isMyTeam = team.hasPlayer(localId);

            if (isMyTeam) {
                button.setMessage(Component.literal(label.toString()).withStyle(ChatFormatting.GREEN));
                button.active = false;
            } else if (team.isFull()) {
                button.setMessage(Component.literal("Team " + (id + 1) + " (Full)").withStyle(ChatFormatting.RED));
                button.active = false;
            } else {
                button.setMessage(Component.literal(label.toString()).withStyle(ChatFormatting.WHITE));
                button.active = true;
            }

            if (!team.isFull()) allReady = false;
        }

        if (startButton != null && hasOpPermission()) {
            startButton.active = allReady;
            startButton.setMessage(allReady ?
                    Component.literal("Start Game").withStyle(ChatFormatting.GREEN) :
                    Component.literal("Waiting for teams...").withStyle(ChatFormatting.GRAY));
        }
    }

    private boolean hasOpPermission() {
        return minecraft != null && minecraft.player != null &&
                minecraft.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    private String getPlayerName(UUID uuid) {
        if (uuid == null) return "";
        if (minecraft.getConnection() != null) {
            PlayerInfo info = minecraft.getConnection().getPlayerInfo(uuid);
            if (info != null) return info.getProfile().name();
        }
        return "Unknown";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
