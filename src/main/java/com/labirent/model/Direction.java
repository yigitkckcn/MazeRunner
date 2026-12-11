package com.labirent.model;

/**
 * Farenin hareket yönlerini ve satır/sütun ofsetlerini temsil eder.
 */
public enum Direction {
    UP(-1, 0, "Yukarı"),
    DOWN(1, 0, "Aşağı"),
    LEFT(0, -1, "Sol"),
    RIGHT(0, 1, "Sağ");

    private final int dRow;
    private final int dCol;
    private final String label;

    Direction(int dRow, int dCol, String label) {
        this.dRow = dRow;
        this.dCol = dCol;
        this.label = label;
    }

    public int getDRow() {
        return dRow;
    }

    public int getDCol() {
        return dCol;
    }

    public String getLabel() {
        return label;
    }
}
