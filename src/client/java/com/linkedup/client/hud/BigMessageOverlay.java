package com.linkedup.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public class BigMessageOverlay {

    private static String currentMessage = "";
    private static String currentSubtitle = "";
    private static long messageStartTime = -1;
    private static long messageDuration = 60;
    private static int messageColor = 0xFFFFFF;

    public static void showMessage(String message, String subtitle, int durationTicks, int color) {
        currentMessage = message;
        currentSubtitle = subtitle;
        messageDuration = durationTicks;
        messageColor = color;
        messageStartTime = Minecraft.getInstance().level != null ?
                Minecraft.getInstance().level.getGameTime() : System.currentTimeMillis() / 50;
    }

    public static void showMessage(String message, String subtitle, int durationTicks) {
        showMessage(message, subtitle, durationTicks, 0xFFFFFF);
    }

    public static void clear() {
        messageStartTime = -1;
        currentMessage = "";
        currentSubtitle = "";
    }

    public static void render(GuiGraphics graphics) {
        if (messageStartTime < 0 || currentMessage.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        long currentTime = mc.level.getGameTime();
        long elapsed = currentTime - messageStartTime;

        if (elapsed > messageDuration) {
            clear();
            return;
        }

        Font font = mc.font;
        int centerX = graphics.guiWidth() / 2;
        int centerY = graphics.guiHeight() / 2;

        float progress = elapsed / (float) messageDuration;
        float alpha;

        if (progress < 0.1f) {
            alpha = progress / 0.1f;
        } else if (progress > 0.9f) {
            alpha = (1.0f - progress) / 0.1f;
        } else {
            alpha = 1.0f;
        }

        float scale = 3.0f + Mth.sin(elapsed * 0.1f) * 0.2f;

        int a = (int) (alpha * 255);

        int overlayAlpha = (int) (alpha * 150);
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), overlayAlpha << 24);

        var pose = graphics.pose();
        pose.pushMatrix();

        pose.translate(centerX, centerY - 20);
        pose.scale(scale, scale);

        int messageWidth = font.width(currentMessage);
        int messageX = -(int) (messageWidth / 2);

        graphics.drawString(font, currentMessage, messageX + 2, 2, (a << 24) | 0x000000, false);
        graphics.drawString(font, currentMessage, messageX, 0, (a << 24) | messageColor, false);

        pose.popMatrix();

        if (!currentSubtitle.isEmpty()) {
            pose.pushMatrix();
            pose.translate(centerX, centerY + 30);
            float subtitleScale = 1.5f;
            pose.scale(subtitleScale, subtitleScale);

            int subtitleWidth = font.width(currentSubtitle);
            int subtitleX = -(int) (subtitleWidth / 2);

            graphics.drawString(font, currentSubtitle, subtitleX + 1, 1, (a << 24) | 0x000000, false);
            graphics.drawString(font, currentSubtitle, subtitleX, 0, (a << 24) | 0xAAAAAA, false);

            pose.popMatrix();
        }
    }
}
