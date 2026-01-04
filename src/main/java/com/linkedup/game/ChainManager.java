package com.linkedup.game;

import com.linkedup.LinkedUp;
import com.linkedup.network.NetworkHandler;
import com.linkedup.network.packet.ChainPairsS2CPacket;
import com.linkedup.util.ChainPathUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


public class ChainManager {
    private static final double DEFAULT_MAX_DISTANCE_BLOCKS = 7.0;
    private static final double PULL_PER_BLOCK_OVER = 0.22;
    private static final double MAX_PULL_PER_TICK = 0.85;
    private static final double MIN_PULL_PER_TICK = 0.08;
    private static final double DAMPING = 0.25;
    private static final int MAX_BENDS = 8;


    private static final double SLINGSHOT_TIGHTNESS_RATIO = 0.92;
    private static final double SLINGSHOT_MIN_AWAY_SPEED = 0.10;
    private static final double SLINGSHOT_MIN_JUMP_Y = 0.18;
    private static final int SLINGSHOT_COOLDOWN_TICKS = 40;
    private static final Vec3 SLINGSHOT_BOOST = new Vec3(0.75, 0.35, 0.0);


    private static final boolean ENABLE_ANCHOR_MODE = true;


    private static final double CLOTHESLINE_DAMAGE = 6.0;
    private static final double CLOTHESLINE_DISTANCE = 0.5;
    private static final double CLOTHESLINE_KNOCKBACK = 1.5;


    private final Map<UUID, UUID> chainPairs = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> wasOnGround = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastSlingshotGameTime = new ConcurrentHashMap<>();
    private double maxDistanceBlocks = DEFAULT_MAX_DISTANCE_BLOCKS;

    public void initializeChains(Collection<Team> teams) {
        chainPairs.clear();

        for (Team team : teams) {
            if (team.isFull()) {
                UUID p1 = team.getPlayer1();
                UUID p2 = team.getPlayer2();

                if (p1 != null && p2 != null) {
                    chainPairs.put(p1, p2);
                    chainPairs.put(p2, p1);
                }
            }
        }

        syncToAllClients();
        LinkedUp.LOGGER.info("Initialized {} chain pairs", chainPairs.size() / 2);
    }


    public UUID getPartner(UUID playerId) {
        return chainPairs.get(playerId);
    }


    public boolean isChained(UUID playerId) {
        return chainPairs.containsKey(playerId);
    }


    public void removeChain(UUID playerId) {
        UUID partner = chainPairs.remove(playerId);
        if (partner != null) {
            chainPairs.remove(partner);
            syncToAllClients();
        }
    }

    public void addChain(UUID player1, UUID player2) {
        chainPairs.put(player1, player2);
        chainPairs.put(player2, player1);
        syncToAllClients();
    }

    public void clear() {
        chainPairs.clear();
        syncToAllClients();
    }

    public void tick(MinecraftServer server) {
        if (chainPairs.isEmpty()) return;

        for (Map.Entry<UUID, UUID> entry : chainPairs.entrySet()) {
            UUID aId = entry.getKey();
            UUID bId = entry.getValue();


            if (aId.compareTo(bId) > 0) continue;

            ServerPlayer a = server.getPlayerList().getPlayer(aId);
            ServerPlayer b = server.getPlayerList().getPlayer(bId);
            if (a == null || b == null) {

                handlePlaceholderTether(server, aId, bId, a, b);
                continue;
            }


            if (a.level() != b.level()) continue;

            Vec3 aPos = a.position();
            Vec3 bPos = b.position();
            double directDistance = aPos.distanceTo(bPos);


            trySlingshot(server, a, b, aPos, bPos, directDistance);

            if (directDistance <= maxDistanceBlocks) continue;


            var path = ChainPathUtil.computePath(a.level(), aPos, bPos, a, MAX_BENDS);
            double distance = ChainPathUtil.pathLength(path);

            double over = distance - maxDistanceBlocks;
            double pull = Math.min(MAX_PULL_PER_TICK, Math.max(MIN_PULL_PER_TICK, over * PULL_PER_BLOCK_OVER));


            Vec3 aDir = path.size() >= 2 ? path.get(1).subtract(path.get(0)) : bPos.subtract(aPos);
            Vec3 bDir = path.size() >= 2 ? path.get(path.size() - 2).subtract(path.get(path.size() - 1)) : aPos.subtract(bPos);
            if (aDir.lengthSqr() < 1.0e-8 || bDir.lengthSqr() < 1.0e-8) continue;
            aDir = aDir.normalize();
            bDir = bDir.normalize();


            Vec3 relVel = a.getDeltaMovement().subtract(b.getDeltaMovement());
            double dampA = relVel.dot(aDir) * DAMPING;
            double dampB = (-relVel.dot(bDir)) * DAMPING;

            Vec3 impulseA = aDir.scale(Math.max(0.0, pull - dampA) * 0.5);
            Vec3 impulseB = bDir.scale(Math.max(0.0, pull - dampB) * 0.5);


            if (ENABLE_ANCHOR_MODE) {
                boolean aIsAnchor = a.isCrouching() && a.onGround();
                boolean bIsAnchor = b.isCrouching() && b.onGround();
                if (aIsAnchor && bIsAnchor) {
                    impulseA = Vec3.ZERO;
                    impulseB = Vec3.ZERO;
                } else if (aIsAnchor) {
                    impulseA = Vec3.ZERO;
                    impulseB = impulseB.scale(2.0);
                } else if (bIsAnchor) {
                    impulseB = Vec3.ZERO;
                    impulseA = impulseA.scale(2.0);
                }
            }

            a.addDeltaMovement(impulseA);
            b.addDeltaMovement(impulseB);
            a.hurtMarked = true;
            b.hurtMarked = true;
            a.needsSync = true;
            b.needsSync = true;


            checkClotheslineHits(a, b, aPos, bPos);
        }
    }

