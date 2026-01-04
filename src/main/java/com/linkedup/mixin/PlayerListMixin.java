package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(PlayerList.class)
public class PlayerListMixin {

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void onPlayerJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        if (LinkedUp.getGameStateManager() == null) return;


        if (LinkedUp.getPlaceholderManager() != null &&
                LinkedUp.getPlaceholderManager().hasPlaceholder(player.getUUID())) {
            LinkedUp.getPlaceholderManager().handleReconnect(player);
        }


        int playerCount = player.level().getServer().getPlayerCount();
        if (LinkedUp.getTeamManager() != null) {
            LinkedUp.getTeamManager().updateTeamSlots(playerCount);
        }


        LinkedUp.getGameStateManager().syncToPlayer(player);

        if (LinkedUp.getTeamManager() != null) {
            LinkedUp.getTeamManager().syncToPlayer(player);
        }

        if (LinkedUp.getChainManager() != null) {
            LinkedUp.getChainManager().syncToPlayer(player);
        }


        var state = LinkedUp.getGameStateManager().getCurrentState();
        if (state == GameState.GRACE ||
                state == GameState.RUNNING ||
                state == GameState.ENDED) {
            if (LinkedUp.getGameStateManager().isPlayerEliminated(player.getUUID())) {
                player.setGameMode(GameType.SPECTATOR);
                player.sendSystemMessage(Component.literal("Tu es éliminé. Tu es maintenant en mode spectateur."));
            } else if (LinkedUp.getTeamManager() != null && LinkedUp.getTeamManager().getPlayerTeam(player.getUUID()) == null) {
                player.setGameMode(GameType.SPECTATOR);
                player.sendSystemMessage(Component.literal("Tu as rejoint après le début de la partie. Mode spectateur."));
            }
        }

        LinkedUp.LOGGER.info("Player {} joined - updated team slots", player.getName().getString());
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void onPlayerLeave(ServerPlayer player, CallbackInfo ci) {
        if (LinkedUp.getGameStateManager() == null) return;


        if (LinkedUp.getGameStateManager().getCurrentState() == GameState.WAITING) {
            if (LinkedUp.getTeamManager() != null) {
                LinkedUp.getTeamManager().leaveTeam(player.getUUID());
                int playerCount = player.level().getServer().getPlayerCount() - 1;
                LinkedUp.getTeamManager().updateTeamSlots(playerCount);
            }
        } else if (LinkedUp.getGameStateManager().getCurrentState() == GameState.RUNNING ||
                LinkedUp.getGameStateManager().getCurrentState() == GameState.GRACE) {
            if (LinkedUp.getPlaceholderManager() != null) {
                LinkedUp.getPlaceholderManager().createPlaceholder(player);
            }
        }
    }
}
