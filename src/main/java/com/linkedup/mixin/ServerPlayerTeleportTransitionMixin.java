package com.linkedup.mixin;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameState;
import com.linkedup.game.Team;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;


@Mixin(ServerPlayer.class)
public class ServerPlayerTeleportTransitionMixin {
    private static final Set<UUID> FORCED_TELEPORT = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Long> LAST_PARTNER_TELEPORT_TICK = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int PARTNER_TELEPORT_COOLDOWN_TICKS = 60;

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/world/entity/Entity;", at = @At("HEAD"), cancellable = true)
    private void linkedUp$teleport(TeleportTransition transition, CallbackInfoReturnable<Entity> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;

        if (FORCED_TELEPORT.remove(player.getUUID())) return;

        if (LinkedUp.getGameStateManager() == null || LinkedUp.getTeamManager() == null) return;
        GameState state = LinkedUp.getGameStateManager().getCurrentState();
        if (state != GameState.GRACE && state != GameState.RUNNING) return;

        if (LinkedUp.getChainManager() == null || !LinkedUp.getChainManager().isChained(player.getUUID())) return;


        if (transition.newLevel() == player.level()) return;

        var partnerId = LinkedUp.getTeamManager().getPartner(player.getUUID());
        if (partnerId == null) return;
        ServerPlayer partner = player.level().getServer().getPlayerList().getPlayer(partnerId);
        if (partner == null) return;


        String dimKey = transition.newLevel().dimension().identifier().toString();
        if (dimKey.endsWith("the_nether") || dimKey.endsWith("the_end")) {
            Team team = LinkedUp.getTeamManager().getPlayerTeam(player.getUUID());
            if (team != null && team.isFull() && LinkedUp.getGameStateManager().tryMarkFirstTeamInDimension(dimKey, team.getId())) {
                String a = player.getName().getString();
                String b = partner.getName().getString();
                String dimFr = dimKey.endsWith("the_nether") ? "le Nether" : "l'End";
                Component msg = Component.literal(a + " & " + b + " sont entrés dans " + dimFr + " en premier.")
                        .withStyle(ChatFormatting.GOLD);
                for (ServerPlayer p : player.level().getServer().getPlayerList().getPlayers()) {
                    p.sendSystemMessage(msg);
                }
            }
        }

        long now = player.level().getGameTime();
        Long last = LAST_PARTNER_TELEPORT_TICK.get(player.getUUID());
        if (last != null && now - last < PARTNER_TELEPORT_COOLDOWN_TICKS) {
            return;
        }


        if (partner.level() == transition.newLevel() &&
                partner.isOnPortalCooldown() &&
                partner.position().distanceToSqr(transition.position()) < 9.0) {
            return;
        }


        FORCED_TELEPORT.add(partner.getUUID());
        TeleportTransition partnerTransition = new TeleportTransition(
                transition.newLevel(),
                transition.position(),
                partner.getDeltaMovement(),
                partner.getYRot(),
                partner.getXRot(),
                Set.of(),
                transition.postTeleportTransition()
        );
        partner.teleport(partnerTransition);
        partner.setPortalCooldown(120);
        LAST_PARTNER_TELEPORT_TICK.put(player.getUUID(), now);
    }
}
