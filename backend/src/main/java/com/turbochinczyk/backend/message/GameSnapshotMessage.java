package com.turbochinczyk.backend.message;

import com.turbochinczyk.backend.Game;
import com.turbochinczyk.backend.Lobby;

import java.util.List;

public record GameSnapshotMessage(Game.GameSnapshot game, List<Lobby.Seat> seats)
        implements LobbyMessage {

    public static GameSnapshotMessage of(Lobby.GameState state) {
        return new GameSnapshotMessage(state.game(), state.seats());
    }
}
