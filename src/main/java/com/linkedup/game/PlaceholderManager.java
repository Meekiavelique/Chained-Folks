package com.linkedup.game;

import com.linkedup.LinkedUp;
import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.ProtectionBubbleS2CPacket;
import com.linkedup.util.ToastUtil;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;


public class PlaceholderManager {
    private static final double PROTECTION_RADIUS = 3.0;
    private static final long PROTECTION_MESSAGE_COOLDOWN_MS = 800L;
    private static final Map<UUID, Long> LAST_PROTECTION_MESSAGE_MS = new ConcurrentHashMap<>();
    private final Map<UUID, PlaceholderData> placeholders = new ConcurrentHashMap<>();

    public static void register() {

        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (LinkedUp.getPlaceholderManager() == null) return true;

            if (!(world instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer))
                return true;

            PlaceholderData data = LinkedUp.getPlaceholderManager().getBlockingPlaceholder(serverLevel, pos);
            if (data != null) {
                sendProtectionMessage(serverPlayer, "Cannot break here: protected zone (" + data.playerName + ")");
                return false;
            }

            return true;
        });


        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (LinkedUp.getPlaceholderManager() == null) return InteractionResult.PASS;
            if (!(world instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer))
                return InteractionResult.PASS;

            ItemStack held = serverPlayer.getItemInHand(hand);
            if (!(held.getItem() instanceof BlockItem)) return InteractionResult.PASS;

            BlockPos placePos = hitResult.getBlockPos().relative(hitResult.getDirection());
            PlaceholderData data = LinkedUp.getPlaceholderManager().getBlockingPlaceholder(serverLevel, placePos);
            if (data == null) return InteractionResult.PASS;

            sendProtectionMessage(serverPlayer, "Cannot place here: protected zone (" + data.playerName + ")");
            return InteractionResult.FAIL;
        });
    }

    private static void sendProtectionMessage(ServerPlayer player, String msg) {
        long now = System.currentTimeMillis();
        Long last = LAST_PROTECTION_MESSAGE_MS.get(player.getUUID());
        if (last != null && now - last < PROTECTION_MESSAGE_COOLDOWN_MS) return;
        LAST_PROTECTION_MESSAGE_MS.put(player.getUUID(), now);
        ToastUtil.sendToast(player, Component.literal(msg));
    }

    private PlaceholderData getBlockingPlaceholder(ServerLevel world, BlockPos pos) {
        String dim = world.dimension().identifier().toString();
        for (PlaceholderData data : placeholders.values()) {
            if (data.wasKilled || data.skeletonUUID == null) continue;
            if (!dim.equals(data.dimensionKey)) continue;
            if (data.position.distSqr(pos) <= PROTECTION_RADIUS * PROTECTION_RADIUS) {
                return data;
            }
        }
        return null;
    }

    public void createPlaceholder(ServerPlayer player) {
        UUID playerId = player.getUUID();
        String playerName = player.getName().getString();
        BlockPos position = player.blockPosition();
        String dimensionKey = player.level().dimension().identifier().toString();


        List<ItemStack> stored = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            stored.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        player.getInventory().clearContent();


        ServerLevel world = player.level();
        Skeleton skeleton = new Skeleton(EntityType.SKELETON, world);

        skeleton.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
        skeleton.setNoAi(true);
        skeleton.setSilent(true);
        skeleton.setInvulnerable(true);
        skeleton.setNoGravity(true);
        skeleton.setPersistenceRequired();
        skeleton.setCustomNameVisible(true);
        skeleton.setCustomName(Component.literal(
                "§6" + playerName + " (Déconnecté)"
        ));


        if (skeleton.getAttribute(Attributes.MAX_HEALTH) != null) {
            skeleton.getAttribute(Attributes.MAX_HEALTH).setBaseValue(player.getMaxHealth());
        }
        skeleton.setHealth(Math.min(player.getHealth(), skeleton.getMaxHealth()));
        if (skeleton.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) {
            skeleton.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        }

        world.addFreshEntity(skeleton);


        PlaceholderData data = new PlaceholderData(playerId, playerName, position, dimensionKey, stored, player.getHealth(), player.getMaxHealth());
        data.skeletonUUID = skeleton.getUUID();
        placeholders.put(playerId, data);


        syncProtectionBubbles();

        checkDoubleDisconnectElimination(playerId);

        LinkedUp.LOGGER.info("Created placeholder for {} at {}", player.getName().getString(), position);
    }

    private void checkDoubleDisconnectElimination(UUID playerId) {
        if (LinkedUp.getTeamManager() == null || LinkedUp.getServer() == null) return;
        UUID partnerId = LinkedUp.getTeamManager().getPartner(playerId);
        if (partnerId == null) return;

        PlaceholderData a = placeholders.get(playerId);
        PlaceholderData b = placeholders.get(partnerId);
        if (a == null || b == null) return;
        if (a.wasKilled || b.wasKilled) return;


        Component msg = Component.literal(a.playerName + " & " + b.playerName + " eliminated (both disconnected)");
        ToastUtil.sendToast(LinkedUp.getServer().getPlayerList().getPlayers(), msg);
        eliminateOfflinePlayer(a, "Eliminated: both teammates disconnected");
        eliminateOfflinePlayer(b, "Eliminated: both teammates disconnected");
    }

    public void handleReconnect(ServerPlayer player) {
        UUID playerId = player.getUUID();
        PlaceholderData data = placeholders.remove(playerId);

        if (data == null) return;


        if (data.wasKilled) {
            String reason = data.deathReason != null ? data.deathReason : "Éliminé pendant la déconnexion.";
            player.sendSystemMessage(Component.literal("§c" + reason));
            player.getInventory().clearContent();
            player.setGameMode(GameType.SPECTATOR);
            return;
        }


        ServerLevel world = player.level().getServer().getLevel(
                ResourceKey.create(Registries.DIMENSION, Identifier.parse(data.dimensionKey))
        );

        if (world != null) {

            world.getAllEntities().forEach(entity -> {
                if (entity.getUUID().equals(data.skeletonUUID)) {
                    entity.discard();
                }
            });


            for (int i = 0; i < Math.min(player.getInventory().getContainerSize(), data.storedInventory.size()); i++) {
                ItemStack stack = data.storedInventory.get(i);
                player.getInventory().setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
            }


            player.teleportTo(
                    world,
                    data.position.getX() + 0.5,
                    data.position.getY(),
                    data.position.getZ() + 0.5,
                    Set.of(),
                    player.getYRot(),
                    player.getXRot(),
                    false
            );
        }


        syncProtectionBubbles();

        LinkedUp.LOGGER.info("Player {} reconnected to placeholder at {}", player.getName().getString(), data.position);
    }

    public void handlePlaceholderKilled(UUID skeletonId, ServerLevel world) {
        PlaceholderData data = placeholders.values().stream()
                .filter(p -> p.skeletonUUID != null && p.skeletonUUID.equals(skeletonId))
                .findFirst()
                .orElse(null);

        if (data == null || data.wasKilled) return;

        eliminateOfflinePlayer(data, "Éliminé : ton corps a été tué pendant la déconnexion.");
    }

    private void eliminateOfflinePlayer(PlaceholderData data, String reason) {
        data.wasKilled = true;
        data.deathReason = reason;

        if (LinkedUp.getGameStateManager() != null) {
            LinkedUp.getGameStateManager().markPlayerEliminated(data.playerId);
        }
        if (LinkedUp.getChainManager() != null) {
            LinkedUp.getChainManager().removeChain(data.playerId);
        }


        if (data.skeletonUUID != null && LinkedUp.getServer() != null) {
            ServerLevel level = LinkedUp.getServer().getLevel(
                    ResourceKey.create(Registries.DIMENSION, Identifier.parse(data.dimensionKey))
            );
            if (level != null) {
                level.getAllEntities().forEach(entity -> {
                    if (entity.getUUID().equals(data.skeletonUUID)) {
                        entity.discard();
                    }
                });
            }
        }
        data.skeletonUUID = null;


        if (LinkedUp.getServer() != null) {
            ServerLevel level = LinkedUp.getServer().getLevel(
                    ResourceKey.create(Registries.DIMENSION, Identifier.parse(data.dimensionKey))
            );
            if (level != null) {
                for (ItemStack stack : data.storedInventory) {
                    if (stack == null || stack.isEmpty()) continue;
                    ItemEntity itemEntity = new ItemEntity(
                            level,
                            data.position.getX() + 0.5,
                            data.position.getY() + 0.5,
                            data.position.getZ() + 0.5,
                            stack.copy()
                    );
                    level.addFreshEntity(itemEntity);
                }
            }
        }

        syncProtectionBubbles();
    }

    public void removePlaceholder(UUID playerId, ServerLevel world) {
        PlaceholderData data = placeholders.remove(playerId);

        if (data != null && data.skeletonUUID != null) {
            world.getAllEntities().forEach(entity -> {
                if (entity.getUUID().equals(data.skeletonUUID)) {
                    entity.discard();
                }
            });

            syncProtectionBubbles();
        }
    }

    private void syncProtectionBubbles() {
        List<ProtectionBubbleS2CPacket.Bubble> bubbles = new ArrayList<>();
        for (PlaceholderData data : placeholders.values()) {
            if (!data.wasKilled && data.skeletonUUID != null) {
                bubbles.add(new ProtectionBubbleS2CPacket.Bubble(data.playerId, data.position));
            }
        }

        NetworkHandler.sendToAllClients(new ProtectionBubbleS2CPacket(bubbles));
    }

    public PlaceholderData getPlaceholder(UUID playerId) {
        return placeholders.get(playerId);
    }

    public boolean hasPlaceholder(UUID playerId) {
        return placeholders.containsKey(playerId);
    }

    public Map<UUID, PlaceholderData> getAllPlaceholders() {
        return placeholders;
    }

    public List<BlockPos> getBubblePositions() {
        List<BlockPos> positions = new ArrayList<>();
        for (PlaceholderData data : placeholders.values()) {
            if (!data.wasKilled && data.skeletonUUID != null) {
                positions.add(data.position);
            }
        }
        return positions;
    }

    public List<ProtectionBubbleS2CPacket.Bubble> getBubbles() {
        List<ProtectionBubbleS2CPacket.Bubble> bubbles = new java.util.ArrayList<>();
        for (PlaceholderData data : placeholders.values()) {
            if (!data.wasKilled && data.skeletonUUID != null) {
                bubbles.add(new ProtectionBubbleS2CPacket.Bubble(data.playerId, data.position));
            }
        }
        return bubbles;
    }

    public void clear() {
        placeholders.clear();
        syncProtectionBubbles();
    }

    public static class PlaceholderData {
        public final UUID playerId;
        public final String playerName;
        public final BlockPos position;
        public final String dimensionKey;
        public final List<ItemStack> storedInventory;
        public final float storedHealth;
        public final float storedMaxHealth;
        public final long disconnectTime;
        public UUID skeletonUUID;
        public boolean wasKilled;
        public @org.jetbrains.annotations.Nullable String deathReason;

        public PlaceholderData(UUID playerId, String playerName, BlockPos position, String dimensionKey, List<ItemStack> storedInventory, float storedHealth, float storedMaxHealth) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.position = position;
            this.dimensionKey = dimensionKey;
            this.storedInventory = storedInventory;
            this.storedHealth = storedHealth;
            this.storedMaxHealth = storedMaxHealth;
            this.wasKilled = false;
            this.deathReason = null;
            this.disconnectTime = System.currentTimeMillis();
        }
    }
}
