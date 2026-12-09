package com.turbochinczyk.backend;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class Game {

    /** Colours in clockwise seating order (matching their start spaces on the track). */
    public enum Turn {
        Red,
        Blue,
        Yellow,
        Green;

        public static final List<Turn> SEATING_ORDER = List.of(Blue, Yellow, Green, Red);

        public Turn next() {
            return SEATING_ORDER.get((SEATING_ORDER.indexOf(this) + 1) % SEATING_ORDER.size());
        }

        public static Turn random() {
            return SEATING_ORDER.get((int) (Math.random() * SEATING_ORDER.size()));
        }
    }

    public enum Status {
        PLAYING,
        FINISHED
    }

    /** Rolls a player gets to throw a six while none of their pawns is on the track. */
    public static final int ROLLS_WITHOUT_PAWNS_ON_TRACK = 3;

    private final Board board;
    private final List<Turn> colors;
    private final List<Turn> finishedOrder = new ArrayList<>();
    private final List<Turn> forfeited = new ArrayList<>();
    private Turn turn;
    private Integer diceRoll;
    private Integer lastRoll;
    private Turn lastRollColor;
    private int failedRolls;
    private Status status = Status.PLAYING;
    private long version;
    private long rollNumber;

    public Game() {
        this(Turn.random());
    }

    public Game(Turn startingTurn) {
        this(Turn.SEATING_ORDER, startingTurn);
    }

    public Game(List<Turn> colors) {
        this(colors, colors.get((int) (Math.random() * colors.size())));
    }

    public Game(List<Turn> colors, Turn startingTurn) {
        Objects.requireNonNull(startingTurn, "Starting turn must not be null");
        if (colors == null || colors.size() < 2 || Set.copyOf(colors).size() != colors.size()) {
            throw new IllegalArgumentException("A game needs at least two distinct colours");
        }
        if (!colors.contains(startingTurn)) {
            throw new IllegalArgumentException("Starting colour must be playing");
        }
        this.board = new Board();
        this.colors = Turn.SEATING_ORDER.stream().filter(colors::contains).toList();
        this.turn = startingTurn;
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
        requirePlaying();
        if (diceRoll != null) {
            throw new IllegalStateException("You must move or deploy a pawn before rolling again");
        }
        if (roll < 1 || roll > 6) {
            throw new IllegalArgumentException("Dice roll must be between 1 and 6");
        }

        version++;
        rollNumber++;
        lastRoll = roll;
        lastRollColor = turn;

        if (board.getAvailablePawnIndexes(turn, roll).isEmpty()) {
            if (roll == 6) {
                return;
            }
            if (!board.hasPawnOnTrack(turn)
                    && ++failedRolls < ROLLS_WITHOUT_PAWNS_ON_TRACK) {
                return;
            }
            nextTurn();
            return;
        }
        diceRoll = roll;
    }

    public synchronized void movePawn(int pawnIndex) {
        int roll = requirePendingRoll();
        if (!board.getAvailablePawnIndexes(turn, roll).contains(pawnIndex)
                || board.getPawnProgress(turn, pawnIndex) == Board.IN_BASE) {
            throw new IllegalStateException("That pawn cannot move with the current roll");
        }

        board.movePawn(turn, pawnIndex, roll);
        completeAction(roll);
    }

    public synchronized void deployPawn(int pawnIndex) {
        int roll = requirePendingRoll();
        if (roll != 6
                || !board.getAvailablePawnIndexes(turn, roll).contains(pawnIndex)
                || board.getPawnProgress(turn, pawnIndex) != Board.IN_BASE) {
            throw new IllegalStateException("A pawn can only be deployed with a six");
        }

        board.deployPawn(turn, pawnIndex);
        completeAction(roll);
    }

    /** Moves (or deploys) the given pawn, whichever the pending roll allows. */
    public synchronized void playPawn(int pawnIndex) {
        requirePendingRoll();
        if (board.getPawnProgress(turn, pawnIndex) == Board.IN_BASE) {
            deployPawn(pawnIndex);
        } else {
            movePawn(pawnIndex);
        }
    }

    /**
     * Performs the next step for the player on turn: rolls when no roll is pending,
     * otherwise plays the first available pawn. Used when a player times out.
     */
    public synchronized void autoPlay() {
        requirePlaying();
        if (diceRoll == null) {
            roll();
            return;
        }
        playPawn(board.getAvailablePawnIndexes(turn, diceRoll).getFirst());
    }

    /** Removes a colour from the game (player left). The remaining players continue. */
    public synchronized void forfeit(Turn color) {
        if (status != Status.PLAYING
                || !colors.contains(color)
                || forfeited.contains(color)
                || finishedOrder.contains(color)) {
            return;
        }
        version++;
        forfeited.add(color);
        if (!finishIfDecided() && turn == color) {
            nextTurn();
        }
    }

    public synchronized Turn getTurn() {
        return turn;
    }

    public synchronized Integer getDiceRoll() {
        return diceRoll;
    }

    public synchronized Status getStatus() {
        return status;
    }

    public synchronized long getVersion() {
        return version;
    }

    public List<Turn> getColors() {
        return colors;
    }

    public synchronized List<Integer> getAvailablePawnIndexes() {
        return diceRoll == null
                ? List.of()
                : board.getAvailablePawnIndexes(turn, diceRoll);
    }

    /** Final placement: finishers in order, then remaining players, then forfeits (latest first). */
    public synchronized List<Turn> getRanking() {
        List<Turn> ranking = new ArrayList<>(finishedOrder);
        colors.stream()
                .filter(color -> !finishedOrder.contains(color) && !forfeited.contains(color))
                .forEach(ranking::add);
        for (int index = forfeited.size() - 1; index >= 0; index--) {
            ranking.add(forfeited.get(index));
        }
        return List.copyOf(ranking);
    }

    public Board getBoard() {
        return board;
    }

    public synchronized void nextTurn() {
        diceRoll = null;
        failedRolls = 0;
        Turn candidate = turn;
        for (int step = 0; step < Turn.SEATING_ORDER.size(); step++) {
            candidate = candidate.next();
            if (isActive(candidate)) {
                turn = candidate;
                return;
            }
        }
    }

    public synchronized GameSnapshot snapshot() {
        Map<Turn, List<Integer>> pawns = new EnumMap<>(Turn.class);
        colors.forEach(color -> pawns.put(color, board.getPawnProgresses(color)));
        return new GameSnapshot(
                status,
                colors,
                turn,
                diceRoll,
                lastRoll,
                lastRollColor,
                getAvailablePawnIndexes(),
                pawns,
                List.copyOf(finishedOrder),
                List.copyOf(forfeited),
                status == Status.FINISHED ? getRanking() : List.of(),
                version,
                rollNumber);
    }

    private boolean isActive(Turn color) {
        return colors.contains(color)
                && !finishedOrder.contains(color)
                && !forfeited.contains(color);
    }

    private void requirePlaying() {
        if (status != Status.PLAYING) {
            throw new IllegalStateException("The game is over");
        }
    }

    private int requirePendingRoll() {
        requirePlaying();
        if (diceRoll == null) {
            throw new IllegalStateException("Roll the dice before moving a pawn");
        }
        return diceRoll;
    }

    private void completeAction(int roll) {
        version++;
        diceRoll = null;
        failedRolls = 0;
        if (board.isFinished(turn)) {
            finishedOrder.add(turn);
            if (!finishIfDecided()) {
                nextTurn();
            }
            return;
        }
        if (roll != 6) {
            nextTurn();
        }
    }

    private boolean finishIfDecided() {
        List<Turn> remaining = colors.stream().filter(this::isActive).toList();
        if (remaining.size() > 1) {
            return false;
        }
        finishedOrder.addAll(remaining);
        status = Status.FINISHED;
        diceRoll = null;
        return true;
    }

    public record GameSnapshot(
            Status status,
            List<Turn> colors,
            Turn turn,
            Integer diceRoll,
            Integer lastRoll,
            Turn lastRollColor,
            List<Integer> availablePawns,
            Map<Turn, List<Integer>> pawns,
            List<Turn> finished,
            List<Turn> forfeited,
            List<Turn> ranking,
            long version,
            long rollNumber) {
    }
}
