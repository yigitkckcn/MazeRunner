package com.labirent.model;

/**
 * Labirent üzerinde değişmez (immutable) satır ve sütun koordinatı.
 */
public record Position(int row, int col) {

    public Position move(Direction dir) {
        return new Position(row + dir.getDRow(), col + dir.getDCol());
    }

    public int manhattanDistance(Position other) {
        return Math.abs(this.row - other.row) + Math.abs(this.col - other.col);
    }

    public boolean isAdjacentTo(Position other) {
        return manhattanDistance(other) == 1;
    }
}
