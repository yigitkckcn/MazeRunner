package com.labirent.model;

/**
 * Labirent ızgarasındaki her bir hücrenin türünü temsil eder.
 */
public enum CellType {
    WALL('#', false),
    PATH('.', true),
    CHEESE('C', true),
    START_P1('1', true),
    START_P2('2', true);

    private final char symbol;
    private final boolean walkable;

    CellType(char symbol, boolean walkable) {
        this.symbol = symbol;
        this.walkable = walkable;
    }

    public char getSymbol() {
        return symbol;
    }

    public boolean isWalkable() {
        return walkable;
    }

    public static CellType fromSymbol(char c) {
        for (CellType type : values()) {
            if (type.symbol == c) {
                return type;
            }
        }
        throw new IllegalArgumentException("Bilinmeyen hücre sembolü: " + c);
    }
}
