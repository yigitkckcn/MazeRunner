package com.labirent.model;

/**
 * Oyunun temel kurallarını (hareket, duvar çarpışması, hamle modu, kazanma/kaybetme)
 * UI ve ağ katmanından bağımsız şekilde yöneten saf oyun motoru.
 */
public class GameEngine {

    public enum MoveOutcome {
        MOVED,
        WON,
        OUT_OF_MOVES,
        BLOCKED_WALL,
        NOT_YOUR_TURN,
        GAME_ALREADY_OVER
    }

    private Maze maze;
    private final PlayerState player1;
    private final PlayerState player2;
    private boolean twoPlayerMode;
    private boolean turnBased;
    private int currentTurnPlayerId = 1;
    private boolean moveLimitEnabled;
    private int moveLimit;
    private boolean gameOver;
    private int winnerPlayerId; // 0 = yok / berabere, 1 = P1, 2 = P2

    public GameEngine(Maze maze, boolean twoPlayerMode) {
        this.maze = maze;
        this.twoPlayerMode = twoPlayerMode;
        this.player1 = new PlayerState(1, "Oyuncu 1", maze.getStartP1());
        this.player2 = new PlayerState(2, "Oyuncu 2", maze.getStartP2());
        this.moveLimitEnabled = false;
        this.moveLimit = 40;
        this.turnBased = false;
        this.gameOver = false;
        this.winnerPlayerId = 0;
    }

    public void reset(Maze newMaze, boolean twoPlayerMode) {
        this.maze = newMaze;
        this.twoPlayerMode = twoPlayerMode;
        this.player1.reset(newMaze.getStartP1());
        this.player2.reset(newMaze.getStartP2());
        this.currentTurnPlayerId = 1;
        this.gameOver = false;
        this.winnerPlayerId = 0;
    }

    public void resetSameMaze() {
        reset(this.maze, this.twoPlayerMode);
    }

    public synchronized MoveOutcome attemptMove(int playerId, Direction dir) {
        if (gameOver) {
            return MoveOutcome.GAME_ALREADY_OVER;
        }
        PlayerState player = getPlayer(playerId);
        if (player.isOutOfMoves()) {
            return MoveOutcome.OUT_OF_MOVES;
        }
        if (twoPlayerMode && turnBased && playerId != currentTurnPlayerId) {
            return MoveOutcome.NOT_YOUR_TURN;
        }

        player.setFacing(dir);
        Position target = player.getPosition().move(dir);
        if (!maze.isWalkable(target)) {
            return MoveOutcome.BLOCKED_WALL;
        }

        player.setPosition(target);
        player.incrementMoveCount();

        if (target.equals(maze.getCheesePosition())) {
            player.setReachedCheese(true);
            this.gameOver = true;
            this.winnerPlayerId = playerId;
            return MoveOutcome.WON;
        }

        if (moveLimitEnabled && getRemainingMoves(playerId) <= 0) {
            player.setOutOfMoves(true);
            if (!twoPlayerMode) {
                this.gameOver = true;
                this.winnerPlayerId = 0;
            } else {
                PlayerState other = getPlayer(playerId == 1 ? 2 : 1);
                if (other.isOutOfMoves()) {
                    this.gameOver = true;
                    this.winnerPlayerId = 0;
                } else if (turnBased) {
                    currentTurnPlayerId = other.getPlayerId();
                }
            }
            return MoveOutcome.OUT_OF_MOVES;
        }

        if (twoPlayerMode && turnBased) {
            PlayerState other = getPlayer(playerId == 1 ? 2 : 1);
            if (!other.isOutOfMoves()) {
                currentTurnPlayerId = other.getPlayerId();
            }
        }

        return MoveOutcome.MOVED;
    }

    public int getEffectiveMoveLimit(int playerId) {
        return moveLimit;
    }

    public int getRemainingMoves(int playerId) {
        if (!moveLimitEnabled) {
            return Integer.MAX_VALUE;
        }
        return Math.max(0, moveLimit - getPlayer(playerId).getMoveCount());
    }

    public PlayerState getPlayer(int playerId) {
        if (playerId == 1) {
            return player1;
        } else if (playerId == 2) {
            return player2;
        }
        throw new IllegalArgumentException("Geçersiz oyuncu ID: " + playerId);
    }

    public Maze getMaze() {
        return maze;
    }

    public PlayerState getPlayer1() {
        return player1;
    }

    public PlayerState getPlayer2() {
        return player2;
    }

    public boolean isTwoPlayerMode() {
        return twoPlayerMode;
    }

    public void setTwoPlayerMode(boolean twoPlayerMode) {
        this.twoPlayerMode = twoPlayerMode;
    }

    public boolean isTurnBased() {
        return turnBased;
    }

    public void setTurnBased(boolean turnBased) {
        this.turnBased = turnBased;
    }

    public int getCurrentTurnPlayerId() {
        return currentTurnPlayerId;
    }

    public void setCurrentTurnPlayerId(int currentTurnPlayerId) {
        this.currentTurnPlayerId = currentTurnPlayerId;
    }

    public boolean isMoveLimitEnabled() {
        return moveLimitEnabled;
    }

    public void setMoveLimitEnabled(boolean moveLimitEnabled) {
        this.moveLimitEnabled = moveLimitEnabled;
    }

    public int getMoveLimit() {
        return moveLimit;
    }

    public void setMoveLimit(int moveLimit) {
        this.moveLimit = Math.max(5, moveLimit);
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    }

    public int getWinnerPlayerId() {
        return winnerPlayerId;
    }

    public void setWinnerPlayerId(int winnerPlayerId) {
        this.winnerPlayerId = winnerPlayerId;
    }
}
