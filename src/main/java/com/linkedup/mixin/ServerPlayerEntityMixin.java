package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(ServerPlayer.class)
public class ServerPlayerEntityMixin {

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void onPlayerDeath(DamageSource source, CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;


        if (LinkedUp.getGameStateManager() != null &&
                (LinkedUp.getGameStateManager().getCurrentState() == com.linkedup.game.GameState.RUNNING ||
                        LinkedUp.getGameStateManager().getCurrentState() == com.linkedup.game.GameState.GRACE)) {


            if (LinkedUp.getReviveManager() != null &&
                    !LinkedUp.getReviveManager().isPlayerDowned(player.getUUID())) {


                ci.cancel();


                LinkedUp.getReviveManager().setPlayerDowned(player);


                if (LinkedUp.getReviveManager().checkTeamWipe(player.getUUID())) {
                    LinkedUp.LOGGER.info("Team wipe detected for player {}", player.getName().getString());
                    LinkedUp.getReviveManager().handleTeamWipe(player.getUUID(), player.level().getServer());
                }
            }
        }
    }


    @Inject(method = "tick", at = @At("TAIL"))
    private void onPlayerTick(CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;

        if (LinkedUp.getReviveManager() == null || LinkedUp.getTeamManager() == null) return;
        if (LinkedUp.getGameStateManager() == null) return;
        var state = LinkedUp.getGameStateManager().getCurrentState();
        if (state != com.linkedup.game.GameState.RUNNING && state != com.linkedup.game.GameState.GRACE) return;

        boolean isDowned = LinkedUp.getReviveManager().isPlayerDowned(player.getUUID());


        if (isDowned) {
            if (player.isPassenger()) {
                player.stopRiding();
            }
            if (player.getPose() != Pose.SWIMMING) {
                player.setPose(Pose.SWIMMING);
                player.refreshDimensions();
            }

            Vec3 delta = player.getDeltaMovement();
            if (delta.x != 0.0 || delta.z != 0.0) {
                player.setDeltaMovement(0.0, delta.y, 0.0);
            }
            player.setSprinting(false);
            return;
        }


        if (!player.isCrouching()) return;


        java.util.UUID partnerId = LinkedUp.getTeamManager().getPartner(player.getUUID());
        if (partnerId == null) return;


        if (!LinkedUp.getReviveManager().isPlayerDowned(partnerId)) return;


        ServerPlayer partner = player.level().getServer().getPlayerList().getPlayer(partnerId);
        if (partner == null) return;

        if (player.distanceToSqr(partner) <= 2.5 * 2.5) {

            if (LinkedUp.getReviveManager().getReviveProgress(partnerId) == null) {
                LinkedUp.getReviveManager().startRevive(partnerId, player.getUUID());
            }
        }
    }
}