    private void trySlingshot(MinecraftServer server, ServerPlayer a, ServerPlayer b, Vec3 aPos, Vec3 bPos, double directDistance) {
        if (LinkedUp.getReviveManager() != null) {
            if (LinkedUp.getReviveManager().isPlayerDowned(a.getUUID()) || LinkedUp.getReviveManager().isPlayerDowned(b.getUUID()))
                return;
            if (LinkedUp.getReviveManager().isPlayerRespawning(a.getUUID()) || LinkedUp.getReviveManager().isPlayerRespawning(b.getUUID()))
                return;
        }
        if (a.isPassenger() || b.isPassenger()) return;
        if (a.isFallFlying() || b.isFallFlying()) return;
        if (ENABLE_ANCHOR_MODE && ((a.isCrouching() && a.onGround()) || (b.isCrouching() && b.onGround()))) return;

        double tightThreshold = maxDistanceBlocks * SLINGSHOT_TIGHTNESS_RATIO;
        if (directDistance < tightThreshold) return;

        Vec3 dir = bPos.subtract(aPos);
        if (dir.lengthSqr() < 1.0e-8) return;
        dir = dir.normalize();

        Vec3 aVel = a.getDeltaMovement();
        Vec3 bVel = b.getDeltaMovement();

        double aAwaySpeed = Math.max(0.0, -aVel.dot(dir));
        double bAwaySpeed = Math.max(0.0, bVel.dot(dir));
        if (aAwaySpeed < SLINGSHOT_MIN_AWAY_SPEED && bAwaySpeed < SLINGSHOT_MIN_AWAY_SPEED) return;

        long gameTime = a.level().getGameTime();
        boolean aJump = isJumpingNow(a);
        boolean bJump = isJumpingNow(b);

        if (aJump && canSlingshot(a.getUUID(), gameTime)) {
            applySlingshot(a, dir, gameTime);
            playSlingshotSound(a);
        }
        if (bJump && canSlingshot(b.getUUID(), gameTime)) {
            applySlingshot(b, dir.scale(-1.0), gameTime);
            playSlingshotSound(b);
        }


        wasOnGround.put(a.getUUID(), a.onGround());
        wasOnGround.put(b.getUUID(), b.onGround());
    }

    private boolean isJumpingNow(ServerPlayer player) {
        boolean last = wasOnGround.getOrDefault(player.getUUID(), player.onGround());
        boolean now = player.onGround();


        if (last && !now) {
            return player.getDeltaMovement().y > SLINGSHOT_MIN_JUMP_Y;
        }
        return false;
    }

    private boolean canSlingshot(UUID playerId, long gameTime) {
        long last = lastSlingshotGameTime.getOrDefault(playerId, Long.MIN_VALUE);
        return (gameTime - last) >= SLINGSHOT_COOLDOWN_TICKS;
    }

    private void applySlingshot(ServerPlayer player, Vec3 towardPartnerDir, long gameTime) {
        Vec3 boost = towardPartnerDir.scale(SLINGSHOT_BOOST.x).add(0.0, SLINGSHOT_BOOST.y, 0.0);
        player.addDeltaMovement(boost);
        player.hurtMarked = true;
        player.needsSync = true;
        lastSlingshotGameTime.put(player.getUUID(), gameTime);
    }

    private void playSlingshotSound(ServerPlayer player) {
        player.level().playSound(null, player.blockPosition(), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.9f, 1.35f);
    }


