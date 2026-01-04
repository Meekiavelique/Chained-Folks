package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class PlayerDimensionsMixin {
    private static final float DOWNED_HEIGHT = 0.2f;

    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void linkedUp$getDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        Entity entity = (Entity) (Object) this;
        if (!(entity instanceof Player player)) return;

        boolean downed =
                (LinkedUp.getReviveManager() != null && LinkedUp.getReviveManager().isPlayerDowned(player.getUUID()));

        if (!downed && entity.level().isClientSide()) {
            MobEffectInstance slowness = player.getEffect(MobEffects.SLOWNESS);
            downed = slowness != null && slowness.getAmplifier() >= 200;
        }

        if (!downed) return;


        if (pose == Pose.SWIMMING) {
            cir.setReturnValue(EntityDimensions.scalable(cir.getReturnValue().width(), DOWNED_HEIGHT));
        }
    }
}

