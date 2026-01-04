package com.linkedup.game;

public enum GameState {
    IDLE,
    WAITING,
    GRACE,
    RUNNING,
    ENDED;

    public static GameState byId(int id) {
        GameState[] values = values();
        if (id < 0 || id >= values.length) {
            return WAITING;
        }
        return values[id];
    }
}
