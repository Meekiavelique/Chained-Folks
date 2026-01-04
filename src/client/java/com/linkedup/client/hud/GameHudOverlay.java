package com.linkedup.client.hud;

import com.linkedup.client.ClientGameState;
import com.linkedup.client.LinkedUpClient;
import com.linkedup.game.GameState;
import com.linkedup.game.Team;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;

import java.util.Map;
import java.util.UUID;

public class GameHudOverlay {

    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_GOLD = 0xFFFFAA00;
    private static final int COLOR_RED = 0xFFFF5555;
    private static final int COLOR_GREEN = 0xFF55FF55;
    private static final int COLOR_GRAY = 0xFFAAAAAA;

    public static void render(GuiGraphics graphics, DeltaTracker tickCounter) {
        ClientGameState gameState = LinkedUpClient.getClientGameState();
        GameState state = gameState.getGameState();
        Minecraft mc = Minecraft.getInstance();

        if (mc.options.hideGui) return;

        switch (state) {
            case WAITING -> renderWaitingText(graphics);
            case GRACE -> {
                renderBorderSize(graphics);
                renderGraceTimer(graphics);
                renderCountdown(graphics);
            }
            case RUNNING -> {
                renderBorderSize(graphics);
                renderScaledInGameHud(graphics);
                renderActiveEventStatus(graphics);
            }
            case ENDED -> renderEndGame(graphics);
        }

        renderRespawnCountdown(graphics);
        renderDownedEffects(graphics);

        if (gameState.hasActiveRevive()) {
            renderReviveProgress(graphics);
        }

        BigMessageOverlay.render(graphics);
        ToastOverlay.render(graphics);
    }

    private static void renderActiveEventStatus(GuiGraphics graphics) {
        ClientGameState gameState = LinkedUpClient.getClientGameState();
        if (!gameState.hasActiveEvent()) return;

        Font font = Minecraft.getInstance().font;
        int ticks = gameState.getActiveEventTicksRemaining();
        int seconds = Math.max(0, ticks / 20);
        String timeText = String.format("%d:%02d", seconds / 60, seconds % 60);

        String text = "EVENT: " + gameState.getActiveEventName() + " (" + timeText + ")";
        int x = graphics.guiWidth() / 2;
        int y = 36;

        int padX = 8;
        int padY = 4;
        int w = font.width(text) + padX * 2;
        int h = font.lineHeight + padY * 2;
        int left = x - w / 2;
        int top = y;

        graphics.fill(left, top, left + w, top + h, 0xAA000000);
        drawCenteredString(graphics, font, text, x, top + padY, COLOR_GOLD);
    }

    private static void renderRespawnCountdown(GuiGraphics graphics) {
        ClientGameState gameState = LinkedUpClient.getClientGameState();
        int ticks = gameState.getRespawnCountdownTicks();
        if (ticks <= 0) return;

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        int seconds = Mth.ceil(ticks / 20.0f);
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        graphics.fill(0, 0, w, h, 0x66000000);

        String label = "RESPAWNING IN";
        String number = String.valueOf(seconds);

        drawCenteredString(graphics, font, label, w / 2, h / 2 - 45, COLOR_GRAY);

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(w / 2.0f, (h / 2.0f) - 10.0f);
        pose.scale(4.0f, 4.0f);
        drawCenteredString(graphics, font, number, 0, 0, COLOR_RED);
        pose.popMatrix();
    }

    private static void renderWaitingText(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        String text = "Waiting for players...";
        String subText = "[ Press TAB to select Team ]";

        float time = (System.currentTimeMillis() % 2000) / 2000.0f;
        int alpha = (int) (150 + 105 * Mth.sin(time * Mth.TWO_PI));
        int color = (alpha << 24) | 0xFFFFFF;

        drawCenteredString(graphics, font, text, width / 2, height / 2 - 50, color);
        drawCenteredString(graphics, font, subText, width / 2, height / 2 - 40, COLOR_GOLD);
    }

