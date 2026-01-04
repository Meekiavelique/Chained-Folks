package com.linkedup.command;

import com.linkedup.LinkedUp;
import com.linkedup.game.GameStateManager;
import com.linkedup.game.ReviveManager;
import com.linkedup.game.TeamManager;
import com.linkedup.network.ClientModsQueryService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class ModCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        dispatcher.register(Commands.literal("linkedup")
                .then(Commands.literal("revive")
                        .requires(source -> hasAdminPermission(source))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ModCommands::revivePlayer)))


                .then(Commands.literal("setteam")
                        .requires(source -> hasAdminPermission(source))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("teamId", IntegerArgumentType.integer(1, 12))
                                        .executes(ModCommands::setPlayerTeam))))


                .then(Commands.literal("clearteam")
                        .requires(source -> hasAdminPermission(source))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ModCommands::clearPlayerTeam)))


                .then(Commands.literal("restartgame")
                        .requires(source -> hasAdminPermission(source))
                        .executes(ModCommands::restartGame))


                .then(Commands.literal("endgame")
                        .requires(source -> hasAdminPermission(source))
                        .executes(ModCommands::endGame))


                .then(Commands.literal("heal")
                        .requires(source -> hasAdminPermission(source))
                        .then(Commands.argument("player", EntityArgument.players())
                                .executes(ModCommands::healPlayers)))


                .then(Commands.literal("togglepvp")
                        .requires(source -> hasAdminPermission(source))
                        .executes(ModCommands::togglePvp))


                .then(Commands.literal("event")
                        .requires(source -> hasAdminPermission(source))
                        .then(Commands.argument("eventName", StringArgumentType.word())
                                .executes(ModCommands::triggerEvent)))

                .then(Commands.literal("mods")
                        .requires(source -> hasAdminPermission(source))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ModCommands::getPlayerMods)))
        );
    }

    private static boolean hasAdminPermission(CommandSourceStack source) {
        var entity = source.getEntity();
        if (entity instanceof ServerPlayer player) {
            return source.getServer().getPlayerList().isOp(player.nameAndId());
        }
        return !source.isPlayer();
    }

    private static int revivePlayer(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = EntityArgument.getPlayer(context, "player");
            ReviveManager reviveManager = LinkedUp.getReviveManager();

            if (reviveManager == null) {
                context.getSource().sendFailure(Component.literal("ReviveManager not initialized"));
                return 0;
            }

            if (!reviveManager.isPlayerDowned(player.getUUID())) {
                context.getSource().sendFailure(Component.literal(player.getName().getString() + " is not downed"));
                return 0;
            }

            reviveManager.forceRevive(player);
            context.getSource().sendSuccess(() -> Component.literal("Revived " + player.getName().getString()), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int setPlayerTeam(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = EntityArgument.getPlayer(context, "player");
            int teamId = IntegerArgumentType.getInteger(context, "teamId");
            TeamManager teamManager = LinkedUp.getTeamManager();

            if (teamManager == null) {
                context.getSource().sendFailure(Component.literal("TeamManager not initialized"));
                return 0;
            }


            teamManager.leaveTeam(player.getUUID());


            boolean success = teamManager.joinTeam(player.getUUID(), teamId);

            if (success) {
                context.getSource().sendSuccess(() ->
                        Component.literal("Moved " + player.getName().getString() + " to team " + teamId), true);
                return 1;
            } else {
                context.getSource().sendFailure(Component.literal("Failed to join team " + teamId + " (may be full)"));
                return 0;
            }
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int clearPlayerTeam(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = EntityArgument.getPlayer(context, "player");
            TeamManager teamManager = LinkedUp.getTeamManager();

            if (teamManager == null) {
                context.getSource().sendFailure(Component.literal("TeamManager not initialized"));
                return 0;
            }

            teamManager.leaveTeam(player.getUUID());
            context.getSource().sendSuccess(() ->
                    Component.literal("Removed " + player.getName().getString() + " from their team"), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int restartGame(CommandContext<CommandSourceStack> context) {
        try {
            GameStateManager gameStateManager = LinkedUp.getGameStateManager();

            if (gameStateManager == null) {
                context.getSource().sendFailure(Component.literal("GameStateManager not initialized"));
                return 0;
            }

            gameStateManager.restartGame();
            context.getSource().sendSuccess(() -> Component.literal("Game restarted to WAITING state"), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int endGame(CommandContext<CommandSourceStack> context) {
        try {
            GameStateManager gameStateManager = LinkedUp.getGameStateManager();

            if (gameStateManager == null) {
                context.getSource().sendFailure(Component.literal("GameStateManager not initialized"));
                return 0;
            }

            gameStateManager.forceEndGame();
            context.getSource().sendSuccess(() -> Component.literal("Game force-ended"), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int healPlayers(CommandContext<CommandSourceStack> context) {
        try {
            Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "player");

            for (ServerPlayer player : players) {
                player.setHealth(player.getMaxHealth());
                player.getFoodData().setFoodLevel(20);
                player.getFoodData().setSaturation(20.0f);
            }

            int count = players.size();
            context.getSource().sendSuccess(() ->
                    Component.literal("Healed " + count + " player(s)"), true);
            return count;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int togglePvp(CommandContext<CommandSourceStack> context) {
        try {
            GameStateManager gameStateManager = LinkedUp.getGameStateManager();

            if (gameStateManager == null) {
                context.getSource().sendFailure(Component.literal("GameStateManager not initialized"));
                return 0;
            }

            boolean newState = gameStateManager.togglePvp();
            context.getSource().sendSuccess(() ->
                    Component.literal("PVP " + (newState ? "enabled" : "disabled")), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int triggerEvent(CommandContext<CommandSourceStack> context) {
        try {
            String eventName = StringArgumentType.getString(context, "eventName");
            var eventManager = LinkedUp.getGameEventManager();

            if (eventManager == null) {
                context.getSource().sendFailure(Component.literal("GameEventManager not initialized"));
                return 0;
            }

            var server = context.getSource().getServer();
            long gameTime = server.overworld().getGameTime();


            if (!eventManager.getEventNames().contains(eventName)) {
                context.getSource().sendFailure(Component.literal("Unknown event: " + eventName +
                        ". Available events: " + String.join(", ", eventManager.getEventNames())));
                return 0;
            }

            eventManager.forceStartEvent(server, gameTime, eventName);
            context.getSource().sendSuccess(() ->
                    Component.literal("Triggered event: " + eventName), true);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }

    private static int getPlayerMods(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer requester = context.getSource().getPlayerOrException();
            ServerPlayer target = EntityArgument.getPlayer(context, "player");
            ClientModsQueryService.request(requester, target);
            return 1;
        } catch (Exception e) {
            context.getSource().sendFailure(Component.literal("Error: " + e.getMessage()));
            return 0;
        }
    }
}
