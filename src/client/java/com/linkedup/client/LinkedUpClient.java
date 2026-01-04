package com.linkedup.client;

import com.linkedup.LinkedUp;
import com.linkedup.client.gui.TeamSelectScreen;
import com.linkedup.client.hud.GameHudOverlay;
import com.linkedup.client.network.ClientNetworkHandler;
import com.linkedup.client.render.ChainRenderer;
import com.linkedup.client.render.ProtectionBubbleRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import org.lwjgl.glfw.GLFW;

public class LinkedUpClient implements ClientModInitializer {

    public static final KeyMapping OPEN_TEAM_MENU = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.linkedup.open_team_menu",
            GLFW.GLFW_KEY_TAB,
            KeyMapping.Category.GAMEPLAY
    ));

    private static ClientGameState clientGameState;
    private static ChainRenderer chainRenderer;
    private static ProtectionBubbleRenderer bubbleRenderer;

    public static ClientGameState getClientGameState() {
        return clientGameState;
    }

    public static ChainRenderer getChainRenderer() {
        return chainRenderer;
    }

    public static ProtectionBubbleRenderer getBubbleRenderer() {
        return bubbleRenderer;
    }

    @Override
    public void onInitializeClient() {
        LinkedUp.LOGGER.info("LinkedUp Client initializing...");

        clientGameState = new ClientGameState();
        chainRenderer = new ChainRenderer();
        bubbleRenderer = new ProtectionBubbleRenderer();

        ClientNetworkHandler.registerPacketHandlers();

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            chainRenderer.render(context);
            bubbleRenderer.render(context);
        });

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "game_overlay"),
                GameHudOverlay::render
        );

        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);

        LinkedUp.LOGGER.info("LinkedUp Client initialized!");
    }

    private void onClientTick(Minecraft client) {
        clientGameState.clientTick();

        if (client.player != null && client.level != null && clientGameState.isGameRunning()) {
            if (clientGameState.getRespawnCountdownTicks() > 0) {
                if (clientGameState.getDownedStartGameTime() >= 0) {
                    clientGameState.setDownedStartGameTime(-1L);
                }
                return;
            }

            var slowness = client.player.getEffect(MobEffects.SLOWNESS);
            boolean isDowned = slowness != null && slowness.getAmplifier() >= 200;
            if (isDowned) {
                if (clientGameState.getDownedStartGameTime() < 0) {
                    clientGameState.setDownedStartGameTime(client.level.getGameTime());
                }
            } else if (clientGameState.getDownedStartGameTime() >= 0) {
                clientGameState.setDownedStartGameTime(-1L);
            }
        }

        while (OPEN_TEAM_MENU.consumeClick()) {
            if (client.player != null && clientGameState.canOpenTeamMenu()) {
                client.setScreen(new TeamSelectScreen());
            }
        }
    }
}
