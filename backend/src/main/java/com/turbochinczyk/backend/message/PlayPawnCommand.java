package com.turbochinczyk.backend.message;

/** Moves the pawn, or deploys it from the base when the pending roll is a six. */
public record PlayPawnCommand(String requestId, int pawnIndex) implements LobbyMessage {
}
