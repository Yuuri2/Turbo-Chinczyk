package com.turbochinczyk.backend;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Lobby {
    public static final int DEFAULT_MAX_PLAYERS = 4;
    public static final int MIN_PLAYERS_TO_START = 2;

    private final int lobbyId;
    private final String name;
    private int hostId;
    private final String password;
    private final ConcurrentHashMap<Integer, Player> players = new ConcurrentHashMap<>();
    private final int maxPlayers;
    private LobbyStatus status;
    private Game game;
    private List<Seat> seats = List.of();
    private boolean resultsTaken;

    public Lobby(int lobbyId) {
        this(lobbyId, "Lobby", 0, null, DEFAULT_MAX_PLAYERS);
    }

    public Lobby(int lobbyId, int maxPlayers) {
        this(lobbyId, "Lobby", 0, null, maxPlayers);
    }

    public Lobby(
            int lobbyId,
            String name,
            int hostId,
            String password,
            int maxPlayers) {
        if (lobbyId <= 0) {
            throw new IllegalArgumentException("Lobby ID must be positive");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Lobby name must not be blank");
        }
        if (maxPlayers <= 0 || maxPlayers > Game.Turn.values().length) {
            throw new IllegalArgumentException("Lobby capacity must be between 1 and 4");
        }

        this.lobbyId = lobbyId;
        this.name = name;
        this.hostId = hostId;
        this.password = normalizePassword(password);
        this.maxPlayers = maxPlayers;
        this.status = LobbyStatus.WAITING;
    }

    public int getLobbyId() {
        return lobbyId;
    }

    public String getName() {
        return name;
    }

    public int getHostId() {
        return hostId;
    }

    public boolean isHost(int userId) {
        return hostId == userId;
    }

    public Optional<Player> getHost() {
        return Optional.ofNullable(players.get(hostId));
    }

    public Optional<Player> getMember(int userId) {
        return Optional.ofNullable(players.get(userId));
    }

    public boolean isPasswordProtected() {
        return password != null;
    }

    public boolean hasCorrectPassword(String candidatePassword) {
        return !isPasswordProtected()
                || (candidatePassword != null && password.equals(candidatePassword));
    }

    public int getPlayerCount() {
        return players.size();
    }

    public boolean hasMember(int userId) {
        return players.containsKey(userId);
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public LobbyStatus getStatus() {
        return status;
    }

    public boolean isJoinable() {
        return status == LobbyStatus.WAITING && getPlayerCount() < maxPlayers;
    }

    public synchronized void startGame(int userId) {
        requireHost(userId);
        if (status != LobbyStatus.WAITING) {
            throw new IllegalStateException("Lobby is not waiting to start");
        }
        if (players.size() < MIN_PLAYERS_TO_START) {
            throw new IllegalStateException("At least two players are required");
        }
        if (players.values().stream().anyMatch(player -> !player.isReady())) {
            throw new IllegalStateException("All players must be ready");
        }

        List<Player> seated = players.values()
                .stream()
                .sorted(Comparator.comparingInt(Player::getUserId))
                .toList();
        List<Game.Turn> colors = colorsFor(seated.size());
        List<Seat> newSeats = new ArrayList<>();
        for (int index = 0; index < seated.size(); index++) {
            Player player = seated.get(index);
            newSeats.add(new Seat(colors.get(index), player.getUserId(), player.getUsername()));
        }
        seats = List.copyOf(newSeats);
        game = new Game(colors);
        resultsTaken = false;
        status = LobbyStatus.PLAYING;
    }

    public synchronized void rollDice(int userId) {
        requireTurn(userId);
        game.roll();
        syncStatus();
    }

    public synchronized void playPawn(int userId, int pawnIndex) {
        requireTurn(userId);
        if (pawnIndex < 0 || pawnIndex >= Board.PAWNS_PER_PLAYER) {
            throw new IllegalArgumentException("Pawn index must be between 0 and 3");
        }
        game.playPawn(pawnIndex);
        syncStatus();
    }

    /** Plays for the player on turn if the game did not change since {@code expectedVersion}. */
    public synchronized boolean autoPlay(long expectedVersion) {
        if (status != LobbyStatus.PLAYING || game.getVersion() != expectedVersion) {
            return false;
        }
        game.autoPlay();
        syncStatus();
        return true;
    }

    public synchronized Optional<GameState> gameState() {
        return game == null
                ? Optional.empty()
                : Optional.of(new GameState(game.snapshot(), seats));
    }

    /** User id of the player whose turn it is, when a game is running. */
    public synchronized Optional<Integer> userOnTurn() {
        if (status != LobbyStatus.PLAYING) {
            return Optional.empty();
        }
        return seats.stream()
                .filter(seat -> seat.color() == game.getTurn())
                .map(Seat::userId)
                .findFirst();
    }

    /** Final ranking (user ids) of a finished game, returned only once. */
    public synchronized Optional<List<Integer>> takeResults() {
        if (status != LobbyStatus.FINISHED || game == null || resultsTaken) {
            return Optional.empty();
        }
        resultsTaken = true;
        return Optional.of(game.getRanking()
                .stream()
                .map(color -> seatOf(color).userId())
                .toList());
    }

    public synchronized LobbySnapshot snapshot() {
        return snapshot(Set.of());
    }

    public synchronized LobbySnapshot snapshot(Set<Integer> connectedUserIds) {
        List<PlayerSnapshot> playerSnapshots = players.values()
                .stream()
                .sorted(Comparator.comparingInt(Player::getUserId))
                .map(player -> new PlayerSnapshot(
                        player.getUserId(),
                        player.getUsername(),
                        connectedUserIds.contains(player.getUserId()),
                        player.isReady()))
                .toList();

        return new LobbySnapshot(
                lobbyId,
                name,
                hostId,
                status,
                maxPlayers,
                isPasswordProtected(),
                playerSnapshots);
    }

    public synchronized void addMember(int userId, String username) {
        if (players.containsKey(userId)) {
            return;
        }
        if (!isJoinable()) {
            throw new IllegalStateException("Lobby is full or no longer accepting players");
        }
        players.put(userId, new Player(userId, username));
    }

    public synchronized boolean removeMember(int userId) {
        Player removedPlayer = players.remove(userId);
        if (removedPlayer == null) {
            return false;
        }

        if (status == LobbyStatus.PLAYING) {
            seats.stream()
                    .filter(seat -> seat.userId() == userId)
                    .findFirst()
                    .ifPresent(seat -> game.forfeit(seat.color()));
            syncStatus();
        }

        if (userId == hostId && !players.isEmpty()) {
            hostId = players.keySet().stream().min(Integer::compareTo).orElseThrow();
        }
        return true;
    }

    public synchronized void setPlayerReady(int userId, boolean ready) {
        Player player = players.get(userId);
        if (player == null) {
            throw new IllegalStateException("User is not a member of this lobby");
        }
        if (status != LobbyStatus.WAITING) {
            throw new IllegalStateException("Lobby is no longer waiting");
        }
        player.setReady(ready);
    }

    private void requireTurn(int userId) {
        if (status != LobbyStatus.PLAYING) {
            throw new IllegalStateException("The game is not running");
        }
        Seat seat = seats.stream()
                .filter(candidate -> candidate.userId() == userId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("You are not playing in this game"));
        if (seat.color() != game.getTurn()) {
            throw new NotYourTurnException();
        }
    }

    private void syncStatus() {
        if (game != null && game.getStatus() == Game.Status.FINISHED) {
            status = LobbyStatus.FINISHED;
        }
    }

    private Seat seatOf(Game.Turn color) {
        return seats.stream()
                .filter(seat -> seat.color() == color)
                .findFirst()
                .orElseThrow();
    }

    private static List<Game.Turn> colorsFor(int playerCount) {
        return switch (playerCount) {
            case 2 -> List.of(Game.Turn.Blue, Game.Turn.Green);
            case 3 -> List.of(Game.Turn.Blue, Game.Turn.Yellow, Game.Turn.Green);
            default -> Game.Turn.SEATING_ORDER;
        };
    }

    private void requireHost(int userId) {
        if (!isHost(userId)) {
            throw new IllegalStateException("Only the host can change lobby status");
        }
    }

    public static class NotYourTurnException extends IllegalStateException {
        public NotYourTurnException() {
            super("It is not your turn");
        }
    }

    public record Seat(Game.Turn color, int userId, String username) {
    }

    public record GameState(Game.GameSnapshot game, List<Seat> seats) {
    }

    public enum LobbyStatus {
        WAITING,
        PLAYING,
        FINISHED
    }

    public record LobbySnapshot(
            int lobbyId,
            String name,
            int hostId,
            LobbyStatus status,
            int maxPlayers,
            boolean passwordProtected,
            List<PlayerSnapshot> players) {
    }

    public record PlayerSnapshot(
            int userId,
            String username,
            boolean online,
            boolean ready) {
    }

    private static String normalizePassword(String password) {
        if (password == null || password.isBlank()) {
            return null;
        }
        return password;
    }
}