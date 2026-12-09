export type LobbyStatus = "WAITING" | "PLAYING" | "FINISHED";

export interface LobbyPlayer {
    userId: number;
    username: string;
    online: boolean;
    ready: boolean;
}

export interface LobbySnapshot {
    lobbyId: number;
    name: string;
    hostId: number;
    status: LobbyStatus;
    maxPlayers: number;
    passwordProtected: boolean;
    players: LobbyPlayer[];
}

export interface LobbySnapshotMessage {
    type: "LOBBY_SNAPSHOT";
    lobby: LobbySnapshot;
}

export interface PlayerJoinedMessage {
    type: "PLAYER_JOINED";
    userId: number;
    username: string;
}

export interface PlayerReconnectedMessage {
    type: "PLAYER_RECONNECTED";
    userId: number;
    username: string;
}

export interface PlayerDisconnectedMessage {
    type: "PLAYER_DISCONNECTED";
    userId: number;
    username: string;
}

export interface PlayerLeftMessage {
    type: "PLAYER_LEFT";
    userId: number;
    username: string;
}

export interface PlayerReadyMessage {
    type: "PLAYER_READY";
    userId: number;
    username: string;
    ready: boolean;
}

export interface CommandAcknowledgedMessage {
    type: "COMMAND_ACK";
    requestId: string | null;
    command: string;
}

export interface CommandRejectedMessage {
    type: "COMMAND_REJECTED";
    requestId: string | null;
    command: string;
    code: string;
    message: string;
}

export type PlayerColor = "Blue" | "Yellow" | "Green" | "Red";
export type GameStatus = "PLAYING" | "FINISHED";

export interface Seat {
    color: PlayerColor;
    userId: number;
    username: string;
}

/** Pawn progress: -1 base, 0..51 track (from own start), 52..55 home. */
export interface GameSnapshot {
    status: GameStatus;
    colors: PlayerColor[];
    turn: PlayerColor;
    diceRoll: number | null;
    lastRoll: number | null;
    lastRollColor: PlayerColor | null;
    availablePawns: number[];
    pawns: Partial<Record<PlayerColor, number[]>>;
    finished: PlayerColor[];
    forfeited: PlayerColor[];
    ranking: PlayerColor[];
    version: number;
    /** Increments on every dice roll (drives the dice animation). */
    rollNumber: number;
}

export interface GameState {
    game: GameSnapshot;
    seats: Seat[];
}

export interface GameSnapshotMessage extends GameState {
    type: "GAME_SNAPSHOT";
}

export type LobbyMessage =
    | GameSnapshotMessage
    | LobbySnapshotMessage
    | PlayerJoinedMessage
    | PlayerReconnectedMessage
    | PlayerDisconnectedMessage
    | PlayerLeftMessage
    | PlayerReadyMessage
    | CommandAcknowledgedMessage
    | CommandRejectedMessage;

export interface SetReadyCommand {
    type: "SET_READY";
    requestId: string;
    ready: boolean;
}

export interface StartGameCommand {
    type: "START_GAME";
    requestId: string;
}

export interface RollDiceCommand {
    type: "ROLL_DICE";
    requestId: string;
}

export interface PlayPawnCommand {
    type: "PLAY_PAWN";
    requestId: string;
    pawnIndex: number;
}

export type ClientCommand =
    | SetReadyCommand
    | StartGameCommand
    | RollDiceCommand
    | PlayPawnCommand;
