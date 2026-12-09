package com.turbochinczyk.backend;

import com.turbochinczyk.backend.Tokens.EmptySpace;
import com.turbochinczyk.backend.Tokens.Pawn;
import com.turbochinczyk.backend.Tokens.Token;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/**
 * Board state. Every pawn is tracked by its <em>progress</em> counted from its
 * colour's starting space:
 * <ul>
 *     <li>{@value #IN_BASE} – waiting in the base (not deployed),</li>
 *     <li>0..{@value #LAST_TRACK_PROGRESS} – on the shared track,</li>
 *     <li>{@value #HOME_START}..{@value #FINAL_PROGRESS} – in the colour's home stretch.</li>
 * </ul>
 * A pawn enters home after a full lap and must land exactly (it cannot overshoot
 * {@value #FINAL_PROGRESS}). Pawns in home cannot be captured.
 */
public class Board {
    public static final int TRACK_SIZE = 52;
    public static final int PAWNS_PER_PLAYER = 4;
    public static final int HOME_SIZE = 4;
    public static final int IN_BASE = -1;
    public static final int LAST_TRACK_PROGRESS = TRACK_SIZE - 1;
    public static final int HOME_START = TRACK_SIZE;
    public static final int FINAL_PROGRESS = HOME_START + HOME_SIZE - 1;

    private final Token[] boardSpaces = new Token[TRACK_SIZE];
    private final EnumMap<Game.Turn, List<Pawn>> pawnsByColor =
            new EnumMap<>(Game.Turn.class);
    private final int[][] pawnProgress = new int[Game.Turn.values().length][PAWNS_PER_PLAYER];

    public Board() {
        initializeBoard();
    }

    public Token getBoardToken(int index) {
        checkTrackIndex(index);
        return boardSpaces[index];
    }

    /** Progress of the pawn: {@link #IN_BASE}, track progress or home progress. */
    public int getPawnProgress(Game.Turn color, int pawnIndex) {
        checkPawnIndex(pawnIndex);
        return pawnProgress[color.ordinal()][pawnIndex];
    }

    /** Track index (0..51) of the pawn, or -1 when it is in the base or in home. */
    public int getPawnPosition(Game.Turn color, int pawnIndex) {
        int progress = getPawnProgress(color, pawnIndex);
        return isOnTrack(progress) ? trackIndex(color, progress) : -1;
    }

