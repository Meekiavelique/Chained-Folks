package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(Entity.class)
public class PlayerRidingMixin {

    private static boolean isDowned(Player player) {
        if (player.level().isClientSide()) {
            MobEffectInstance slowness = player.getEffect(MobEffects.SLOWNESS);
            return slowness != null && slowness.getAmplifier() >= 200;
        }

        if (LinkedUp.getGameStateManager() == null) return false;
        GameState state = LinkedUp.getGameStateManager().getCurrentState();
        if (state != GameState.GRACE && state != GameState.RUNNING) return false;
        return LinkedUp.getReviveManager() != null && LinkedUp.getReviveManager().isPlayerDowned(player.getUUID());
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void linkedUp$blockRidingWhileDowned(Entity vehicle, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof Player player)) return;
        if (!isDowned(player)) return;
        cir.setReturnValue(false);
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At("HEAD"), cancellable = true)
    private void linkedUp$blockRidingWhileDowned(Entity vehicle, boolean force, boolean passenger, CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (!(self instanceof Player player)) return;
        if (!isDowned(player)) return;
        cir.setReturnValue(false);
    }
}
