package com.linkedup.network.packet;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import com.linkedup.util.ToastUtil;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;


public record StartGameC2SPacket() implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StartGameC2SPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(LinkedUp.MOD_ID, "start_game"));

    public static final StreamCodec<ByteBuf, StartGameC2SPacket> CODEC = new StreamCodec<>() {
        @Override
        public StartGameC2SPacket decode(ByteBuf buf) {
            return new StartGameC2SPacket();
        }

        @Override
        public void encode(ByteBuf buf, StartGameC2SPacket packet) {

        }
    };

    public static void handle(StartGameC2SPacket packet, ServerPlayNetworking.Context context) {
        context.server().execute(() -> {

            var player = context.player();
            if (!context.server().getPlayerList().isOp(player.nameAndId())) {
                ToastUtil.sendToast(context.player(), Component.literal("You need operator permissions to start the game!"));
                return;
            }


            if (LinkedUp.getGameStateManager() == null || LinkedUp.getTeamManager() == null) {
                ToastUtil.sendToast(context.player(), Component.literal("Game systems not initialized!"));
                return;
            }

            if (!LinkedUp.getGameStateManager().canStartGame()) {
                ToastUtil.sendToast(context.player(), Component.literal("Cannot start game: Teams must be complete and player count must be even!"));
                return;
            }


            LinkedUp.LOGGER.info("Player {} is starting the game", context.player().getName().getString());
            LinkedUp.getGameStateManager().transitionTo(GameState.GRACE);
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
