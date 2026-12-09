package com.turbochinczyk.backend;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LobbyTest {

    @Test
    void newLobbyStartsWaitingAndHasNoMembers() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 4);

        assertEquals(Lobby.LobbyStatus.WAITING, lobby.getStatus());
        assertEquals(0, lobby.getPlayerCount());
        assertTrue(lobby.isJoinable());
    }

    @Test
    void membersCanJoinUntilLobbyReachesCapacity() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 2);

        lobby.addMember(1, "Alice");
        lobby.addMember(2, "Bob");

        assertEquals(2, lobby.getPlayerCount());
        assertFalse(lobby.isJoinable());
    }

    @Test
    void joiningFullLobbyIsRejected() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 1);
        lobby.addMember(1, "Alice");

        assertThrows(
                IllegalStateException.class,
                () -> lobby.addMember(2, "Bob"));
    }

    @Test
    void joiningExistingMemberIsIdempotent() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 2);
        lobby.addMember(1, "Alice");

        lobby.addMember(1, "Alice");

        assertEquals(1, lobby.getPlayerCount());
        assertTrue(lobby.hasMember(1));
    }

    @Test
    void snapshotReportsHttpCreatedMembersAsOffline() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 2);
        lobby.addMember(1, "Alice");

        Lobby.PlayerSnapshot player = lobby.snapshot().players().getFirst();

        assertEquals(1, player.userId());
        assertEquals("Alice", player.username());
        assertFalse(player.online());
    }

    @Test
    void passwordIsKeptPrivateAndValidatedInMemory() {
        Lobby lobby = new Lobby(1, "Private lobby", 1, "secret", 4);

        assertTrue(lobby.isPasswordProtected());
        assertTrue(lobby.hasCorrectPassword("secret"));
        assertFalse(lobby.hasCorrectPassword("wrong"));
        assertFalse(lobby.snapshot().toString().contains("secret"));
    }

    @Test
    void blankPasswordCreatesPublicLobby() {
        Lobby lobby = new Lobby(1, "Public lobby", 1, "  ", 4);

        assertFalse(lobby.isPasswordProtected());
        assertTrue(lobby.hasCorrectPassword(null));
    }

    @Test
    void hostCanStartGameWithTwoReadyPlayers() {
        Lobby lobby = twoReadyPlayers();

        lobby.startGame(1);

        assertEquals(Lobby.LobbyStatus.PLAYING, lobby.getStatus());
        Lobby.GameState state = lobby.gameState().orElseThrow();
        assertEquals(List.of(Game.Turn.Blue, Game.Turn.Green), state.game().colors());
        assertEquals(1, state.seats().get(0).userId());
        assertEquals(Game.Turn.Blue, state.seats().get(0).color());
    }

    @Test
    void gameNeedsAtLeastTwoPlayers() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 4);
        lobby.addMember(1, "Alice");
        lobby.setPlayerReady(1, true);

        assertThrows(IllegalStateException.class, () -> lobby.startGame(1));
    }

    @Test
    void nonHostCannotStartGame() {
        Lobby lobby = twoReadyPlayers();

        assertThrows(
                IllegalStateException.class,
                () -> lobby.startGame(2));
    }

    @Test
    void onlyThePlayerOnTurnCanRoll() {
        Lobby lobby = twoReadyPlayers();
        lobby.startGame(1);
        int onTurn = lobby.userOnTurn().orElseThrow();
        int other = onTurn == 1 ? 2 : 1;

        assertThrows(Lobby.NotYourTurnException.class, () -> lobby.rollDice(other));
        lobby.rollDice(onTurn);
    }

    @Test
    void leavingDuringGameForfeitsAndFinishesTwoPlayerGameOnce() {
        Lobby lobby = twoReadyPlayers();
        lobby.startGame(1);

        lobby.removeMember(2);

        assertEquals(Lobby.LobbyStatus.FINISHED, lobby.getStatus());
        assertEquals(List.of(1, 2), lobby.takeResults().orElseThrow());
        assertTrue(lobby.takeResults().isEmpty());
    }

    @Test
    void lobbyCapacityIsLimitedToFour() {
        assertThrows(IllegalArgumentException.class,
                () -> new Lobby(1, "Test lobby", 1, null, 5));
    }

    private static Lobby twoReadyPlayers() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 4);
        lobby.addMember(1, "Alice");
        lobby.addMember(2, "Bob");
        lobby.setPlayerReady(1, true);
        lobby.setPlayerReady(2, true);
        return lobby;
    }

    @Test
    void allMembersMustBeReadyBeforeStarting() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 4);
        lobby.addMember(1, "Alice");
        lobby.addMember(2, "Bob");

        assertThrows(
                IllegalStateException.class,
                () -> lobby.startGame(1));

        lobby.setPlayerReady(1, true);
        lobby.setPlayerReady(2, true);
        lobby.startGame(1);

        assertEquals(Lobby.LobbyStatus.PLAYING, lobby.getStatus());
    }

    @Test
    void readinessIsIncludedInSnapshot() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 4);
        lobby.addMember(1, "Alice");
        lobby.setPlayerReady(1, true);

        assertTrue(lobby.snapshot().players().getFirst().ready());
    }

    @Test
    void snapshotsCanReportConnectedMembers() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 4);
        lobby.addMember(1, "Alice");

        assertTrue(lobby.snapshot(java.util.Set.of(1)).players().getFirst().online());
        assertFalse(lobby.snapshot().players().getFirst().online());
    }
}
