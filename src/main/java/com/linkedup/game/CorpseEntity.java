package com.linkedup.game;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.UUID;


public class CorpseEntity {
    private final UUID playerId;
    private final String playerName;
    private final BlockPos position;
    private Display.TextDisplay nameDisplay;
    private Display.TextDisplay promptDisplay;

    public CorpseEntity(UUID playerId, String playerName, BlockPos position) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.position = position;
    }

    public void spawn(ServerLevel world) {
        double x = position.getX() + 0.5;
        double y = position.getY();
        double z = position.getZ() + 0.5;


        nameDisplay = new Display.TextDisplay(EntityType.TEXT_DISPLAY, world);
        nameDisplay.setPos(x, y + 0.7, z);
        nameDisplay.setText(Component.literal("§o" + playerName));
        nameDisplay.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        nameDisplay.setBackgroundColor(0x00000000);
        nameDisplay.setBrightnessOverride(new Brightness(15, 15));
        nameDisplay.setTransformation(new com.mojang.math.Transformation(
                new Vector3f(0f, 0f, 0f),
                new Quaternionf(),
                new Vector3f(0.8f, 0.8f, 0.8f),
                new Quaternionf()
        ));


        promptDisplay = new Display.TextDisplay(EntityType.TEXT_DISPLAY, world);
        promptDisplay.setPos(x, y + 0.9, z);
        promptDisplay.setText(Component.literal("§7[Crouch] Revive"));
        promptDisplay.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        promptDisplay.setBackgroundColor(0x00000000);
        promptDisplay.setBrightnessOverride(new Brightness(15, 15));
        promptDisplay.setTransformation(new com.mojang.math.Transformation(
                new Vector3f(0f, 0f, 0f),
                new Quaternionf(),
                new Vector3f(0.7f, 0.7f, 0.7f),
                new Quaternionf()
        ));

        world.addFreshEntity(nameDisplay);
        world.addFreshEntity(promptDisplay);
    }

    public void remove() {
        if (nameDisplay != null && !nameDisplay.isRemoved()) {
            nameDisplay.discard();
        }
        if (promptDisplay != null && !promptDisplay.isRemoved()) {
            promptDisplay.discard();
        }
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public BlockPos getPosition() {
        return position;
    }

    public boolean isNear(BlockPos pos, double distance) {
        return position.distSqr(pos) <= distance * distance;
    }
}
