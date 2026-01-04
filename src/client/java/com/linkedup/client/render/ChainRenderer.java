package com.linkedup.client.render;

import com.linkedup.client.LinkedUpClient;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

import java.util.Map;
import java.util.UUID;

public class ChainRenderer {
    private static final Identifier CHAIN_LINK_TEXTURE = Identifier.fromNamespaceAndPath("linkedup", "textures/chained_friends/block/chains.png");

    private static final double SEGMENT_STEP = 0.25d;

    private static final float[] LINK_TOP_QUAD;
    private static final float[] LINK_BOTTOM_QUAD;

    static {
        final float fromX = 6.5f / 16.0f, fromY = 8.0f / 16.0f, fromZ = 5.0f / 16.0f;
        final float toX = 9.5f / 16.0f, toY = 8.1f / 16.0f, toZ = 11.0f / 16.0f;
        final float ox = 8.0f / 16.0f, oy = 8.0f / 16.0f, oz = 10.0f / 16.0f;

        LINK_TOP_QUAD = buildRotatedZQuad(fromX, toX, toY, fromZ, toZ, ox, oy, oz, -45.0f);
        LINK_BOTTOM_QUAD = buildRotatedZQuad(fromX, toX, fromY, fromZ, toZ, ox, oy, oz, -45.0f);
    }

    private static float[] buildRotatedZQuad(
            float fromX,
            float toX,
            float y,
            float fromZ,
            float toZ,
            float originX,
            float originY,
            float originZ,
            float angleDeg
    ) {
        float[][] verts = new float[][]{
                {fromX, y, fromZ},
                {toX, y, fromZ},
                {toX, y, toZ},
                {fromX, y, toZ}
        };

        float angle = (float) Math.toRadians(angleDeg);
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);

