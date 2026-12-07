package com.turbochinczyk.backend;

import java.util.List;
import java.util.Objects;

public class Game {

    public enum Turn {
        Red,
        Blue,
        Yellow,
        Green;

        private static final Turn[] TURNS = values();

        public Turn next() {
            return TURNS[(ordinal() + 1) % TURNS.length];
        }

        public static Turn random() {
            return TURNS[(int) (Math.random() * TURNS.length)];
        }
    }

    private final Board board;
    private Turn turn;
    private Integer diceRoll;

    public Game() {
        this(Turn.random());
    }

    public Game(Turn startingTurn) {
        this.board = new Board();
        this.turn = Objects.requireNonNull(startingTurn, "Starting turn must not be null");
    }

    public static Game initializeGame() {
        return new Game();
    }

    public static int rollDice() {
        return (int) (Math.random() * 6) + 1;
    }

    public synchronized int roll() {
        int roll = rollDice();
        handleRoll(roll);
        return roll;
    }

    public synchronized void handleRoll(int roll) {
        if (diceRoll != null) {
            throw new IllegalStateException("You must move or deploy a pawn before rolling again");
        }
        if (roll < 1 || roll > 6) {
            throw new IllegalArgumentException("Dice roll must be between 1 and 6");
        }

        if (board.getAvailablePawnIndexes(turn, roll).isEmpty()) {
            if (roll != 6) {
                nextTurn();
            }
            return;
        }
        diceRoll = roll;
    }

    public synchronized void movePawn(int pawnIndex) {
        int roll = requirePendingRoll();
        if (!board.getAvailablePawnIndexes(turn, roll).contains(pawnIndex)
                || board.getPawnPosition(turn, pawnIndex) == -1) {
            throw new IllegalStateException("That pawn cannot move with the current roll");
        }

        board.movePawn(turn, pawnIndex, roll);
        completeAction(roll);
    }

    public synchronized void deployPawn(int pawnIndex) {
        int roll = requirePendingRoll();
        if (roll != 6
                || !board.getAvailablePawnIndexes(turn, roll).contains(pawnIndex)
                || board.getPawnPosition(turn, pawnIndex) != -1) {
            throw new IllegalStateException("A pawn can only be deployed with a six");
        }

        board.deployPawn(turn, pawnIndex);
        completeAction(roll);
    }

    public synchronized Turn getTurn() {
        return turn;
    }

    public synchronized Integer getDiceRoll() {
        return diceRoll;
    }

    public synchronized List<Integer> getAvailablePawnIndexes() {
        return diceRoll == null
                ? List.of()
                : board.getAvailablePawnIndexes(turn, diceRoll);
    }

    public Board getBoard() {
        return board;
    }

    public synchronized void nextTurn() {
        turn = turn.next();
        diceRoll = null;
    }

    private int requirePendingRoll() {
        if (diceRoll == null) {
            throw new IllegalStateException("Roll the dice before moving a pawn");
        }
        return diceRoll;
    }

    private void completeAction(int roll) {
        diceRoll = null;
        if (roll != 6) {
            nextTurn();
        }
    }
}
