package com.linkedup.client.mixin;

import com.linkedup.client.LinkedUpClient;
import com.linkedup.game.GameState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class InGameHudMixin {

    @Inject(method = "renderTabList", at = @At("HEAD"), cancellable = true)
    private void preventPlayerList(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        GameState state = LinkedUpClient.getClientGameState().getGameState();
        if (state == GameState.WAITING && !LinkedUpClient.getClientGameState().areTeamsLocked()) {
            ci.cancel();
        }
    }
}