    private void checkClotheslineHits(ServerPlayer a, ServerPlayer b, Vec3 aPos, Vec3 bPos) {

        Vec3 midPoint = aPos.add(bPos).scale(0.5);
        double dist = aPos.distanceTo(bPos);
        AABB chainBox = AABB.ofSize(midPoint, dist, 2.0, dist);


        List<LivingEntity> targets = a.level().getEntitiesOfClass(LivingEntity.class, chainBox, entity ->
                entity != a &&
                        entity != b &&
                        !isChained(entity.getUUID()) &&
                        entity.isAlive() &&
                        !entity.isSpectator()
        );

        for (LivingEntity target : targets) {

            double distToLine = distanceFromPointToLine(target.position(), aPos, bPos);

            if (distToLine < CLOTHESLINE_DISTANCE) {

                target.hurt(a.damageSources().playerAttack(a), (float) CLOTHESLINE_DAMAGE);


                Vec3 chainDir = bPos.subtract(aPos).normalize();
                Vec3 toTarget = target.position().subtract(aPos).normalize();


                Vec3 knockbackDir = chainDir.cross(new Vec3(0, 1, 0)).normalize();


                double side = toTarget.dot(knockbackDir);
                if (side < 0) {
                    knockbackDir = knockbackDir.scale(-1);
                }


                knockbackDir = knockbackDir.add(0, 0.3, 0).normalize();

                target.setDeltaMovement(target.getDeltaMovement().add(knockbackDir.scale(CLOTHESLINE_KNOCKBACK)));
                target.hurtMarked = true;
            }
        }
    }


    private double distanceFromPointToLine(Vec3 point, Vec3 lineStart, Vec3 lineEnd) {
        Vec3 line = lineEnd.subtract(lineStart);
        double lineLength = line.length();

        if (lineLength < 1.0e-8) {
            return point.distanceTo(lineStart);
        }


        Vec3 toPoint = point.subtract(lineStart);
        double t = Math.max(0, Math.min(1, toPoint.dot(line) / (lineLength * lineLength)));


        Vec3 projection = lineStart.add(line.scale(t));

        return point.distanceTo(projection);
    }

    private void handlePlaceholderTether(MinecraftServer server, UUID aId, UUID bId, ServerPlayer a, ServerPlayer b) {
        if (LinkedUp.getPlaceholderManager() == null) return;

        ServerPlayer live = a != null ? a : b;
        UUID offlineId = a == null ? aId : bId;
        if (live == null) return;

        PlaceholderManager.PlaceholderData placeholder = LinkedUp.getPlaceholderManager().getPlaceholder(offlineId);
        if (placeholder == null || placeholder.wasKilled || placeholder.skeletonUUID == null) return;


        String dim = live.level().dimension().identifier().toString();
        if (!dim.equals(placeholder.dimensionKey)) return;

        Vec3 livePos = live.position();
        Vec3 anchorPos = new Vec3(
                placeholder.position.getX() + 0.5,
                placeholder.position.getY() + 0.5,
                placeholder.position.getZ() + 0.5
        );

        double directDistance = livePos.distanceTo(anchorPos);
        if (directDistance <= maxDistanceBlocks) return;

        var path = ChainPathUtil.computePath(live.level(), livePos, anchorPos, live, MAX_BENDS);
        double distance = ChainPathUtil.pathLength(path);

        double over = distance - maxDistanceBlocks;
        double pull = Math.min(MAX_PULL_PER_TICK, Math.max(MIN_PULL_PER_TICK, over * PULL_PER_BLOCK_OVER));

        Vec3 dir = path.size() >= 2 ? path.get(1).subtract(path.get(0)) : anchorPos.subtract(livePos);
        if (dir.lengthSqr() < 1.0e-8) return;
        dir = dir.normalize();


        double damp = live.getDeltaMovement().dot(dir) * DAMPING;
        Vec3 impulse = dir.scale(Math.max(0.0, pull - damp));

        live.addDeltaMovement(impulse);
        live.hurtMarked = true;
        live.needsSync = true;
    }

    private void syncToAllClients() {
        if (LinkedUp.getServer() == null) return;

        NetworkHandler.sendToAllClients(new ChainPairsS2CPacket(chainPairs));
    }

    public void syncToPlayer(ServerPlayer player) {
        NetworkHandler.sendToClient(player, new ChainPairsS2CPacket(chainPairs));
    }

    public Map<UUID, UUID> getChainPairs() {
        return chainPairs;
    }

    public double getMaxDistance() {
        return maxDistanceBlocks;
    }

    public void setMaxDistance(double distance) {
        this.maxDistanceBlocks = distance;
        LinkedUp.LOGGER.info("Chain max distance changed to {} blocks", distance);
    }

    public void resetMaxDistance() {
        this.maxDistanceBlocks = DEFAULT_MAX_DISTANCE_BLOCKS;
    }
}
