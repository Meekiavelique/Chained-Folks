package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(Player.class)
public class PlayerHurtMixin {

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void linkedUp$hurtServer(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (LinkedUp.getGameStateManager() == null) return;

        GameState state = LinkedUp.getGameStateManager().getCurrentState();
        Player player = (Player) (Object) this;

        if ((state == GameState.GRACE || state == GameState.RUNNING) &&
                LinkedUp.getReviveManager() != null &&
                (LinkedUp.getReviveManager().isPlayerDowned(player.getUUID()) ||
                        LinkedUp.getReviveManager().isPlayerRespawning(player.getUUID()))) {
            cir.setReturnValue(false);
            return;
        }


        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) && (state == GameState.GRACE || state == GameState.RUNNING)) {
            if (LinkedUp.getReviveManager() != null) {
                LinkedUp.getReviveManager().handleTeamWipe(player.getUUID(), level.getServer());
            }
            cir.setReturnValue(false);
            return;
        }


        if (state == GameState.GRACE) {
            Entity attacker = source.getEntity();
            if (attacker instanceof Player && attacker != player) {
                cir.setReturnValue(false);
            }
        }
    }
}
