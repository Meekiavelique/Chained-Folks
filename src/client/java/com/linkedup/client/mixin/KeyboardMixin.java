package com.linkedup.client.mixin;

import com.linkedup.client.LinkedUpClient;
import com.linkedup.client.gui.TeamSelectScreen;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(KeyboardHandler.class)
public class KeyboardMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void onKeyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (event.key() == GLFW.GLFW_KEY_TAB && action == GLFW.GLFW_PRESS) {
            if (minecraft.player != null && LinkedUpClient.getClientGameState().canOpenTeamMenu()) {
                minecraft.setScreen(new TeamSelectScreen());
                ci.cancel();
            }
        }
    }
}
