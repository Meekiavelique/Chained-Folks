package com.linkedup.game;

import com.linkedup.LinkedUp;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;


public class WaitingLobbyManager {

    public static void register() {

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (shouldBlockAction(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });


        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (shouldBlockAction(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });


        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (shouldBlockAction(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });


        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (shouldBlockAction(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    private static boolean shouldBlockAction(Player player) {
        if (!(player instanceof ServerPlayer)) return false;

        if (LinkedUp.getGameStateManager() == null) return false;

        GameState state = LinkedUp.getGameStateManager().getCurrentState();
        return state == GameState.WAITING || state == GameState.IDLE;
    }


    public static void teleportToSpawn(ServerPlayer player) {
        Level world = player.level();
        BlockPos spawnPos = new BlockPos(0, world.getHeight(), 0);


        while (spawnPos.getY() > world.getMinY() &&
                !world.getBlockState(spawnPos.below()).isSolid()) {
            spawnPos = spawnPos.below();
        }

        player.teleportTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
    }
}
