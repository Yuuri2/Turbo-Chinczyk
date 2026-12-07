package com.turbochinczyk.backend.Tokens;

import com.turbochinczyk.backend.Game;

public class Player extends Token {
    private final Game.Turn color;
    private final int pawnIndex;

    public Player(Game.Turn color, int pawnIndex) {
        this.color = color;
        this.pawnIndex = pawnIndex;
    }

    public Game.Turn getColor() {
        return color;
    }

    public int getPawnIndex() {
        return pawnIndex;
    }
}
