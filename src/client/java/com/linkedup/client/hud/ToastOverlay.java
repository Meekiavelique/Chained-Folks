package com.linkedup.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayDeque;
import java.util.Deque;


public final class ToastOverlay {

    private static final int SLIDE_IN_TICKS = 10;
    private static final int SLIDE_OUT_TICKS = 10;
    private static final int PADDING_X = 10;
    private static final int PADDING_Y = 6;
    private static final int TARGET_Y = 10;

    private static final Deque<Toast> QUEUE = new ArrayDeque<>();
    private static Toast activeToast;

    private ToastOverlay() {
    }

    public static void enqueue(Component message, int durationTicks, int color) {
        if (message == null) return;
        int clampedDuration = Math.max(1, durationTicks);
        QUEUE.addLast(new Toast(message, clampedDuration, color));
    }

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        if (activeToast == null) {
            activeToast = QUEUE.pollFirst();
            if (activeToast == null) return;
            activeToast.startGameTime = mc.level.getGameTime();
        }

        long now = mc.level.getGameTime();
        long elapsed = now - activeToast.startGameTime;

        int total = Math.max(1, activeToast.durationTicks);
        if (elapsed >= total) {
            activeToast = null;
            return;
        }

        Font font = mc.font;

        int textWidth = font.width(activeToast.message);
        int boxWidth = textWidth + PADDING_X * 2;
        int boxHeight = font.lineHeight + PADDING_Y * 2;

        int x = (graphics.guiWidth() - boxWidth) / 2;
        int targetY = TARGET_Y;
        int offscreenY = -boxHeight - 10;

        int stayTicks = Math.max(0, total - SLIDE_IN_TICKS - SLIDE_OUT_TICKS);
        int slideInEnd = SLIDE_IN_TICKS;
        int stayEnd = SLIDE_IN_TICKS + stayTicks;

        float y;
        float alpha;

        if (elapsed < slideInEnd) {
            float t = elapsed / (float) SLIDE_IN_TICKS;
            float eased = easeOutCubic(t);
            y = Mth.lerp(eased, offscreenY, targetY);
            alpha = eased;
        } else if (elapsed < stayEnd) {
            y = targetY;
            alpha = 1.0f;
        } else {
            float t = (elapsed - stayEnd) / (float) SLIDE_OUT_TICKS;
            float eased = easeInCubic(Mth.clamp(t, 0.0f, 1.0f));
            y = Mth.lerp(eased, targetY, offscreenY);
            alpha = 1.0f - eased;
        }

        int a = (int) (Mth.clamp(alpha, 0.0f, 1.0f) * 255.0f);
        int bg = (a << 24) | 0x141414;
        int border = (a << 24) | 0x2A2A2A;

        int iy = (int) y;

        graphics.fill(x - 1, iy - 1, x + boxWidth + 1, iy + boxHeight + 1, border);
        graphics.fill(x, iy, x + boxWidth, iy + boxHeight, bg);

        int textX = x + PADDING_X;
        int textY = iy + PADDING_Y;
        int textColor = (a << 24) | (activeToast.color & 0xFFFFFF);
        graphics.drawString(font, activeToast.message, textX, textY, textColor, true);
    }

    private static float easeOutCubic(float t) {
        float u = 1.0f - Mth.clamp(t, 0.0f, 1.0f);
        return 1.0f - u * u * u;
    }

    private static float easeInCubic(float t) {
        float u = Mth.clamp(t, 0.0f, 1.0f);
        return u * u * u;
    }

    private static final class Toast {
        private final Component message;
        private final int durationTicks;
        private final int color;
        private long startGameTime = -1;

        private Toast(Component message, int durationTicks, int color) {
            this.message = message;
            this.durationTicks = durationTicks;
            this.color = color;
        }
    }
}

