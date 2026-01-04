package com.linkedup.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class ProtectionBubbleRenderer {

    private static final float PROTECTION_RADIUS = 3.0f;

    private static final float LINE_THICKNESS = 2.0f;

    private static final float R = 0.95f;
    private static final float G = 0.20f;
    private static final float B = 0.20f;
    private static final float ALPHA_LINE = 0.55f;

    private static final float ALPHA_FILL = 0.15f;

    private List<BlockPos> bubblePositions = new ArrayList<>();

    public void updateBubbles(List<BlockPos> positions) {
        this.bubblePositions = new ArrayList<>(positions);
    }

    public void render(WorldRenderContext context) {
        if (bubblePositions.isEmpty()) {
            return;
        }

        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack matrices = context.matrices();

        matrices.pushPose();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        VertexConsumer lineConsumer = context.consumers().getBuffer(RenderTypes.linesTranslucent());
        for (BlockPos pos : bubblePositions) {
            renderProtectionBorder(matrices, lineConsumer, pos);
        }

        matrices.popPose();
    }

    private void renderProtectionBorder(PoseStack matrices, VertexConsumer consumer, BlockPos centerBlock) {
        Matrix4f pose = matrices.last().pose();

        float inset = 0.002f;
        float minX = (centerBlock.getX() - PROTECTION_RADIUS) + inset;
        float minY = (centerBlock.getY() - PROTECTION_RADIUS) + inset;
        float minZ = (centerBlock.getZ() - PROTECTION_RADIUS) + inset;
        float maxX = (centerBlock.getX() + PROTECTION_RADIUS + 1.0f) - inset;
        float maxY = (centerBlock.getY() + PROTECTION_RADIUS + 1.0f) - inset;
        float maxZ = (centerBlock.getZ() + PROTECTION_RADIUS + 1.0f) - inset;

        drawWireframeBox(pose, consumer, minX, minY, minZ, maxX, maxY, maxZ, ALPHA_LINE);
    }

    private void drawWireframeBox(Matrix4f pose, VertexConsumer consumer, float minX, float minY, float minZ, float maxX, float maxY, float maxZ, float alpha) {
        drawLine(pose, consumer, minX, minY, minZ, maxX, minY, minZ, alpha);
        drawLine(pose, consumer, maxX, minY, minZ, maxX, minY, maxZ, alpha);
        drawLine(pose, consumer, maxX, minY, maxZ, minX, minY, maxZ, alpha);
        drawLine(pose, consumer, minX, minY, maxZ, minX, minY, minZ, alpha);

        drawLine(pose, consumer, minX, maxY, minZ, maxX, maxY, minZ, alpha);
        drawLine(pose, consumer, maxX, maxY, minZ, maxX, maxY, maxZ, alpha);
        drawLine(pose, consumer, maxX, maxY, maxZ, minX, maxY, maxZ, alpha);
        drawLine(pose, consumer, minX, maxY, maxZ, minX, maxY, minZ, alpha);

        drawLine(pose, consumer, minX, minY, minZ, minX, maxY, minZ, alpha);
        drawLine(pose, consumer, maxX, minY, minZ, maxX, maxY, minZ, alpha);
        drawLine(pose, consumer, maxX, minY, maxZ, maxX, maxY, maxZ, alpha);
        drawLine(pose, consumer, minX, minY, maxZ, minX, maxY, maxZ, alpha);
    }

    private void drawLine(Matrix4f pose, VertexConsumer consumer, float x1, float y1, float z1, float x2, float y2, float z2, float alpha) {
        float normalX = x2 - x1;
        float normalY = y2 - y1;
        float normalZ = z2 - z1;
        float len = Mth.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);

        if (len < 1.0e-6f) {
            normalX = 0.0f;
            normalY = 1.0f;
            normalZ = 0.0f;
        } else {
            normalX /= len;
            normalY /= len;
            normalZ /= len;
        }

        consumer.addVertex(pose, x1, y1, z1)
                .setColor(R, G, B, alpha)
                .setNormal(normalX, normalY, normalZ)
                .setLineWidth(LINE_THICKNESS);

        consumer.addVertex(pose, x2, y2, z2)
                .setColor(R, G, B, alpha)
                .setNormal(normalX, normalY, normalZ)
                .setLineWidth(LINE_THICKNESS);
    }

    public void close() {
    }
}
