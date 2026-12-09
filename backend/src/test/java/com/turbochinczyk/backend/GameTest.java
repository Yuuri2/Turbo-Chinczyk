package com.turbochinczyk.backend;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {

    @Test
    void sixAllowsDeployingAPawnAndKeepsTheTurn() {
        Game game = new Game(Game.Turn.Blue);

        game.handleRoll(6);

        assertEquals(4, game.getAvailablePawnIndexes().size());
        game.deployPawn(0);

        assertEquals(0, game.getBoard().getPawnPosition(Game.Turn.Blue, 0));
        assertEquals(Game.Turn.Blue, game.getTurn());
        assertNull(game.getDiceRoll());
    }

    @Test
    void nonSixSkipsTurnAfterThreeFailedRollsWithoutPawnsOnTrack() {
        Game game = new Game(Game.Turn.Blue);

        game.handleRoll(3);
        game.handleRoll(2);
        assertEquals(Game.Turn.Blue, game.getTurn());
        game.handleRoll(3);

        assertEquals(Game.Turn.Yellow, game.getTurn());
        assertTrue(game.getAvailablePawnIndexes().isEmpty());
        assertThrows(IllegalStateException.class, () -> game.deployPawn(0));
    }

    @Test
    void sixGrantsAnotherRollAndOtherRollsPassTheTurn() {
        Game game = new Game(Game.Turn.Blue);
        game.handleRoll(6);
        game.deployPawn(0);

        game.handleRoll(2);
        game.movePawn(0);

        assertEquals(Game.Turn.Yellow, game.getTurn());
        assertEquals(2, game.getBoard().getPawnPosition(Game.Turn.Blue, 0));
    }

    @Test
    void landingOnAnOpponentCapturesItBackToBase() {
        Board board = new Board();
        board.deployPawn(Game.Turn.Blue, 0);
        board.movePawn(Game.Turn.Blue, 0, 6);
        board.movePawn(Game.Turn.Blue, 0, 6);
        board.movePawn(Game.Turn.Blue, 0, 1);

        board.deployPawn(Game.Turn.Yellow, 0);

        assertEquals(-1, board.getPawnPosition(Game.Turn.Blue, 0));
        assertEquals(13, board.getPawnPosition(Game.Turn.Yellow, 0));
    }

    @Test
    void returnSquareCapturesAnOpponentAtItsFinalDestination() {
        Board board = new Board();
        board.deployPawn(Game.Turn.Blue, 0);
        board.movePawn(Game.Turn.Blue, 0, 6);
        board.deployPawn(Game.Turn.Blue, 1);
        board.deployPawn(Game.Turn.Yellow, 0);
        board.movePawn(Game.Turn.Yellow, 0, 6);
        board.movePawn(Game.Turn.Yellow, 0, 6);
        board.movePawn(Game.Turn.Yellow, 0, 5);
        board.movePawn(Game.Turn.Yellow, 0, 6);
        board.movePawn(Game.Turn.Yellow, 0, 6);
        board.movePawn(Game.Turn.Yellow, 0, 6);
        board.movePawn(Game.Turn.Yellow, 0, 3);

        board.movePawn(Game.Turn.Yellow, 0, 1);

        assertEquals(-1, board.getPawnPosition(Game.Turn.Blue, 1));
        assertEquals(0, board.getPawnPosition(Game.Turn.Yellow, 0));
    }

    @Test
    void movementWrapsAroundTheTrack() {
        Board board = new Board();
        board.deployPawn(Game.Turn.Red, 0);
        board.movePawn(Game.Turn.Red, 0, 6);
        board.movePawn(Game.Turn.Red, 0, 6);
        board.movePawn(Game.Turn.Red, 0, 1);

        assertEquals(0, board.getPawnPosition(Game.Turn.Red, 0));
    }

    @Test
    void returnSquaresSendPawnsBackToTheirAssociatedStart() {
        for (Game.Turn color : Game.Turn.values()) {
            Board board = new Board();
            int start = startPosition(color);
            board.deployPawn(color, 0);

            board.movePawn(color, 0, 5);

            assertEquals(start, board.getPawnPosition(color, 0));
        }
    }

    @Test
    void eachBonusSquareJumpsOnceToTheNextBonusSquare() {
        for (Game.Turn color : Game.Turn.values()) {
            int start = startPosition(color);

            Board firstBonusBoard = new Board();
            firstBonusBoard.deployPawn(color, 0);
            firstBonusBoard.movePawn(color, 0, 3);
            assertEquals(
                    (start + 8) % Board.TRACK_SIZE,
                    firstBonusBoard.getPawnPosition(color, 0));

            Board secondBonusBoard = new Board();
            secondBonusBoard.deployPawn(color, 0);
            secondBonusBoard.movePawn(color, 0, 6);
            secondBonusBoard.movePawn(color, 0, 2);
            assertEquals(
                    (start + 16) % Board.TRACK_SIZE,
                    secondBonusBoard.getPawnPosition(color, 0));
        }
    }

    @Test
    void aPlayerCannotStackTheirPawnsOnTheStartingSpace() {
        Board board = new Board();
        board.deployPawn(Game.Turn.Blue, 0);

        assertFalse(board.getAvailablePawnIndexes(Game.Turn.Blue, 6).contains(1));
        assertThrows(
                IllegalStateException.class,
                () -> board.deployPawn(Game.Turn.Blue, 1));
    }

    @Test
    void invalidDiceRollsAreRejected() {
        Game game = new Game(Game.Turn.Blue);

        assertThrows(IllegalArgumentException.class, () -> game.handleRoll(0));
        assertThrows(IllegalArgumentException.class, () -> game.handleRoll(7));
    }

    private static int startPosition(Game.Turn color) {
        return switch (color) {
            case Blue -> 0;
            case Yellow -> 13;
            case Green -> 26;
            case Red -> 39;
        };
    }
}
