package com.linkedup.event;

import com.linkedup.LinkedUp;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

public class HasteEvent extends GameEvent {

    public HasteEvent() {
        super(
                "Haste",
                "HASTE",
                "Move fast. Mine faster.",
                2400,
                0x55FFFF,
                2
        );
    }

    @Override
    public void onStart(MinecraftServer server) {
        LinkedUp.LOGGER.info("Haste Rush event started");
    }

    @Override
    public void onTick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || player.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) continue;
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.HASTE, 40, 1, false, false));
        }
    }

    @Override
    public void onEnd(MinecraftServer server) {
        LinkedUp.LOGGER.info("Haste Rush event ended");
    }
}
