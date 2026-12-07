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
    void nonSixSkipsTurnWhenNoPawnCanMove() {
        Game game = new Game(Game.Turn.Blue);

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
    void movementWrapsAroundTheTrack() {
        Board board = new Board();
        board.deployPawn(Game.Turn.Red, 0);
        board.movePawn(Game.Turn.Red, 0, 6);
        board.movePawn(Game.Turn.Red, 0, 6);
        board.movePawn(Game.Turn.Red, 0, 1);

        assertEquals(0, board.getPawnPosition(Game.Turn.Red, 0));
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
}
