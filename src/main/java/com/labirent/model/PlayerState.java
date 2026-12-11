package com.labirent.model;

/**
 * Bir oyuncunun (farenin) konum, hamle sayısı, yön ve durum bilgisini tutar.
 */
public class PlayerState {
    private final int playerId;
    private String name;
    private Position position;
    private Direction facing;
    private int moveCount;
    private boolean reachedCheese;
    private boolean outOfMoves;

    public PlayerState(int playerId, String name, Position startPosition) {
        this.playerId = playerId;
        this.name = name;
        this.position = startPosition;
        this.facing = Direction.RIGHT;
        this.moveCount = 0;
        this.reachedCheese = false;
        this.outOfMoves = false;
    }

    public int getPlayerId() {
        return playerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public Direction getFacing() {
        return facing;
    }

    public void setFacing(Direction facing) {
        this.facing = facing;
    }

    public int getMoveCount() {
        return moveCount;
    }

    public void setMoveCount(int moveCount) {
        this.moveCount = moveCount;
    }

    public void incrementMoveCount() {
        this.moveCount++;
    }

    public boolean hasReachedCheese() {
        return reachedCheese;
    }

    public void setReachedCheese(boolean reachedCheese) {
        this.reachedCheese = reachedCheese;
    }

    public boolean isOutOfMoves() {
        return outOfMoves;
    }

    public void setOutOfMoves(boolean outOfMoves) {
        this.outOfMoves = outOfMoves;
    }

    public void reset(Position startPos) {
        this.position = startPos;
        this.facing = Direction.RIGHT;
        this.moveCount = 0;
        this.reachedCheese = false;
        this.outOfMoves = false;
    }
}
