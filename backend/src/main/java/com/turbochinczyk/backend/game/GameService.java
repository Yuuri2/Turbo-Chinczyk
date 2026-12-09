package com.turbochinczyk.backend.game;

import com.turbochinczyk.backend.Lobby;
import com.turbochinczyk.backend.LobbyManager;
import com.turbochinczyk.backend.database.StatsRepository;
import com.turbochinczyk.backend.message.GameSnapshotMessage;
import com.turbochinczyk.backend.message.LobbySnapshotMessage;
import com.turbochinczyk.backend.websocket.LobbyConnectionManager;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Runs games inside lobbies: applies player actions, broadcasts the game state,
 * auto-plays for players who do not act in time and records finished games.
 */
@Service
public class GameService {
    private static final Logger LOGGER = LoggerFactory.getLogger(GameService.class);

    private final LobbyManager lobbyManager;
    private final LobbyConnectionManager connectionManager;
    private final StatsRepository statsRepository;
    private final Duration turnTimeout;
    private final Duration offlineTurnTimeout;
    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "game-turn-timer");
                thread.setDaemon(true);
                return thread;
            });
    private final Map<Integer, ScheduledFuture<?>> timers = new ConcurrentHashMap<>();

    public GameService(
            LobbyManager lobbyManager,
            LobbyConnectionManager connectionManager,
            StatsRepository statsRepository,
            @Value("${game.turn-timeout-seconds:45}") long turnTimeoutSeconds,
            @Value("${game.offline-turn-timeout-seconds:8}") long offlineTurnTimeoutSeconds) {
        this.lobbyManager = lobbyManager;
        this.connectionManager = connectionManager;
        this.statsRepository = statsRepository;
        this.turnTimeout = Duration.ofSeconds(turnTimeoutSeconds);
        this.offlineTurnTimeout = Duration.ofSeconds(offlineTurnTimeoutSeconds);
    }

    public void rollDice(Lobby lobby, int userId) {
        lobby.rollDice(userId);
        publish(lobby);
    }

    public void playPawn(Lobby lobby, int userId, int pawnIndex) {
        lobby.playPawn(userId, pawnIndex);
        publish(lobby);
    }

    /**
     * Broadcasts the current game state, records results of a finished game and
     * (re)arms the turn timer. Call after anything that may change the game:
     * start, actions, a player leaving or (dis)connecting.
     */
    public void publish(Lobby lobby) {
        lobby.gameState().ifPresent(state ->
                connectionManager.broadcast(lobby.getLobbyId(), GameSnapshotMessage.of(state)));

        lobby.takeResults().ifPresent(ranking -> {
            cancelTimer(lobby.getLobbyId());
            try {
                statsRepository.recordResult(ranking);
            } catch (RuntimeException exception) {
                LOGGER.error("Could not record result of lobby {}", lobby.getLobbyId(), exception);
            }
            connectionManager.broadcast(lobby.getLobbyId(), new LobbySnapshotMessage(
                    lobby.snapshot(connectionManager.connectedUserIds(lobby.getLobbyId()))));
        });

        scheduleTimeout(lobby);
    }

    /** Sends the game state to a single (re)connecting session. */
    public void sendState(Lobby lobby, WebSocketSession session) throws IOException {
        if (lobby.gameState().isPresent()) {
            connectionManager.send(session, GameSnapshotMessage.of(lobby.gameState().get()));
        }
    }

    /** A player (dis)connected: the turn timer depends on whether the player on turn is online. */
    public void connectionChanged(Lobby lobby) {
        scheduleTimeout(lobby);
    }

    public void lobbyClosed(int lobbyId) {
        cancelTimer(lobbyId);
    }

    private void scheduleTimeout(Lobby lobby) {
        int lobbyId = lobby.getLobbyId();
        cancelTimer(lobbyId);
        lobby.userOnTurn().ifPresent(userId -> {
            long version = lobby.gameState().orElseThrow().game().version();
            Duration delay = connectionManager.connectedUserIds(lobbyId).contains(userId)
                    ? turnTimeout
                    : offlineTurnTimeout;
            timers.put(lobbyId, scheduler.schedule(
                    () -> onTimeout(lobbyId, version),
                    delay.toMillis(),
                    TimeUnit.MILLISECONDS));
        });
    }

    private void onTimeout(int lobbyId, long version) {
        try {
            Lobby lobby = lobbyManager.get(lobbyId);
            if (lobby != null && lobby.autoPlay(version)) {
                publish(lobby);
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Auto-play failed in lobby {}", lobbyId, exception);
        }
    }

    private void cancelTimer(int lobbyId) {
        ScheduledFuture<?> timer = timers.remove(lobbyId);
        if (timer != null) {
            timer.cancel(false);
        }
    }

    @PreDestroy
    void shutdown() {
        scheduler.shutdownNow();
    }
}
