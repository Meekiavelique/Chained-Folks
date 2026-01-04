package com.linkedup.util;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class ChainPathUtil {
    private static final double BEND_NORMAL_PUSH = 0.0625;
    private static final double BEND_TANGENT_PUSH = 0.45;
    private static final double MIN_POINT_SEPARATION = 0.05;

    private ChainPathUtil() {
    }

    public static List<Vec3> computePath(BlockGetter world, Vec3 start, Vec3 end, Entity context, int maxBends) {
        List<Vec3> points = new ArrayList<>(maxBends + 2);
        points.add(start);

        Vec3 from = start;
        for (int i = 0; i < maxBends; i++) {
            BlockHitResult hit = world.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, context));
            if (hit.getType() == HitResult.Type.MISS) {
                break;
            }

            Vec3 hitPos = hit.getLocation();
            Direction normalDir = hit.getDirection();
            Vec3 normal = new Vec3(normalDir.getStepX(), normalDir.getStepY(), normalDir.getStepZ());

            Vec3 segmentDir = end.subtract(from);
            if (segmentDir.lengthSqr() < 1.0e-8) {
                break;
            }
            segmentDir = segmentDir.normalize();


            Vec3 tangent = segmentDir.subtract(normal.scale(segmentDir.dot(normal)));
            if (tangent.lengthSqr() < 1.0e-8) {

                tangent = normal.cross(new Vec3(0.0, 1.0, 0.0));
                if (tangent.lengthSqr() < 1.0e-8) {
                    tangent = normal.cross(new Vec3(1.0, 0.0, 0.0));
                }
                tangent = tangent.normalize();
            } else {
                tangent = tangent.normalize();
            }

            Vec3 bend = hitPos.add(normal.scale(BEND_NORMAL_PUSH)).add(tangent.scale(BEND_TANGENT_PUSH));
            if (bend.distanceTo(from) < MIN_POINT_SEPARATION) {
                break;
            }

            points.add(bend);
            from = bend;
        }

        points.add(end);
        return points;
    }

    public static double pathLength(List<Vec3> points) {
        double sum = 0.0;
        for (int i = 0; i + 1 < points.size(); i++) {
            sum += points.get(i).distanceTo(points.get(i + 1));
        }
        return sum;
    }
}
