package com.linkedup.event;

import net.minecraft.server.MinecraftServer;

public abstract class GameEvent {
    protected final String name;
    protected final String announcement;
    protected final String subtitle;
    protected final int durationTicks;
    protected final int announcementColor;
    protected final int weight;
    protected long startTime = -1;

    public GameEvent(String name, String announcement, String subtitle, int durationTicks, int announcementColor) {
        this(name, announcement, subtitle, durationTicks, announcementColor, 1);
    }

    public GameEvent(String name, String announcement, String subtitle, int durationTicks, int announcementColor, int weight) {
        this.name = name;
        this.announcement = announcement;
        this.subtitle = subtitle;
        this.durationTicks = durationTicks;
        this.announcementColor = announcementColor;
        this.weight = Math.max(1, weight);
    }

    public abstract void onStart(MinecraftServer server);

    public abstract void onTick(MinecraftServer server);

    public abstract void onEnd(MinecraftServer server);

    public void start(MinecraftServer server, long gameTime) {
        this.startTime = gameTime;
        onStart(server);
    }

    public void tick(MinecraftServer server, long gameTime) {
        if (!isActive(gameTime)) return;
        onTick(server);
    }

    public void end(MinecraftServer server) {
        onEnd(server);
        startTime = -1;
    }

    public boolean isActive(long gameTime) {
        return startTime >= 0 && (gameTime - startTime) < durationTicks;
    }

    public boolean shouldEnd(long gameTime) {
        return startTime >= 0 && (gameTime - startTime) >= durationTicks;
    }

    public String getName() {
        return name;
    }

    public String getAnnouncement() {
        return announcement;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public int getAnnouncementColor() {
        return announcementColor;
    }

    public int getWeight() {
        return weight;
    }

    public long getRemainingTicks(long gameTime) {
        if (!isActive(gameTime)) return 0;
        return durationTicks - (gameTime - startTime);
    }
}
