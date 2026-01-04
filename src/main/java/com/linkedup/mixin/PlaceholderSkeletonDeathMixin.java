package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class PlaceholderSkeletonDeathMixin {

    @Inject(method = "die", at = @At("HEAD"))
    private void linkedUp$die(DamageSource source, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!(entity instanceof Skeleton skeleton)) return;
        if (!(entity.level() instanceof ServerLevel serverLevel)) return;
        if (LinkedUp.getPlaceholderManager() == null) return;

        LinkedUp.getPlaceholderManager().handlePlaceholderKilled(skeleton.getUUID(), serverLevel);
    }
}
