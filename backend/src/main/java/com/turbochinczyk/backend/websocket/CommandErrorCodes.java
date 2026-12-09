package com.turbochinczyk.backend.websocket;

public final class CommandErrorCodes {
    public static final String MALFORMED_MESSAGE = "MALFORMED_MESSAGE";
    public static final String UNSUPPORTED_COMMAND = "UNSUPPORTED_COMMAND";
    public static final String LOBBY_RULE_VIOLATION = "LOBBY_RULE_VIOLATION";
    public static final String GAME_RULE_VIOLATION = "GAME_RULE_VIOLATION";
    public static final String NOT_YOUR_TURN = "NOT_YOUR_TURN";

    private CommandErrorCodes() {
    }
}
