package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import com.linkedup.game.Team;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;


@Mixin(EnderDragon.class)
public class EnderDragonMixin {

    @Inject(method = "tickDeath", at = @At("HEAD"))
    private void onDragonDeath(CallbackInfo ci) {
        EnderDragon dragon = (EnderDragon) (Object) this;

        if (LinkedUp.getGameStateManager() == null) return;
        if (LinkedUp.getGameStateManager().getCurrentState() != GameState.RUNNING) return;
        if (!dragon.isDeadOrDying()) return;
        if (!LinkedUp.getGameStateManager().tryTriggerWin()) return;


        int winningTeamId = determineWinningTeam(dragon);
        LinkedUp.getGameStateManager().setWinningTeam(winningTeamId);

        if (dragon.level() instanceof ServerLevel serverLevel) {
            Component msg = Component.literal("End of the game : The ender dragon has been defeated.")
                    .withStyle(ChatFormatting.GOLD);
            for (ServerPlayer player : serverLevel.getServer().getPlayerList().getPlayers()) {
                player.sendSystemMessage(msg);
            }
        }

        LinkedUp.LOGGER.info("Ender Dragon defeated by team {} - game over!", winningTeamId);
        LinkedUp.getGameStateManager().transitionTo(GameState.ENDED);
    }


    private int determineWinningTeam(EnderDragon dragon) {

        Entity lastAttacker = dragon.getLastAttacker();

        if (lastAttacker instanceof Player player) {
            UUID playerId = player.getUUID();
            Team team = LinkedUp.getTeamManager().getPlayerTeam(playerId);
            if (team != null) {
                return team.getId();
            }
        }


        if (dragon.getLastDamageSource() != null) {
            Entity sourceEntity = dragon.getLastDamageSource().getEntity();
            if (sourceEntity instanceof Player player) {
                UUID playerId = player.getUUID();
                Team team = LinkedUp.getTeamManager().getPlayerTeam(playerId);
                if (team != null) {
                    return team.getId();
                }
            }
        }


        if (dragon.level() instanceof ServerLevel serverLevel) {
            for (ServerPlayer player : serverLevel.players()) {
                UUID playerId = player.getUUID();
                Team team = LinkedUp.getTeamManager().getPlayerTeam(playerId);
                if (team != null) {
                    return team.getId();
                }
            }
        }


        return -1;
    }
}
