package com.linkedup.client.mixin;

import com.linkedup.client.LinkedUpClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(ClientInput.class)
public class ClientInputMixin {
    @Shadow
    public Input keyPresses;
    @Shadow
    protected Vec2 moveVector;

    @Inject(method = "tick", at = @At("TAIL"))
    private void linkedUp$tick(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        if (!LinkedUpClient.getClientGameState().isGameRunning()) return;

        MobEffectInstance slowness = minecraft.player.getEffect(MobEffects.SLOWNESS);
        boolean isDowned = slowness != null && slowness.getAmplifier() >= 200;
        if (!isDowned) return;

        this.keyPresses = Input.EMPTY;
        this.moveVector = Vec2.ZERO;
    }
}

