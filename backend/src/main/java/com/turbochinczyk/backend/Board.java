package com.turbochinczyk.backend;

import com.turbochinczyk.backend.Tokens.EmptySpace;
import com.turbochinczyk.backend.Tokens.Player;
import com.turbochinczyk.backend.Tokens.Token;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

public class Board {
    public static final int TRACK_SIZE = 52;
    public static final int PAWNS_PER_PLAYER = 4;

    private final Token[] boardSpaces = new Token[TRACK_SIZE];
    private final EnumMap<Game.Turn, List<Player>> pawnsByColor =
            new EnumMap<>(Game.Turn.class);
    private final int[][] pawnPositions = new int[Game.Turn.values().length][PAWNS_PER_PLAYER];

    public Board() {
        initializeBoard();
    }

    public Token getBoardToken(int index) {
        checkTrackIndex(index);
        return boardSpaces[index];
    }

    public int getPawnPosition(Game.Turn color, int pawnIndex) {
        checkPawnIndex(pawnIndex);
        return pawnPositions[color.ordinal()][pawnIndex];
    }

    public List<Integer> getPawnPositions(Game.Turn color) {
        List<Integer> positions = new ArrayList<>(PAWNS_PER_PLAYER);
        for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
            positions.add(getPawnPosition(color, pawnIndex));
        }
        return List.copyOf(positions);
    }

    List<Integer> getAvailablePawnIndexes(Game.Turn color, int steps) {
        if (steps < 1 || steps > 6) {
            throw new IllegalArgumentException("Dice roll must be between 1 and 6");
        }

        List<Integer> available = new ArrayList<>();
        for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
            int position = getPawnPosition(color, pawnIndex);
            if (position == -1) {
                if (steps == 6 && canOccupy(startPosition(color), color, -1)) {
                    available.add(pawnIndex);
                }
            } else if (canOccupy(
                    resolveDestination((position + steps) % TRACK_SIZE), color, pawnIndex)) {
                available.add(pawnIndex);
            }
        }
        return List.copyOf(available);
    }

    void deployPawn(Game.Turn color, int pawnIndex) {
        checkPawnIndex(pawnIndex);
        if (getPawnPosition(color, pawnIndex) != -1) {
            throw new IllegalStateException("Pawn is already on the board");
        }
        int startPosition = startPosition(color);
        if (!canOccupy(startPosition, color, -1)) {
            throw new IllegalStateException("Your pawn already occupies the starting space");
        }

        occupy(color, pawnIndex, startPosition);
    }

    void movePawn(Game.Turn color, int pawnIndex, int steps) {
        checkPawnIndex(pawnIndex);
        if (steps < 1 || steps > 6) {
            throw new IllegalArgumentException("Dice roll must be between 1 and 6");
        }

        int position = getPawnPosition(color, pawnIndex);
        if (position == -1) {
            throw new IllegalStateException("Pawn must be deployed before it can move");
        }
        int destination = resolveDestination((position + steps) % TRACK_SIZE);
        if (!canOccupy(destination, color, pawnIndex)) {
            throw new IllegalStateException("Your pawn already occupies the destination");
        }

        boardSpaces[position] = new EmptySpace();
        pawnPositions[color.ordinal()][pawnIndex] = -1;
        occupy(color, pawnIndex, destination);
    }

    private void occupy(Game.Turn color, int pawnIndex, int destination) {
        Token destinationToken = boardSpaces[destination];
        if (destinationToken instanceof Player capturedPawn) {
            pawnPositions[capturedPawn.getColor().ordinal()][capturedPawn.getPawnIndex()] = -1;
        }

        Player pawn = pawnsByColor.get(color).get(pawnIndex);
        boardSpaces[destination] = pawn;
        pawnPositions[color.ordinal()][pawnIndex] = destination;
    }

    private boolean canOccupy(int position, Game.Turn color, int movingPawnIndex) {
        Token token = boardSpaces[position];
        return !(token instanceof Player pawn
                && pawn.getColor() == color
                && pawn.getPawnIndex() != movingPawnIndex);
    }

    private static int startPosition(Game.Turn color) {
        return switch (color) {
            case Blue -> 0;
            case Yellow -> 13;
            case Green -> 26;
            case Red -> 39;
        };
    }

    private static int resolveDestination(int position) {
        return switch (position) {
            case 5 -> 0;
            case 18 -> 13;
            case 31 -> 26;
            case 44 -> 39;
            case 3 -> 8;
            case 8 -> 16;
            case 16 -> 21;
            case 21 -> 29;
            case 29 -> 34;
            case 34 -> 42;
            case 42 -> 47;
            case 47 -> 3;
            default -> position;
        };
    }

    private void initializeBoard() {
        for (int index = 0; index < TRACK_SIZE; index++) {
            boardSpaces[index] = new EmptySpace();
        }
        for (Game.Turn color : Game.Turn.values()) {
            List<Player> pawns = new ArrayList<>(PAWNS_PER_PLAYER);
            for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
                pawns.add(new Player(color, pawnIndex));
                pawnPositions[color.ordinal()][pawnIndex] = -1;
            }
            pawnsByColor.put(color, List.copyOf(pawns));
        }
    }

    private static void checkTrackIndex(int index) {
        if (index < 0 || index >= TRACK_SIZE) {
            throw new IndexOutOfBoundsException("Track position must be between 0 and 51");
        }
    }

    private static void checkPawnIndex(int pawnIndex) {
        if (pawnIndex < 0 || pawnIndex >= PAWNS_PER_PLAYER) {
            throw new IndexOutOfBoundsException("Pawn index must be between 0 and 3");
        }
    }
}
