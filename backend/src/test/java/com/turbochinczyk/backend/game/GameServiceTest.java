package com.turbochinczyk.backend.game;

import com.turbochinczyk.backend.Lobby;
import com.turbochinczyk.backend.LobbyManager;
import com.turbochinczyk.backend.database.StatsRepository;
import com.turbochinczyk.backend.message.GameSnapshotMessage;
import com.turbochinczyk.backend.websocket.LobbyConnectionManager;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GameServiceTest {

    @Test
    void finishedGameIsRecordedOnceAndBroadcast() {
        LobbyManager lobbyManager = new LobbyManager();
        LobbyConnectionManager connections = mock(LobbyConnectionManager.class);
        StatsRepository stats = mock(StatsRepository.class);
        when(connections.connectedUserIds(any(Integer.class))).thenReturn(Set.of(1, 2));
        GameService service = new GameService(lobbyManager, connections, stats, 45, 8);
        Lobby lobby = startedLobby(lobbyManager);

        lobby.removeMember(2);
        service.publish(lobby);
        service.publish(lobby);

        verify(stats, times(1)).recordResult(List.of(1, 2));
        verify(connections, atLeastOnce()).broadcast(eq(lobby.getLobbyId()), any(GameSnapshotMessage.class));
    }

    @Test
    void playerWhoTimesOutIsPlayedAutomatically() {
        LobbyManager lobbyManager = new LobbyManager();
        LobbyConnectionManager connections = mock(LobbyConnectionManager.class);
        when(connections.connectedUserIds(any(Integer.class))).thenReturn(Set.of());
        GameService service = new GameService(
                lobbyManager, connections, mock(StatsRepository.class), 0, 0);
        Lobby lobby = startedLobby(lobbyManager);

        service.publish(lobby);

        // initial publish + at least one auto-play publish
        verify(connections, timeout(2000).atLeast(2))
                .broadcast(eq(lobby.getLobbyId()), any(GameSnapshotMessage.class));
        service.lobbyClosed(lobby.getLobbyId());
    }

    private static Lobby startedLobby(LobbyManager lobbyManager) {
        Lobby lobby = lobbyManager.createLobby("Test", 1, null, 4);
        lobby.addMember(1, "Alice");
        lobby.addMember(2, "Bob");
        lobby.setPlayerReady(1, true);
        lobby.setPlayerReady(2, true);
        lobby.startGame(1);
        return lobby;
    }
}