        float[] out = new float[12];
        for (int i = 0; i < 4; i++) {
            float x = verts[i][0];
            float yy = verts[i][1];
            float z = verts[i][2];

            float dx = x - originX;
            float dy = yy - originY;
            float rx = originX + (dx * cos - dy * sin);
            float ry = originY + (dx * sin + dy * cos);
            float rz = z;

            rx -= 0.5f;
            ry -= 0.5f;
            rz -= 0.5f;

            out[i * 3] = rx;
            out[i * 3 + 1] = ry;
            out[i * 3 + 2] = rz;
        }
        return out;
    }

    private static void renderChainBetween(PoseStack matrices, VertexConsumer consumer, Player a, Player b, float partialTick) {
        Vec3 posA = getChainAnchor(a, partialTick);
        Vec3 posB = getChainAnchor(b, partialTick);
        renderChainBetween(matrices, consumer, posA, posB);
    }

    private static void renderChainBetween(PoseStack matrices, VertexConsumer consumer, Player fromPlayer, Vec3 toPos, float partialTick) {
        Vec3 pos1 = getChainAnchor(fromPlayer, partialTick);
        renderChainBetween(matrices, consumer, pos1, toPos);
    }

    private static void renderChainBetween(PoseStack matrices, VertexConsumer consumer, Vec3 from, Vec3 to) {
        int overlay = OverlayTexture.NO_OVERLAY;
        int light = 0x00F000F0;

        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 1.0e-6) return;

        float yaw = (float) (Math.atan2(dx, dz) * (57.29577951308232d) + 180.0d);
        float pitch = (float) (Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 57.29577951308232d);

        int segments = Math.max(1, (int) Math.round(dist * 4.0d));
        double step = 0.0d;
        boolean rollToggle = true;

        for (int i = 0; i < segments; i++) {
            double t = step / (dist <= 0.0d ? 0.01d : dist);
            double x = from.x + (dx * t);
            double y = from.y + (dy * t);
            double z = from.z + (dz * t);

            matrices.pushPose();
            matrices.translate(x, y, z);
            matrices.mulPose(Axis.YP.rotationDegrees(yaw));
            matrices.mulPose(Axis.XP.rotationDegrees(pitch));
            matrices.mulPose(Axis.ZP.rotationDegrees(rollToggle ? 0.0f : 90.0f));

            drawLinkModel(matrices.last().pose(), consumer, light, overlay);
            matrices.popPose();

            step += SEGMENT_STEP;
            rollToggle = !rollToggle;
        }
    }

    private static Vec3 getChainAnchor(Player player, float partialTick) {
        double y = player.getBbHeight() * 0.4;
        return player.getPosition(partialTick).add(0.0, y, 0.0);
    }

    private static void drawLinkModel(Matrix4fc pose, VertexConsumer consumer, int light, int overlay) {
        float u0 = 3.0f / 16.0f;
        float v0 = 6.0f / 16.0f;
        float u1 = 0.0f / 16.0f;
        float v1 = 0.0f / 16.0f;

        emitQuad(pose, consumer, LINK_TOP_QUAD, u0, v0, u1, v1, light, overlay, 0.0f, 1.0f, 0.0f);
        emitQuad(pose, consumer, LINK_BOTTOM_QUAD, u0, v0, u1, v1, light, overlay, 0.0f, -1.0f, 0.0f);
    }

    private static void emitQuad(
            Matrix4fc pose,
            VertexConsumer consumer,
            float[] v,
            float u0,
            float v0,
            float u1,
            float v1,
            int light,
            int overlay,
            float nx,
            float ny,
            float nz
    ) {
        consumer.addVertex(pose, v[0], v[1], v[2]).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
        consumer.addVertex(pose, v[3], v[4], v[5]).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
        consumer.addVertex(pose, v[6], v[7], v[8]).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
        consumer.addVertex(pose, v[9], v[10], v[11]).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(nx, ny, nz);
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, float t) {
        return new Vec3(
                a.x + (b.x - a.x) * t,
                a.y + (b.y - a.y) * t,
                a.z + (b.z - a.z) * t
        );
    }

    public void render(WorldRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }

        Map<UUID, UUID> chainPairs = LinkedUpClient.getClientGameState().getChainPairs();
        if (chainPairs.isEmpty()) {
            return;
        }

        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);

        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack matrices = context.matrices();

        matrices.pushPose();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        var linkType = RenderTypes.entityCutoutNoCull(CHAIN_LINK_TEXTURE);
        VertexConsumer consumer = context.consumers().getBuffer(linkType);

        for (Map.Entry<UUID, UUID> entry : chainPairs.entrySet()) {
            UUID player1Id = entry.getKey();
            UUID player2Id = entry.getValue();

            if (player1Id.compareTo(player2Id) > 0) {
                continue;
            }

            Player player1 = minecraft.level.getPlayerByUUID(player1Id);
            Player player2 = minecraft.level.getPlayerByUUID(player2Id);
            if (player1 != null && player2 != null) {
                renderChainBetween(matrices, consumer, player1, player2, partialTick);
                continue;
            }

            if (player1 != null) {
                BlockPos anchor = LinkedUpClient.getClientGameState().getPlaceholderCenter(player2Id);
                if (anchor != null) {
                    Vec3 pos2 = new Vec3(anchor.getX() + 0.5, anchor.getY() + (player1.getBbHeight() * 0.4), anchor.getZ() + 0.5);
                    renderChainBetween(matrices, consumer, player1, pos2, partialTick);
                }
            } else if (player2 != null) {
                BlockPos anchor = LinkedUpClient.getClientGameState().getPlaceholderCenter(player1Id);
                if (anchor != null) {
                    Vec3 pos1 = new Vec3(anchor.getX() + 0.5, anchor.getY() + (player2.getBbHeight() * 0.4), anchor.getZ() + 0.5);
                    renderChainBetween(matrices, consumer, player2, pos1, partialTick);
                }
            }
        }

        matrices.popPose();
    }

    public void close() {

    }
}