    public List<Integer> getPawnPositions(Game.Turn color) {
        List<Integer> positions = new ArrayList<>(PAWNS_PER_PLAYER);
        for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
            positions.add(getPawnPosition(color, pawnIndex));
        }
        return List.copyOf(positions);
    }

    public List<Integer> getPawnProgresses(Game.Turn color) {
        List<Integer> progresses = new ArrayList<>(PAWNS_PER_PLAYER);
        for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
            progresses.add(getPawnProgress(color, pawnIndex));
        }
        return List.copyOf(progresses);
    }

    public boolean isInHome(Game.Turn color, int pawnIndex) {
        return getPawnProgress(color, pawnIndex) >= HOME_START;
    }

    /** All pawns of the colour reached home. */
    public boolean isFinished(Game.Turn color) {
        for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
            if (!isInHome(color, pawnIndex)) {
                return false;
            }
        }
        return true;
    }

    public boolean hasPawnOnTrack(Game.Turn color) {
        for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
            if (isOnTrack(getPawnProgress(color, pawnIndex))) {
                return true;
            }
        }
        return false;
    }

    List<Integer> getAvailablePawnIndexes(Game.Turn color, int steps) {
        checkSteps(steps);

        List<Integer> available = new ArrayList<>();
        for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
            int progress = getPawnProgress(color, pawnIndex);
            if (progress == IN_BASE) {
                if (steps == 6 && canOccupy(color, 0, -1)) {
                    available.add(pawnIndex);
                }
                continue;
            }
            int target = targetProgress(color, progress, steps);
            if (target != IN_BASE && canOccupy(color, target, pawnIndex)) {
                available.add(pawnIndex);
            }
        }
        return List.copyOf(available);
    }

    void deployPawn(Game.Turn color, int pawnIndex) {
        checkPawnIndex(pawnIndex);
        if (getPawnProgress(color, pawnIndex) != IN_BASE) {
            throw new IllegalStateException("Pawn is already on the board");
        }
        if (!canOccupy(color, 0, -1)) {
            throw new IllegalStateException("Your pawn already occupies the starting space");
        }

        place(color, pawnIndex, 0);
    }

    void movePawn(Game.Turn color, int pawnIndex, int steps) {
        checkPawnIndex(pawnIndex);
        checkSteps(steps);

        int progress = getPawnProgress(color, pawnIndex);
        if (progress == IN_BASE) {
            throw new IllegalStateException("Pawn must be deployed before it can move");
        }
        int target = targetProgress(color, progress, steps);
        if (target == IN_BASE) {
            throw new IllegalStateException("Pawn cannot move past the end of its home");
        }
        if (!canOccupy(color, target, pawnIndex)) {
            throw new IllegalStateException("Your pawn already occupies the destination");
        }

        if (isOnTrack(progress)) {
            boardSpaces[trackIndex(color, progress)] = new EmptySpace();
        }
        place(color, pawnIndex, target);
    }

    /** Test/setup helper: puts a pawn directly at the given progress. */
    void placePawn(Game.Turn color, int pawnIndex, int progress) {
        checkPawnIndex(pawnIndex);
        int current = getPawnProgress(color, pawnIndex);
        if (isOnTrack(current)) {
            boardSpaces[trackIndex(color, current)] = new EmptySpace();
        }
        pawnProgress[color.ordinal()][pawnIndex] = IN_BASE;
        if (progress != IN_BASE) {
            place(color, pawnIndex, progress);
        }
    }

    /**
     * Progress after moving {@code steps} from {@code progress}, including special
     * squares, or {@link #IN_BASE} when the move would overshoot home.
     */
    private int targetProgress(Game.Turn color, int progress, int steps) {
        int raw = progress + steps;
        if (raw > FINAL_PROGRESS) {
            return IN_BASE;
        }
        if (!isOnTrack(raw)) {
            return raw;
        }

        int rawTrack = trackIndex(color, raw);
        int resolvedTrack = resolveDestination(rawTrack);
        int delta = Math.floorMod(resolvedTrack - rawTrack + TRACK_SIZE / 2, TRACK_SIZE)
                - TRACK_SIZE / 2;
        int resolved = raw + delta;
        // A special square never carries a pawn past its own home entrance.
        return isOnTrack(resolved) ? resolved : raw;
    }

    private void place(Game.Turn color, int pawnIndex, int progress) {
        if (isOnTrack(progress)) {
            int destination = trackIndex(color, progress);
            if (boardSpaces[destination] instanceof Pawn capturedPawn) {
                pawnProgress[capturedPawn.getColor().ordinal()][capturedPawn.getPawnIndex()] =
                        IN_BASE;
            }
            boardSpaces[destination] = pawnsByColor.get(color).get(pawnIndex);
        }
        pawnProgress[color.ordinal()][pawnIndex] = progress;
    }

    private boolean canOccupy(Game.Turn color, int progress, int movingPawnIndex) {
        if (!isOnTrack(progress)) {
            for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
                if (pawnIndex != movingPawnIndex
                        && getPawnProgress(color, pawnIndex) == progress) {
                    return false;
                }
            }
            return true;
        }
        Token token = boardSpaces[trackIndex(color, progress)];
        return !(token instanceof Pawn pawn
                && pawn.getColor() == color
                && pawn.getPawnIndex() != movingPawnIndex);
    }

    private static boolean isOnTrack(int progress) {
        return progress >= 0 && progress <= LAST_TRACK_PROGRESS;
    }

    private static int trackIndex(Game.Turn color, int progress) {
        return (startPosition(color) + progress) % TRACK_SIZE;
    }

    public static int startPosition(Game.Turn color) {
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
            List<Pawn> pawns = new ArrayList<>(PAWNS_PER_PLAYER);
            for (int pawnIndex = 0; pawnIndex < PAWNS_PER_PLAYER; pawnIndex++) {
                pawns.add(new Pawn(color, pawnIndex));
                pawnProgress[color.ordinal()][pawnIndex] = IN_BASE;
            }
            pawnsByColor.put(color, List.copyOf(pawns));
        }
    }

    private static void checkSteps(int steps) {
        if (steps < 1 || steps > 6) {
            throw new IllegalArgumentException("Dice roll must be between 1 and 6");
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
