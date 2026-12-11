package com.labirent.ai;

/**
 * Bilgisayar (AI) modunda kullanılabilecek yol bulma algoritmaları.
 */
public enum AlgorithmType {
    BFS("BFS (En Kısa Yol)"),
    A_STAR("A* (Sezgisel En Kısa Yol)"),
    DFS("DFS (Derinlik Öncelikli)");

    private final String displayName;

    AlgorithmType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