    private static void renderGraceTimer(GuiGraphics graphics) {
        Font font = Minecraft.getInstance().font;
        int seconds = LinkedUpClient.getClientGameState().getGraceSecondsRemaining();
        int centerX = graphics.guiWidth() / 2;
        int y = 15;

        String timeText = String.format("%d:%02d", seconds / 60, seconds % 60);

        int color = seconds < 30 ? COLOR_RED : COLOR_GREEN;

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX, y);
        pose.scale(1.5f, 1.5f);
        drawCenteredString(graphics, font, timeText, 0, 0, color);
        pose.popMatrix();

        drawCenteredString(graphics, font, "GRACE PERIOD", centerX, y + 14, COLOR_GRAY);
    }

    private static void renderCountdown(GuiGraphics graphics) {
        ClientGameState gameState = LinkedUpClient.getClientGameState();
        int ticks = gameState.getMatchStartCountdownTicks();
        if (ticks <= 0) return;

        Font font = Minecraft.getInstance().font;
        int centerX = graphics.guiWidth() / 2;
        int centerY = graphics.guiHeight() / 2;

        String text;
        int color;

        if (ticks > 60) {
            text = String.valueOf((ticks / 20));
            color = COLOR_WHITE;
        } else if (ticks > 40) {
            text = "2";
            color = COLOR_GOLD;
        } else if (ticks > 20) {
            text = "1";
            color = COLOR_RED;
        } else {
            text = "GO!";
            color = COLOR_GREEN;
        }

        float scaleProgress = 1.0f - ((ticks % 20) / 20.0f);
        float scale = 2.0f + (scaleProgress * 3.0f);
        int alpha = (int) (255 * (1.0f - scaleProgress * 0.5f));

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX, centerY);
        pose.scale(scale, scale);

        int textWidth = font.width(text);
        graphics.drawString(font, text, -textWidth / 2, -font.lineHeight / 2, (alpha << 24) | (color & 0x00FFFFFF), false);

        pose.popMatrix();
    }

    private static void renderScaledInGameHud(GuiGraphics graphics) {
        ClientGameState gameState = LinkedUpClient.getClientGameState();
        float scale = getInGameHudScale(gameState);
        if (Math.abs(scale - 1.0f) < 1.0e-4f) {
            renderActiveGameHud(graphics);
            return;
        }

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(w / 2.0f, h / 2.0f);
        pose.scale(scale, scale);
        pose.translate(-w / 2.0f, -h / 2.0f);

        renderActiveGameHud(graphics);

        pose.popMatrix();
    }

    private static void renderActiveGameHud(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        ClientGameState gameState = LinkedUpClient.getClientGameState();

        if (mc.player == null) return;

        Map<Integer, Team> teams = gameState.getTeams();
        Integer playerTeamId = gameState.getPlayerToTeam().get(mc.player.getUUID());

        if (playerTeamId == null || !teams.containsKey(playerTeamId)) return;

        Team playerTeam = teams.get(playerTeamId);
        UUID partnerId = playerTeam.getPartner(mc.player.getUUID());

        if (partnerId != null) {
            renderPartnerWidget(graphics, partnerId);
        }

        renderTeamCountWidget(graphics, teams);
    }

    private static void renderBorderSize(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        WorldBorder border = mc.level.getWorldBorder();
        int size = (int) Math.round(border.getSize());

        Font font = mc.font;
        String text = "BORDER: " + size;

        int x = 10;
        int y = 10;

        graphics.fill(x - 4, y - 2, x + font.width(text) + 4, y + font.lineHeight + 2, 0x66000000);
        graphics.drawString(font, text, x, y, COLOR_GRAY, true);
    }

    private static float getInGameHudScale(ClientGameState gameState) {
        int ticks = gameState.getHudPopTicks();
        if (ticks <= 0) return 1.0f;

        float t = 1.0f - (ticks / 18.0f);
        t = Mth.clamp(t, 0.0f, 1.0f);
        float eased = easeOutCubic(t);
        return 1.0f + (0.08f * eased);
    }

    private static float easeOutCubic(float t) {
        float u = 1.0f - Mth.clamp(t, 0.0f, 1.0f);
        return 1.0f - u * u * u;
    }

    private static void renderPartnerWidget(GuiGraphics graphics, UUID partnerId) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(partnerId) : null;

        int x = 10;
        int y = graphics.guiHeight() - 60;

        String name = info != null ? info.getProfile().name() : "Partner";
        boolean isOnline = info != null;
        int nameColor = isOnline ? COLOR_WHITE : COLOR_GRAY;

        String statusText = isOnline ? "Linked" : "Offline";
        int dotColor = isOnline ? COLOR_GREEN : COLOR_RED;

        int textX = x + 45;
        int nameWidth = font.width(name);
        int statusWidth = font.width(statusText);
        int textBlockWidth = Math.max(nameWidth, statusWidth);

        int faceSize = 28;
        int faceLeft = textX + textBlockWidth + 50;
        int faceTop = y + 11;

        faceLeft = Mth.clamp(faceLeft, 2, graphics.guiWidth() - faceSize - 2);
        faceTop = Mth.clamp(faceTop, 2, graphics.guiHeight() - faceSize - 2);

        if (info != null) {
            PlayerFaceRenderer.draw(graphics, info.getSkin(), faceLeft, faceTop, faceSize);
        } else {
            graphics.fill(faceLeft, faceTop, faceLeft + faceSize, faceTop + faceSize, 0xFF444444);
        }

        graphics.drawString(font, name, x + 45, y + 10, nameColor, true);

        graphics.fill(x + 45, y + 21, x + 48, y + 24, dotColor);
        graphics.drawString(font, statusText, x + 51, y + 20, 0xFFDDDDDD, true);
    }

    private static void renderTeamCountWidget(GuiGraphics graphics, Map<Integer, Team> teams) {
        Font font = Minecraft.getInstance().font;
        long activeTeams = teams.values().stream().filter(Team::isFull).count();

        String countText = String.valueOf(activeTeams);
        String label = "TEAMS";

        int x = graphics.guiWidth() - 10;
        int y = 10;

        int countWidth = font.width(countText);

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x - (countWidth * 1.5f), y);
        pose.scale(1.5f, 1.5f);
        graphics.drawString(font, countText, 0, 0, COLOR_GOLD, true);
        pose.popMatrix();

        int labelWidth = font.width(label);
        graphics.drawString(font, label, x - labelWidth, y + 14, COLOR_GRAY, true);
    }

    private static void renderDownedEffects(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        ClientGameState gameState = LinkedUpClient.getClientGameState();

        if (gameState.getRespawnCountdownTicks() > 0) return;

        long start = gameState.getDownedStartGameTime();
        if (start < 0 || mc.level == null) return;

        float ticks = (mc.level.getGameTime() - start) + mc.getDeltaTracker().getGameTimeDeltaTicks();
        float pulse = 0.6f + 0.2f * Mth.sin(ticks * 0.1f);

        renderVignette(graphics, COLOR_RED, (int) (pulse * 100));

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        Font font = mc.font;

        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(w / 2.0f, (h / 2.0f) - 20.0f);
        pose.scale(2.0f, 2.0f);
        drawCenteredString(graphics, font, "DOWNED", 0, 0, COLOR_RED);
        pose.popMatrix();

        drawCenteredString(graphics, font, "Crawl to your partner!", w / 2, h / 2 + 5, COLOR_WHITE);
    }

    private static void renderReviveProgress(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        ClientGameState gameState = LinkedUpClient.getClientGameState();
        if (mc.player == null) return;

        UUID localId = mc.player.getUUID();
        UUID downedId = gameState.getCurrentDownedPlayer();
        UUID reviverId = gameState.getCurrentReviver();

        if (!localId.equals(downedId) && !localId.equals(reviverId)) return;

        float progress = gameState.getReviveProgress();
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        int barWidth = 40;
        int barHeight = 3;
        int x = w / 2 - barWidth / 2;
        int y = h / 2 + 15;

        graphics.fill(x, y, x + barWidth, y + barHeight, 0x88000000);

        int fill = (int) (barWidth * progress);
        if (fill > 0) {
            graphics.fill(x, y, x + fill, y + barHeight, COLOR_GREEN);
        }

        String text = (localId.equals(reviverId)) ? "Reviving..." : "Being Revived...";
        drawCenteredString(graphics, mc.font, text, w / 2, y + 6, COLOR_GRAY);
    }

    private static void renderEndGame(GuiGraphics graphics) {
        ClientGameState gameState = LinkedUpClient.getClientGameState();
        Font font = Minecraft.getInstance().font;
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        graphics.fillGradient(0, h / 3, w, h * 2 / 3, 0xAA000000, 0xAA000000);

        if (gameState.hasWinner()) {
            renderWinningTeamPlayers(graphics, gameState, w, h);

            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(w / 2.0f, (h / 2.0f) - 20.0f);
            pose.scale(3.0f, 3.0f);
            drawCenteredString(graphics, font, "VICTORY", 0, 0, COLOR_GOLD);
            pose.popMatrix();

            String winners = gameState.getWinner1Name() + " & " + gameState.getWinner2Name();
            drawCenteredString(graphics, font, winners, w / 2, h / 2 + 15, COLOR_GREEN);
        } else {
            renderLocalPlayerGameOverDoll(graphics, w, h);

            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(w / 2.0f, (h / 2.0f) - 10.0f);
            pose.scale(2.0f, 2.0f);
            drawCenteredString(graphics, font, "GAME OVER", 0, 0, COLOR_RED);
            pose.popMatrix();
        }
    }

    private static void renderWinningTeamPlayers(GuiGraphics graphics, ClientGameState gameState, int w, int h) {
        Minecraft mc = Minecraft.getInstance();

        Team winningTeam = gameState.getTeams().get(gameState.getWinningTeamId());
        if (winningTeam == null) return;

        UUID p1 = winningTeam.getPlayer1();
        UUID p2 = winningTeam.getPlayer2();
        if (p1 == null && p2 == null) return;

        int centerX = w / 2;
        int overlayBottom = (h * 2) / 3;
        int bottomY = Math.min(h - 10, overlayBottom - 12);
        int size = 32;
        int spacing = (int) (size * 1.8f);

        if (p1 != null) {
            renderPlayerHeadOrFallback(graphics, p1, centerX - spacing, bottomY - size / 2, size);
        }
        if (p2 != null) {
            renderPlayerHeadOrFallback(graphics, p2, centerX + spacing, bottomY - size / 2, size);
        }
    }

    private static void renderLocalPlayerGameOverDoll(GuiGraphics graphics, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int centerX = w / 2;
        int centerY = (h / 2) + 55;
        int size = 48;

        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
        if (info != null) {
            renderPlayerHead(graphics, info, centerX, centerY, size);
        } else {
            graphics.fill(centerX - size / 2, centerY - size / 2, centerX + size / 2, centerY + size / 2, 0xFF444444);
        }
    }

    private static void renderPlayerHeadOrFallback(GuiGraphics graphics, UUID playerId, int centerX, int centerY, int size) {
        Minecraft mc = Minecraft.getInstance();

        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(playerId) : null;
        if (info == null) {
            graphics.fill(centerX - size / 2, centerY - size / 2, centerX + size / 2, centerY + size / 2, 0xFF444444);
            return;
        }

        renderPlayerHead(graphics, info, centerX, centerY, size);
    }

    private static void renderPlayerHead(GuiGraphics graphics, PlayerInfo info, int centerX, int centerY, int size) {
        if (info == null) return;
        int left = centerX - size / 2;
        int top = centerY - size / 2;

        PlayerFaceRenderer.draw(graphics, info.getSkin(), left, top, size);
    }

    private static void drawCenteredString(GuiGraphics graphics, Font font, String text, int x, int y, int color) {
        graphics.drawString(font, text, x - font.width(text) / 2, y, color, true);
    }

    private static void renderVignette(GuiGraphics graphics, int color, int alpha) {
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        graphics.fillGradient(0, 0, w, h / 4, (alpha << 24) | (color & 0xFFFFFF), 0x00000000);
        graphics.fillGradient(0, h * 3 / 4, w, h, 0x00000000, (alpha << 24) | (color & 0xFFFFFF));
    }
}
