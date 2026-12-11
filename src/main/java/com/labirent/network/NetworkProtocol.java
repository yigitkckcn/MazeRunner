package com.labirent.network;

import com.labirent.model.Direction;
import com.labirent.model.GameEngine;
import com.labirent.model.Maze;
import com.labirent.model.PlayerState;
import com.labirent.model.Position;

/**
 * TCP soket üzerinden satır tabanlı (UTF-8) mesajlaşma protokolü yardımcıları.
 * Alan ayırıcı olarak '|' karakteri kullanılır ve kullanıcı girdileri güvenli şekilde temizlenir.
 */
public final class NetworkProtocol {

    public static final String SEP = "|";

    private NetworkProtocol() {
    }

    public static String sanitize(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("|", " ")
                .replace("\r", " ")
                .replace("\n", " ")
                .trim();
    }

    public static String joinMsg(String playerName) {
        return "JOIN|" + sanitize(playerName);
    }

    public static String welcomeMsg(int playerId, String assignedName) {
        return "WELCOME|" + playerId + "|" + sanitize(assignedName);
    }

    public static String initMsg(Maze maze, GameEngine engine) {
        return String.join(SEP,
                "INIT",
                sanitize(maze.getName()),
                maze.serializeRows(),
                Boolean.toString(engine.isMoveLimitEnabled()),
                Integer.toString(engine.getMoveLimit()),
                Boolean.toString(engine.isTurnBased()),
                sanitize(engine.getPlayer1().getName()),
                sanitize(engine.getPlayer2().getName())
        );
    }

    public static String stateMsg(GameEngine engine, String eventText) {
        PlayerState p1 = engine.getPlayer1();
        PlayerState p2 = engine.getPlayer2();
        return String.join(SEP,
                "STATE",
                Integer.toString(p1.getPosition().row()),
                Integer.toString(p1.getPosition().col()),
                p1.getFacing().name(),
                Integer.toString(p1.getMoveCount()),
                Boolean.toString(p1.isOutOfMoves()),
                Integer.toString(p2.getPosition().row()),
                Integer.toString(p2.getPosition().col()),
                p2.getFacing().name(),
                Integer.toString(p2.getMoveCount()),
                Boolean.toString(p2.isOutOfMoves()),
                Integer.toString(engine.getCurrentTurnPlayerId()),
                Boolean.toString(engine.isGameOver()),
                Integer.toString(engine.getWinnerPlayerId()),
                sanitize(eventText)
        );
    }

    public static String moveMsg(Direction direction) {
        return "MOVE|" + direction.name();
    }

    public static String chatMsg(String sender, String text) {
        return "CHAT|" + sanitize(sender) + "|" + sanitize(text);
    }

    public static String infoMsg(String text) {
        return "INFO|" + sanitize(text);
    }

    public static String feedbackMsg(String code, String text) {
        return "FEEDBACK|" + sanitize(code) + "|" + sanitize(text);
    }

    public static String rematchMsg() {
        return "REMATCH";
    }

    public static String errorMsg(String text) {
        return "ERROR|" + sanitize(text);
    }

    /**
     * INIT mesajından alınan veriyi tutar.
     */
    public record InitPayload(
            Maze maze,
            boolean moveLimitEnabled,
            int moveLimit,
            boolean turnBased,
            String player1Name,
            String player2Name
    ) {}

    /**
     * STATE mesajından alınan senkronize oyun durumunu tutar.
     */
    public record StatePayload(
            Position p1Pos, Direction p1Facing, int p1Moves, boolean p1Out,
            Position p2Pos, Direction p2Facing, int p2Moves, boolean p2Out,
            int currentTurnPlayerId, boolean gameOver, int winnerId, String eventText
    ) {}

    public static InitPayload parseInit(String[] parts) {
        if (parts.length < 8) {
            throw new IllegalArgumentException("Geçersiz INIT paketi");
        }
        Maze maze = Maze.deserializeRows(parts[1], parts[2]);
        boolean moveLimitEnabled = Boolean.parseBoolean(parts[3]);
        int moveLimit = Integer.parseInt(parts[4]);
        boolean turnBased = Boolean.parseBoolean(parts[5]);
        return new InitPayload(maze, moveLimitEnabled, moveLimit, turnBased, parts[6], parts[7]);
    }

    public static StatePayload parseState(String[] parts) {
        if (parts.length < 15) {
            throw new IllegalArgumentException("Geçersiz STATE paketi");
        }
        return new StatePayload(
                new Position(Integer.parseInt(parts[1]), Integer.parseInt(parts[2])),
                Direction.valueOf(parts[3]),
                Integer.parseInt(parts[4]),
                Boolean.parseBoolean(parts[5]),
                new Position(Integer.parseInt(parts[6]), Integer.parseInt(parts[7])),
                Direction.valueOf(parts[8]),
                Integer.parseInt(parts[9]),
                Boolean.parseBoolean(parts[10]),
                Integer.parseInt(parts[11]),
                Boolean.parseBoolean(parts[12]),
                Integer.parseInt(parts[13]),
                parts[14]
        );
    }
}
