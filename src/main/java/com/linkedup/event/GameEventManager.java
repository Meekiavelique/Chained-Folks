package com.linkedup.event;

import com.linkedup.LinkedUp;
import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.BigMessageS2CPacket;
import com.linkedup.network.packet.EventStatusS2CPacket;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class GameEventManager {
    private static final int MIN_TIME_BETWEEN_EVENTS = 6000;
    private static final int MAX_TIME_BETWEEN_EVENTS = 12000;

    private final Random random = new Random();
    private final List<GameEvent> eventPool = new ArrayList<>();

    private GameEvent currentEvent = null;
    private long nextEventTime = -1;
    private long gameStartTime = -1;

    public GameEventManager() {
        registerEvents();
    }

    private void registerEvents() {
        eventPool.add(new ShortLeashEvent());
        eventPool.add(new HasteEvent());
        eventPool.add(new SwapPartnersEvent());
        eventPool.add(new LowGravityEvent());

        LinkedUp.LOGGER.info("Registered {} game events", eventPool.size());
    }

    public void onGameStart(MinecraftServer server, long gameTime) {
        this.gameStartTime = gameTime;
        scheduleNextEvent(gameTime);
        LinkedUp.LOGGER.info("Game event system started");
    }

    public void tick(MinecraftServer server, long gameTime) {
        if (currentEvent != null) {
            if (currentEvent.shouldEnd(gameTime)) {
                endCurrentEvent(server);
            } else {
                currentEvent.tick(server, gameTime);
                if (gameTime % 20 == 0) {
                    NetworkHandler.sendToAllClients(new EventStatusS2CPacket(
                            currentEvent.getName(),
                            (int) currentEvent.getRemainingTicks(gameTime)
                    ));
                }
            }
        }

        if (currentEvent == null && nextEventTime >= 0 && gameTime >= nextEventTime) {
            startRandomEvent(server, gameTime);
        }
    }

    public void onGameEnd(MinecraftServer server) {
        if (currentEvent != null) {
            endCurrentEvent(server);
        }
        NetworkHandler.sendToAllClients(new EventStatusS2CPacket("", 0));
        currentEvent = null;
        nextEventTime = -1;
        gameStartTime = -1;
        LinkedUp.LOGGER.info("Game event system stopped");
    }

    private void scheduleNextEvent(long currentTime) {
        int delay = MIN_TIME_BETWEEN_EVENTS + random.nextInt(MAX_TIME_BETWEEN_EVENTS - MIN_TIME_BETWEEN_EVENTS);
        nextEventTime = currentTime + delay;
        LinkedUp.LOGGER.info("Next event scheduled in {} ticks (~{} minutes)", delay, delay / 1200);
    }

    private void startRandomEvent(MinecraftServer server, long gameTime) {
        if (eventPool.isEmpty()) return;

        GameEvent event = pickWeightedEvent();
        if (event == null) return;

        currentEvent = event;
        event.start(server, gameTime);

        NetworkHandler.sendToAllClients(new EventStatusS2CPacket(
                currentEvent.getName(),
                (int) currentEvent.getRemainingTicks(gameTime)
        ));

        NetworkHandler.sendToAllClients(new BigMessageS2CPacket(
                event.getAnnouncement(),
                event.getSubtitle(),
                100,
                event.getAnnouncementColor()
        ));

        LinkedUp.LOGGER.info("Started event: {}", event.getName());

        scheduleNextEvent(gameTime);
    }

    private GameEvent pickWeightedEvent() {
        if (eventPool.isEmpty()) return null;

        int totalWeight = 0;
        for (GameEvent event : eventPool) {
            totalWeight += Math.max(1, event.getWeight());
        }
        if (totalWeight <= 0) return eventPool.get(0);

        for (int attempts = 0; attempts < 5; attempts++) {
            int roll = random.nextInt(totalWeight);
            int running = 0;
            GameEvent picked = null;
            for (GameEvent event : eventPool) {
                running += Math.max(1, event.getWeight());
                if (roll < running) {
                    picked = event;
                    break;
                }
            }
            if (picked == null) picked = eventPool.get(0);
            if (currentEvent == null || eventPool.size() == 1 || !picked.getName().equalsIgnoreCase(currentEvent.getName())) {
                return picked;
            }
        }

        return eventPool.get(random.nextInt(eventPool.size()));
    }

    private void endCurrentEvent(MinecraftServer server) {
        if (currentEvent == null) return;

        currentEvent.end(server);
        LinkedUp.LOGGER.info("Ended event: {}", currentEvent.getName());

        NetworkHandler.sendToAllClients(new EventStatusS2CPacket("", 0));

        NetworkHandler.sendToAllClients(new BigMessageS2CPacket(
                currentEvent.getName() + " Ended",
                "",
                60,
                0xAAAAAA
        ));

        currentEvent = null;
    }

    public void forceStartEvent(MinecraftServer server, long gameTime, String eventName) {
        if (currentEvent != null) {
            endCurrentEvent(server);
        }

        for (GameEvent event : eventPool) {
            if (event.getName().equalsIgnoreCase(eventName)) {
                currentEvent = event;
                event.start(server, gameTime);

                NetworkHandler.sendToAllClients(new EventStatusS2CPacket(
                        currentEvent.getName(),
                        (int) currentEvent.getRemainingTicks(gameTime)
                ));

                NetworkHandler.sendToAllClients(new BigMessageS2CPacket(
                        event.getAnnouncement(),
                        event.getSubtitle(),
                        100,
                        event.getAnnouncementColor()
                ));

                LinkedUp.LOGGER.info("Force-started event: {}", event.getName());
                return;
            }
        }

        LinkedUp.LOGGER.warn("Event not found: {}", eventName);
    }

    public List<String> getEventNames() {
        List<String> names = new ArrayList<>();
        for (GameEvent event : eventPool) {
            names.add(event.getName());
        }
        return names;
    }

    public boolean hasActiveEvent() {
        return currentEvent != null;
    }

    public GameEvent getCurrentEvent() {
        return currentEvent;
    }
}
