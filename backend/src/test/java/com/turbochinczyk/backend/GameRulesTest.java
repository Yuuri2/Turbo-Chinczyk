package com.turbochinczyk.backend;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.turbochinczyk.backend.Game.Turn.Blue;
import static com.turbochinczyk.backend.Game.Turn.Green;
import static com.turbochinczyk.backend.Game.Turn.Yellow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameRulesTest {

    @Test
    void pawnEntersHomeAfterAFullLap() {
        Board board = new Board();
        board.placePawn(Blue, 0, 50);

        board.movePawn(Blue, 0, 3);

        assertEquals(53, board.getPawnProgress(Blue, 0));
        assertTrue(board.isInHome(Blue, 0));
        assertEquals(-1, board.getPawnPosition(Blue, 0));
    }

    @Test
    void pawnCannotOvershootHome() {
        Board board = new Board();
        board.placePawn(Blue, 0, 54);

        assertFalse(board.getAvailablePawnIndexes(Blue, 3).contains(0));
        assertTrue(board.getAvailablePawnIndexes(Blue, 1).contains(0));
        assertThrows(IllegalStateException.class, () -> board.movePawn(Blue, 0, 2));
    }

    @Test
    void pawnsCannotStackInHome() {
        Board board = new Board();
        board.placePawn(Blue, 0, 55);
        board.placePawn(Blue, 1, 51);

        assertFalse(board.getAvailablePawnIndexes(Blue, 4).contains(1));
        assertTrue(board.getAvailablePawnIndexes(Blue, 3).contains(1));
    }

    @Test
    void homePawnsAreNotCapturedByOpponentsOnTheSameTrackIndex() {
        Board board = new Board();
        board.placePawn(Blue, 0, 52);

        board.placePawn(Yellow, 0, 39); // track index 0, Blue's start

        assertEquals(52, board.getPawnProgress(Blue, 0));
    }

    @Test
    void bonusJumpNeverCarriesAPawnPastItsHomeEntrance() {
        Board board = new Board();
        board.placePawn(Blue, 0, 42);

        board.movePawn(Blue, 0, 5); // lands on 47 whose jump leads to 3 (past home)

        assertEquals(47, board.getPawnProgress(Blue, 0));
    }

    @Test
    void twoPlayerGameAlternatesBetweenOnlyActiveColours() {
        Game game = new Game(List.of(Blue, Green), Blue);

        failThreeRolls(game);
        assertEquals(Green, game.getTurn());
        failThreeRolls(game);
        assertEquals(Blue, game.getTurn());
    }

    @Test
    void bringingTheLastPawnHomeEndsATwoPlayerGame() {
        Game game = new Game(List.of(Blue, Green), Blue);
        Board board = game.getBoard();
        board.placePawn(Blue, 0, 55);
        board.placePawn(Blue, 1, 54);
        board.placePawn(Blue, 2, 53);
        board.placePawn(Blue, 3, 51);

        game.handleRoll(1);
        game.movePawn(3);

        assertEquals(Game.Status.FINISHED, game.getStatus());
        assertEquals(List.of(Blue, Green), game.getRanking());
        assertThrows(IllegalStateException.class, () -> game.handleRoll(2));
    }

    @Test
    void finishedPlayerIsSkippedWhileOthersContinue() {
        Game game = new Game(List.of(Blue, Yellow, Green), Blue);
        Board board = game.getBoard();
        board.placePawn(Blue, 0, 55);
        board.placePawn(Blue, 1, 54);
        board.placePawn(Blue, 2, 53);
        board.placePawn(Blue, 3, 46);

        game.handleRoll(6);
        game.movePawn(3);

        assertEquals(Game.Status.PLAYING, game.getStatus());
        assertEquals(Yellow, game.getTurn());
        failThreeRolls(game);
        assertEquals(Green, game.getTurn());
        failThreeRolls(game);
        assertEquals(Yellow, game.getTurn());
    }

    @Test
    void forfeitOfTheOnlyOpponentEndsTheGame() {
        Game game = new Game(List.of(Blue, Green), Blue);

        game.forfeit(Green);

        assertEquals(Game.Status.FINISHED, game.getStatus());
        assertEquals(List.of(Blue, Green), game.getRanking());
    }

    @Test
    void forfeitOnTurnPassesTheTurn() {
        Game game = new Game(List.of(Blue, Yellow, Green), Blue);

        game.forfeit(Blue);

        assertEquals(Game.Status.PLAYING, game.getStatus());
        assertEquals(Yellow, game.getTurn());
        assertNull(game.getDiceRoll());
    }

    @Test
    void autoPlayRollsThenPlaysAnAvailablePawn() {
        Game game = new Game(List.of(Blue, Green), Blue);
        game.getBoard().placePawn(Blue, 0, 10);

        game.autoPlay(); // roll
        Integer roll = game.getDiceRoll();
        if (roll != null) {
            game.autoPlay(); // move
            assertNull(game.getDiceRoll());
            assertEquals(10 + roll, game.getBoard().getPawnProgress(Blue, 0) - specialOffset(game));
        }
    }

    @Test
    void snapshotExposesPawnProgressPerPlayingColour() {
        Game game = new Game(List.of(Blue, Green), Blue);
        game.handleRoll(6);
        game.deployPawn(2);

        Game.GameSnapshot snapshot = game.snapshot();

        assertEquals(List.of(Blue, Green), snapshot.colors());
        assertEquals(List.of(-1, -1, 0, -1), snapshot.pawns().get(Blue));
        assertEquals(6, snapshot.lastRoll());
        assertEquals(1, snapshot.rollNumber());
        assertFalse(snapshot.pawns().containsKey(Yellow));
    }

    private static void failThreeRolls(Game game) {
        for (int attempt = 0; attempt < Game.ROLLS_WITHOUT_PAWNS_ON_TRACK; attempt++) {
            game.handleRoll(2);
        }
    }

    /** Pawn at progress 10 + roll 1..6 lands on 11..16; only 16 (track 16) is a bonus square (+5). */
    private static int specialOffset(Game game) {
        return game.getBoard().getPawnProgress(Blue, 0) == 21 ? 5 : 0;
    }
}
