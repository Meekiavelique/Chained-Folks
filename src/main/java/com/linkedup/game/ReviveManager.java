package com.linkedup.game;

import com.linkedup.LinkedUp;
import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.RespawnCountdownS2CPacket;
import com.linkedup.network.packet.ReviveStatusS2CPacket;
import com.linkedup.util.ToastUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ReviveManager {
    private static final int REVIVE_TICKS_REQUIRED = 200;
    private static final double REVIVE_DISTANCE = 2.5;
    private static final int HEARTBEAT_INTERVAL = 20;
    private static final int TEAMWIPE_RESPAWN_TICKS = 400;

    private final Map<UUID, DownedPlayerState> downedPlayers = new ConcurrentHashMap<>();
    private final Map<UUID, ReviveProgress> reviveProgress = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> downedTextDisplays = new ConcurrentHashMap<>();
    private final Set<UUID> respawningPlayers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Integer> respawnCountdownTicks = new ConcurrentHashMap<>();

    private static String getName(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        return p != null ? p.getName().getString() : "Joueur";
    }

    private static void teleportAfterTeamWipe(ServerPlayer player, MinecraftServer server, DownedPlayerState downedState) {
        TeleportTransition transition = player.findRespawnPositionAndUseSpawnBlock(true, TeleportTransition.DO_NOTHING);
        if (transition != null) {
            player.teleport(transition);
            return;
        }

        ServerLevel deathLevel = null;
        BlockPos deathPos = null;
        if (downedState != null) {
            deathLevel = server.getLevel(downedState.deathDimension);
            deathPos = downedState.deathPosition;
        }

        if (deathLevel != null && deathPos != null) {
            BlockPos safe = findSafeRespawnNear(deathLevel, deathPos, player);
            if (safe != null) {
                player.teleportTo(deathLevel, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), false);
                return;
            }
        }

        ServerLevel overworld = server.overworld();
        BlockPos spawn = overworld.getRespawnData().pos();
        player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), false);
    }

    private static BlockPos findSafeRespawnNear(ServerLevel level, BlockPos near, ServerPlayer player) {
        final int maxUp = 4;
        final int maxDown = 10;
        final int maxDy = Math.max(maxUp, maxDown);
        final int[] dyOrder = new int[1 + (maxDy * 2)];
        int dyCount = 0;
        dyOrder[dyCount++] = 0;
        for (int i = 1; i <= maxDy; i++) {
            if (i <= maxUp) dyOrder[dyCount++] = i;
            if (i <= maxDown) dyOrder[dyCount++] = -i;
        }

        int maxRadius = 16;
        for (int r = 0; r <= maxRadius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    for (int i = 0; i < dyCount; i++) {
                        BlockPos candidate = near.offset(dx, dyOrder[i], dz);
                        if (isSafeStandPosition(level, candidate, player)) {
                            return candidate;
                        }
                    }
                }
            }
        }

        for (int r = 0; r <= maxRadius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    BlockPos base = new BlockPos(near.getX() + dx, near.getY(), near.getZ() + dz);
                    BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
                    BlockPos candidate = top.above();
                    if (isSafeStandPosition(level, candidate, player)) {
                        return candidate;
                    }
                }
            }
        }

        return null;
    }

    private static boolean isSafeStandPosition(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (!level.getWorldBorder().isWithinBounds(pos)) return false;

        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());
        BlockState below = level.getBlockState(pos.below());

        if (!feet.getCollisionShape(level, pos).isEmpty()) return false;
        if (!head.getCollisionShape(level, pos.above()).isEmpty()) return false;
        if (below.getCollisionShape(level, pos.below()).isEmpty()) return false;

        FluidState fluidFeet = feet.getFluidState();
        FluidState fluidHead = head.getFluidState();
        if (!fluidFeet.isEmpty() || !fluidHead.isEmpty()) return false;

        return level.noCollision(player, player.getBoundingBox().move(
                (pos.getX() + 0.5) - player.getX(),
                (pos.getY()) - player.getY(),
                (pos.getZ() + 0.5) - player.getZ()
        ));
    }

    public void tick(MinecraftServer server) {
        if (!respawnCountdownTicks.isEmpty()) {
            for (var entry : List.copyOf(respawnCountdownTicks.entrySet())) {
                UUID playerId = entry.getKey();
                int ticksLeft = entry.getValue();

                ServerPlayer player = server.getPlayerList().getPlayer(playerId);
                if (player == null) {
                    respawnCountdownTicks.remove(playerId);
                    respawningPlayers.remove(playerId);
                    continue;
                }

                if (ticksLeft == TEAMWIPE_RESPAWN_TICKS || ticksLeft % 20 == 0) {
                    NetworkHandler.sendToClient(player, new RespawnCountdownS2CPacket(ticksLeft));
                }

                ticksLeft--;
                if (ticksLeft <= 0) {
                    respawnCountdownTicks.remove(playerId);
                    respawningPlayers.remove(playerId);
                    NetworkHandler.sendToClient(player, new RespawnCountdownS2CPacket(0));
                    respawnPlayerAfterTeamWipe(playerId, server);
                } else {
                    respawnCountdownTicks.put(playerId, ticksLeft);
                }
            }
        }

        for (Map.Entry<UUID, ReviveProgress> entry : reviveProgress.entrySet()) {
            UUID downedId = entry.getKey();
            ReviveProgress progress = entry.getValue();

            ServerPlayer downedPlayer = server.getPlayerList().getPlayer(downedId);
            ServerPlayer reviver = server.getPlayerList().getPlayer(progress.reviverPlayer);

            if (downedPlayer == null || reviver == null) {
                cancelRevive(downedId, progress.reviverPlayer);
                continue;
            }

            if (!reviver.isCrouching() ||
                    downedPlayer.distanceToSqr(reviver) > REVIVE_DISTANCE * REVIVE_DISTANCE) {
                cancelRevive(downedId, progress.reviverPlayer);
                continue;
            }

            progress.ticksReviving++;

            if (progress.shouldPlayHeartbeat()) {
                playHeartbeat(downedPlayer.level(), downedPlayer.blockPosition(), progress.getHeartbeatPitch());
            }

            if (progress.ticksReviving % 5 == 0) {
                NetworkHandler.sendToAllClients(new ReviveStatusS2CPacket(
                        downedId,
                        progress.reviverPlayer,
                        progress.getProgress()
                ));
            }

            if (progress.ticksReviving % 20 == 0 && downedPlayer.level() instanceof ServerLevel level) {
                var p = downedPlayer.position().add(0.0, 0.25, 0.0);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y, p.z, 6, 0.25, 0.15, 0.25, 0.0);
                level.playSound(null, downedPlayer.blockPosition(), SoundEvents.TRIAL_SPAWNER_SPAWN_ITEM_BEGIN, SoundSource.PLAYERS, 0.6f, 0.9f + (progress.getProgress() * 0.6f));
            }

            if (progress.ticksReviving >= REVIVE_TICKS_REQUIRED) {
                completeRevive(downedId, server);
            }
        }

        for (UUID downedId : downedPlayers.keySet()) {
            if (respawnCountdownTicks.containsKey(downedId)) continue;

            ServerPlayer downed = server.getPlayerList().getPlayer(downedId);
            if (downed == null) continue;
            if (!(downed.level() instanceof ServerLevel level)) continue;

            ensureDownedTextDisplay(server, downed);

            if (downed.tickCount % 10 == 0) {
                updateDownedTextDisplay(server, downed);
            }
        }
    }

    public void setPlayerDowned(ServerPlayer player) {
        UUID playerId = player.getUUID();

        DownedPlayerState state = new DownedPlayerState(playerId, player.blockPosition(), player.level().dimension(), player.level().getGameTime());

        dropInventory(player, state);

        downedPlayers.put(playerId, state);

        player.stopRiding();

        player.setInvisible(false);
        player.removeEffect(MobEffects.INVISIBILITY);
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Integer.MAX_VALUE, 255, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Integer.MAX_VALUE, 255, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, Integer.MAX_VALUE, 255, false, false));

        player.setHealth(1.0f);

        ensureDownedTextDisplay(player.level().getServer(), player);

        player.animateHurt(10.0f);
        if (player.level() instanceof ServerLevel level) {
            var p = player.position().add(0.0, 0.2, 0.0);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 10, 0.2, 0.1, 0.2, 0.0);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIAL_SPAWNER_SPAWN_ITEM_BEGIN, SoundSource.PLAYERS, 1.0f, 0.96f);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIAL_SPAWNER_SPAWN_ITEM_BEGIN, SoundSource.PLAYERS, 1.0f, 0.24f);
        }

        MinecraftServer server = player.level().getServer();
        if (server != null) {
            Component msg = Component.literal(player.getName().getString() + " is down!")
                    .withStyle(ChatFormatting.RED);
            ToastUtil.sendToast(server.getPlayerList().getPlayers(), msg);
        }

        LinkedUp.LOGGER.info("Player {} is now downed at {}", player.getName().getString(), player.blockPosition());
    }

    private void dropInventory(ServerPlayer player, DownedPlayerState state) {
        ServerLevel world = player.level();
        BlockPos pos = player.blockPosition();

        state.storeInventory(player.getInventory());

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) {
                ItemEntity itemEntity = new ItemEntity(
                        world,
                        pos.getX() + 0.5,
                        pos.getY() + 0.5,
                        pos.getZ() + 0.5,
                        stack.copy()
                );
                world.addFreshEntity(itemEntity);
            }
        }

        player.getInventory().clearContent();
    }

    public void startRevive(UUID downedPlayer, UUID reviverPlayer) {
        if (!downedPlayers.containsKey(downedPlayer)) return;

        reviveProgress.put(downedPlayer, new ReviveProgress(downedPlayer, reviverPlayer));
        LinkedUp.LOGGER.info("Player {} started reviving {}", reviverPlayer, downedPlayer);

        if (LinkedUp.getServer() != null) {
            ServerPlayer downed = LinkedUp.getServer().getPlayerList().getPlayer(downedPlayer);
            if (downed != null && downed.level() instanceof ServerLevel level) {
                var p = downed.position().add(0.0, 0.25, 0.0);
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y, p.z, 12, 0.25, 0.15, 0.25, 0.0);
                level.playSound(null, downed.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
        }
    }

    public void cancelRevive(UUID downedPlayer) {
        cancelRevive(downedPlayer, null);
    }

    private void cancelRevive(UUID downedPlayer, UUID reviverPlayer) {
        reviveProgress.remove(downedPlayer);
        NetworkHandler.sendToAllClients(new ReviveStatusS2CPacket(
                downedPlayer,
                reviverPlayer != null ? reviverPlayer : downedPlayer,
                0.0f
        ));
    }

    private void completeRevive(UUID playerId, MinecraftServer server) {
        DownedPlayerState state = downedPlayers.remove(playerId);
        ReviveProgress progress = reviveProgress.remove(playerId);

        if (state == null) return;

        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) return;

        if (state.corpse != null) {
            state.corpse.remove();
        }

        player.removeEffect(MobEffects.SLOWNESS);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.MINING_FATIGUE);

        player.setHealth(player.getMaxHealth() / 2);

        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 2));

        player.level().playSound(
                null,
                player.blockPosition(),
                SoundEvents.TOTEM_USE,
                SoundSource.PLAYERS,
                0.5f,
                1.2f
        );

        if (player.level() instanceof ServerLevel level) {
            var p = player.position().add(0.0, 0.35, 0.0);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.x, p.y, p.z, 200, 0.4, 0.25, 0.4, 0.0);
            level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFF), p.x, p.y + 0.8, p.z, 8, 0.1, 0.1, 0.1, 0.0);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 1.58f);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.0f, 2.0f);
        }

        LinkedUp.LOGGER.info("Player {} has been revived", player.getName().getString());

        if (progress != null) {
            ServerPlayer reviver = server.getPlayerList().getPlayer(progress.reviverPlayer);
            String reviverName = reviver != null ? reviver.getName().getString() : "Someone";
            Component msg = Component.literal(reviverName + " revived " + player.getName().getString())
                    .withStyle(ChatFormatting.GREEN);
            ToastUtil.sendToast(server.getPlayerList().getPlayers(), msg);
        }

        NetworkHandler.sendToAllClients(new ReviveStatusS2CPacket(playerId, playerId, 0.0f));

        removeDownedTextDisplay(playerId, server);
    }

    private void playHeartbeat(ServerLevel world, BlockPos pos, float pitch) {
        world.playSound(
                null,
                pos,
                SoundEvents.WARDEN_HEARTBEAT,
                SoundSource.PLAYERS,
                0.5f,
                pitch
        );
    }

    public boolean isPlayerDowned(UUID playerId) {
        return downedPlayers.containsKey(playerId);
    }

    public List<BlockPos> getDownedBubblePositions(MinecraftServer server) {
        List<BlockPos> positions = new ArrayList<>();
        for (UUID id : downedPlayers.keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                positions.add(p.blockPosition());
            }
        }
        return positions;
    }

    public DownedPlayerState getDownedState(UUID playerId) {
        return downedPlayers.get(playerId);
    }

    public ReviveProgress getReviveProgress(UUID downedPlayer) {
        return reviveProgress.get(downedPlayer);
    }

    public boolean checkTeamWipe(UUID playerId) {
        if (LinkedUp.getTeamManager() == null) return false;

        UUID partnerId = LinkedUp.getTeamManager().getPartner(playerId);
        if (partnerId == null) return false;

        return isPlayerDowned(playerId) && isPlayerDowned(partnerId);
    }

    public boolean isPlayerRespawning(UUID playerId) {
        return respawningPlayers.contains(playerId);
    }

    public void handleTeamWipe(UUID playerId, MinecraftServer server) {
        if (LinkedUp.getTeamManager() == null) return;

        UUID partnerId = LinkedUp.getTeamManager().getPartner(playerId);
        if (partnerId == null) return;

        if (respawnCountdownTicks.containsKey(playerId) || respawnCountdownTicks.containsKey(partnerId)) {
            return;
        }

        respawningPlayers.add(playerId);
        respawningPlayers.add(partnerId);

        cancelRevive(playerId);
        cancelRevive(partnerId);
        removeDownedTextDisplay(playerId, server);
        removeDownedTextDisplay(partnerId, server);

        respawnCountdownTicks.put(playerId, TEAMWIPE_RESPAWN_TICKS);
        respawnCountdownTicks.put(partnerId, TEAMWIPE_RESPAWN_TICKS);

        String a = getName(server, playerId);
        String b = getName(server, partnerId);
        Component msg = Component.literal("Team wipe: " + a + " & " + b + " respawning in 20s")
                .withStyle(ChatFormatting.YELLOW);
        ToastUtil.sendToast(server.getPlayerList().getPlayers(), msg);

        LinkedUp.LOGGER.info("Team wipe for players {} and {}", playerId, partnerId);
    }

    private void respawnPlayerAfterTeamWipe(UUID playerId, MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) return;

        DownedPlayerState state = downedPlayers.remove(playerId);
        reviveProgress.remove(playerId);

        if (state != null && state.corpse != null) {
            state.corpse.remove();
        }

        player.removeAllEffects();

        teleportAfterTeamWipe(player, server, state);

        giveStarterKit(player);

        player.setHealth(player.getMaxHealth());

        NetworkHandler.sendToAllClients(new ReviveStatusS2CPacket(playerId, playerId, 0.0f));

        removeDownedTextDisplay(playerId, server);
    }

    private void giveStarterKit(ServerPlayer player) {
        player.getInventory().clearContent();

        player.getInventory().add(new ItemStack(Items.WOODEN_AXE));
        player.getInventory().add(new ItemStack(Items.WOODEN_PICKAXE));

        player.getInventory().add(new ItemStack(Items.BREAD, 16));
    }

    public void clear() {
        for (DownedPlayerState state : downedPlayers.values()) {
            if (state.corpse != null) {
                state.corpse.remove();
            }
        }

        downedPlayers.clear();
        reviveProgress.clear();
        downedTextDisplays.clear();
        respawningPlayers.clear();
        respawnCountdownTicks.clear();
    }

    private void ensureDownedTextDisplay(MinecraftServer server, ServerPlayer downed) {
        UUID id = downed.getUUID();
        UUID displayId = downedTextDisplays.get(id);

        Display.TextDisplay display = null;
        if (displayId != null && downed.level() instanceof ServerLevel level) {
            var entity = level.getEntity(displayId);
            if (entity instanceof Display.TextDisplay d) {
                display = d;
            } else {
                downedTextDisplays.remove(id);
            }
        }

        if (display == null && downed.level() instanceof ServerLevel level) {
            display = new Display.TextDisplay(EntityType.TEXT_DISPLAY, level);
            display.setPos(downed.getX(), downed.getY() + 1.1, downed.getZ());
            display.setNoGravity(true);
            display.setInvulnerable(true);
            display.setSilent(true);
            level.addFreshEntity(display);
            downedTextDisplays.put(id, display.getUUID());
            updateDownedTextDisplay(server, downed);
        }
    }

    private void updateDownedTextDisplay(MinecraftServer server, ServerPlayer downed) {
        UUID displayId = downedTextDisplays.get(downed.getUUID());
        if (displayId == null) return;
        if (!(downed.level() instanceof ServerLevel level)) return;

        var entity = level.getEntity(displayId);
        if (!(entity instanceof Display.TextDisplay display)) return;

        display.setPos(downed.getX(), downed.getY() + 1.1, downed.getZ());

        int dots = (downed.tickCount / 10) % 4;

        String playerName = downed.getName().getString();
        String msg = playerName + " is downed" + ".".repeat(dots);
        Component comp = Component.literal(msg).withStyle(style -> style.withColor(0xFF5555));

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
        display.saveWithoutId(out);
        out.store("text", ComponentSerialization.CODEC, comp);
        out.putInt("background", 0x00000000);
        out.putBoolean("shadow", true);
        out.putByte("text_opacity", (byte) 255);
        out.putString("billboard", "center");

        display.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), out.buildResult()));
        display.setPos(downed.getX(), downed.getY() + 1.1, downed.getZ());
    }

    private void removeDownedTextDisplay(UUID downedId, MinecraftServer server) {
        UUID displayId = downedTextDisplays.remove(downedId);
        if (displayId == null) return;
        for (ServerLevel level : server.getAllLevels()) {
            var entity = level.getEntity(displayId);
            if (entity != null) {
                entity.discard();
            }
        }
    }

    public void forceRevive(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return;

        UUID playerId = player.getUUID();
        if (!isPlayerDowned(playerId)) return;

        completeRevive(playerId, server);
    }

    public static class ReviveProgress {
        public final UUID downedPlayer;
        public final UUID reviverPlayer;
        public int ticksReviving;
        private int lastHeartbeatTick;

        public ReviveProgress(UUID downedPlayer, UUID reviverPlayer) {
            this.downedPlayer = downedPlayer;
            this.reviverPlayer = reviverPlayer;
            this.ticksReviving = 0;
            this.lastHeartbeatTick = 0;
        }

        public float getProgress() {
            return (float) ticksReviving / REVIVE_TICKS_REQUIRED;
        }

        public boolean shouldPlayHeartbeat() {
            if (ticksReviving - lastHeartbeatTick >= HEARTBEAT_INTERVAL) {
                lastHeartbeatTick = ticksReviving;
                return true;
            }
            return false;
        }

        public float getHeartbeatPitch() {
            return 0.8f + (getProgress() * 0.8f);
        }
    }
}
