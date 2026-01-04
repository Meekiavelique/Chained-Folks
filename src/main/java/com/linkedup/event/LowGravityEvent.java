package com.linkedup.event;

import com.linkedup.LinkedUp;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

public class LowGravityEvent extends GameEvent {

    public LowGravityEvent() {
        super(
                "Low Gravity",
                "LOW GRAVITY",
                "Floaty jumps for everyone.",
                2400,
                0xAAAAFF,
                1
        );
    }

    @Override
    public void onStart(MinecraftServer server) {
        LinkedUp.LOGGER.info("Low Gravity event started");
    }

    @Override
    public void onTick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator() || player.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) continue;
            player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 60, 1, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        }
    }

    @Override
    public void onEnd(MinecraftServer server) {
        LinkedUp.LOGGER.info("Low Gravity event ended");
    }
}

