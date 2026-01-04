package com.linkedup.event;

import com.linkedup.LinkedUp;
import com.linkedup.game.ChainManager;
import net.minecraft.server.MinecraftServer;

public class ShortLeashEvent extends GameEvent {

    private static final int ORIGINAL_MAX_DISTANCE = 7;
    private static final int SHORT_LEASH_DISTANCE = 3;

    public ShortLeashEvent() {
        super(
                "Short Leash",
                "SHORT LEASH",
                "Stay close!",
                3600,
                0xFFAA00,
                3
        );
    }

    @Override
    public void onStart(MinecraftServer server) {
        ChainManager chainManager = LinkedUp.getChainManager();
        if (chainManager != null) {
            chainManager.setMaxDistance(SHORT_LEASH_DISTANCE);
        }
        LinkedUp.LOGGER.info("Short Leash event started - chain distance reduced to {} blocks", SHORT_LEASH_DISTANCE);
    }

    @Override
    public void onTick(MinecraftServer server) {

    }

    @Override
    public void onEnd(MinecraftServer server) {
        ChainManager chainManager = LinkedUp.getChainManager();
        if (chainManager != null) {
            chainManager.setMaxDistance(ORIGINAL_MAX_DISTANCE);
        }
        LinkedUp.LOGGER.info("Short Leash event ended - chain distance restored to {} blocks", ORIGINAL_MAX_DISTANCE);
    }
}
