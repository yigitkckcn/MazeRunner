package com.labirent.model;

/**
 * Oyunun desteklediği 3 temel oyun modu.
 */
public enum GameMode {
    COMPUTER_AI("Bilgisayar Peyniri Bulsun"),
    SINGLE_PLAYER("Kullanıcı Peyniri Bulsun"),
    MULTIPLAYER("Çoklu Kullanıcı (Ağ / Soket)");

    private final String displayName;

    GameMode(String displayName) {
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
