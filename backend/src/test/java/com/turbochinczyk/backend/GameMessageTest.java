package com.turbochinczyk.backend;

import com.turbochinczyk.backend.message.GameSnapshotMessage;
import com.turbochinczyk.backend.message.LobbyMessage;
import com.turbochinczyk.backend.message.PlayPawnCommand;
import com.turbochinczyk.backend.message.RollDiceCommand;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameMessageTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void gameCommandsAreParsedFromJson() {
        LobbyMessage roll = mapper.readValue(
                "{\"type\":\"ROLL_DICE\",\"requestId\":\"r1\"}", LobbyMessage.class);
        LobbyMessage play = mapper.readValue(
                "{\"type\":\"PLAY_PAWN\",\"requestId\":\"r2\",\"pawnIndex\":3}", LobbyMessage.class);

        assertEquals("r1", assertInstanceOf(RollDiceCommand.class, roll).requestId());
        assertEquals(3, assertInstanceOf(PlayPawnCommand.class, play).pawnIndex());
    }

    @Test
    void gameSnapshotSerializesBoardAndSeats() {
        Lobby lobby = new Lobby(1, "Test lobby", 1, null, 4);
        lobby.addMember(1, "Alice");
        lobby.addMember(2, "Bob");
        lobby.setPlayerReady(1, true);
        lobby.setPlayerReady(2, true);
        lobby.startGame(1);

        String json = mapper.writeValueAsString(
                (LobbyMessage) GameSnapshotMessage.of(lobby.gameState().orElseThrow()));

        assertTrue(json.contains("\"type\":\"GAME_SNAPSHOT\""));
        assertTrue(json.contains("\"Blue\":[-1,-1,-1,-1]"));
        assertTrue(json.contains("\"username\":\"Alice\""));
        assertTrue(json.contains("\"status\":\"PLAYING\""));
    }
}
