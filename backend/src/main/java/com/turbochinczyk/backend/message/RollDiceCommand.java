package com.turbochinczyk.backend.message;

public record RollDiceCommand(String requestId) implements LobbyMessage {
}
