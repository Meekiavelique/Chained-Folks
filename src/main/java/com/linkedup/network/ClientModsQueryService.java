package com.linkedup.network;

import com.linkedup.network.packet.ModsListRequestS2CPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientModsQueryService {
    private static final long TIMEOUT_TICKS = 100;
    private static final long CACHE_TICKS = 20 * 30;

    private static final ConcurrentHashMap<UUID, PendingRequest> PENDING = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, CachedMods> CACHE = new ConcurrentHashMap<>();

    private ClientModsQueryService() {
    }

    public static void request(ServerPlayer requester, ServerPlayer target) {
        if (requester == null || target == null) return;

        CachedMods cached = CACHE.get(target.getUUID());
        long now = requester.level().getGameTime();
        if (cached != null && (now - cached.gameTime) <= CACHE_TICKS) {
            sendModsToRequester(requester, target.getName().getString(), cached.mods);
            return;
        }

        UUID requestId = UUID.randomUUID();
        PENDING.put(requestId, new PendingRequest(requester.getUUID(), target.getUUID(), now));
        NetworkHandler.sendToClient(target, new ModsListRequestS2CPacket(requestId));
        requester.sendSystemMessage(Component.literal("Demande envoyée à " + target.getName().getString()));
    }

    public static void handleResponse(ServerPlayer sender, UUID requestId, List<String> mods) {
        if (sender == null || requestId == null) return;
        PendingRequest pending = PENDING.remove(requestId);
        if (pending == null) return;
        if (!sender.getUUID().equals(pending.targetId)) return;

        List<String> safeMods = mods == null ? List.of() : List.copyOf(mods);
        CACHE.put(sender.getUUID(), new CachedMods(sender.level().getGameTime(), safeMods));

        MinecraftServer server = sender.level().getServer();
        ServerPlayer requester = server.getPlayerList().getPlayer(pending.requesterId);
        if (requester == null) return;

        sendModsToRequester(requester, sender.getName().getString(), safeMods);
    }

    public static void tick(MinecraftServer server) {
        if (server == null) return;
        if (server.overworld() == null) return;

        long now = server.overworld().getGameTime();
        for (var entry : PENDING.entrySet()) {
            UUID requestId = entry.getKey();
            PendingRequest pending = entry.getValue();
            if ((now - pending.gameTime) <= TIMEOUT_TICKS) continue;
            if (!PENDING.remove(requestId, pending)) continue;

            ServerPlayer requester = server.getPlayerList().getPlayer(pending.requesterId);
            if (requester != null) {
                requester.sendSystemMessage(Component.literal("Probably doesn't have the mod"));
            }
        }
    }

    private static void sendModsToRequester(ServerPlayer requester, String targetName, List<String> mods) {
        int count = mods.size();
        requester.sendSystemMessage(Component.literal("Mods list for " + targetName + " (" + count + "):"));
        if (count == 0) return;

        List<String> line = new ArrayList<>();
        int lineLen = 0;
        for (String mod : mods) {
            String entry = mod == null ? "" : mod;
            if (entry.isEmpty()) continue;
            int nextLen = (line.isEmpty() ? 0 : 2) + entry.length();
            if (lineLen + nextLen > 220) {
                requester.sendSystemMessage(Component.literal(String.join(", ", line)));
                line.clear();
                lineLen = 0;
            }
            line.add(entry);
            lineLen += nextLen;
        }
        if (!line.isEmpty()) {
            requester.sendSystemMessage(Component.literal(String.join(", ", line)));
        }
    }

    private record PendingRequest(UUID requesterId, UUID targetId, long gameTime) {
    }

    private record CachedMods(long gameTime, List<String> mods) {
    }
}
