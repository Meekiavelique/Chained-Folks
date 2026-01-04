package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(Player.class)
public class PlayerPoseMixin {
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void linkedUp$updatePlayerPose(CallbackInfo ci) {
        Player player = (Player) (Object) this;

        boolean downed = false;
        if (player.level().isClientSide()) {
            MobEffectInstance slowness = player.getEffect(MobEffects.SLOWNESS);
            downed = slowness != null && slowness.getAmplifier() >= 200;
        } else {
            if (LinkedUp.getGameStateManager() != null) {
                GameState state = LinkedUp.getGameStateManager().getCurrentState();
                if ((state == GameState.GRACE || state == GameState.RUNNING) &&
                        LinkedUp.getReviveManager() != null &&
                        LinkedUp.getReviveManager().isPlayerDowned(player.getUUID())) {
                    downed = true;
                }
            }
        }

        if (!downed) return;

        player.setPose(Pose.SWIMMING);
        player.refreshDimensions();
        ci.cancel();
    }
}

