package com.linkedup.game;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.*;


public final class GameStateSavedData extends SavedData {
    public static final String ID = "linkedup_gamestate";

    private static final Codec<GameState> GAME_STATE_CODEC =
            Codec.STRING.xmap(GameState::valueOf, GameState::name);
    private static final Codec<UUID> UUID_CODEC =
            Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public static final Codec<GameStateSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GAME_STATE_CODEC.fieldOf("CurrentState").forGetter(d -> d.currentState),
            Codec.INT.fieldOf("GraceTicksRemaining").forGetter(d -> d.graceTicksRemaining),
            Codec.BOOL.fieldOf("KeepInventoryBefore").forGetter(d -> d.keepInventoryBefore),
            Codec.INT.fieldOf("WinningTeamId").forGetter(d -> d.winningTeamId),
            Codec.BOOL.optionalFieldOf("HasTriggeredWin", false).forGetter(d -> d.hasTriggeredWin),
            Codec.BOOL.optionalFieldOf("DoImmediateRespawnBefore", false).forGetter(d -> d.doImmediateRespawnBefore),
            Codec.BOOL.optionalFieldOf("PvpEnabled", true).forGetter(d -> d.pvpEnabled),
            Codec.unboundedMap(Codec.STRING, Codec.INT)
                    .optionalFieldOf("FirstTeamInDimension", Map.of())
                    .forGetter(d -> d.firstTeamInDimension),
            Codec.list(UUID_CODEC)
                    .optionalFieldOf("EliminatedPlayers", List.of())
                    .forGetter(d -> new ArrayList<>(d.eliminatedPlayers))
    ).apply(instance, GameStateSavedData::new));

    public static final SavedDataType<GameStateSavedData> TYPE =
            new SavedDataType<>(ID, GameStateSavedData::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    GameState currentState;
    int graceTicksRemaining;
    boolean keepInventoryBefore;
    int winningTeamId;
    boolean hasTriggeredWin;
    boolean doImmediateRespawnBefore;
    boolean pvpEnabled;
    Map<String, Integer> firstTeamInDimension;
    Set<UUID> eliminatedPlayers;

    public GameStateSavedData() {
        this(GameState.WAITING, 0, false, -1, false, false, true, Map.of(), List.of());
    }

    private GameStateSavedData(
            GameState currentState,
            int graceTicksRemaining,
            boolean keepInventoryBefore,
            int winningTeamId,
            boolean hasTriggeredWin,
            boolean doImmediateRespawnBefore,
            boolean pvpEnabled,
            Map<String, Integer> firstTeamInDimension,
            List<UUID> eliminatedPlayers
    ) {
        this.currentState = currentState;
        this.graceTicksRemaining = graceTicksRemaining;
        this.keepInventoryBefore = keepInventoryBefore;
        this.winningTeamId = winningTeamId;
        this.hasTriggeredWin = hasTriggeredWin;
        this.doImmediateRespawnBefore = doImmediateRespawnBefore;
        this.pvpEnabled = pvpEnabled;
        this.firstTeamInDimension = new HashMap<>(firstTeamInDimension);
        this.eliminatedPlayers = new HashSet<>(eliminatedPlayers);
    }
}
