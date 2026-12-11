package com.labirent;

import com.labirent.model.Direction;
import com.labirent.model.Maze;
import com.labirent.model.Position;
import com.labirent.network.GameClient;
import com.labirent.network.GameServer;
import com.labirent.network.NetworkProtocol;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TEST CASE 3 (TC-03): Çoklu Kullanıcı TCP Soket Sunucu-İstemci Haberleşme ve Senkronizasyon Testi.
 */
@DisplayName("TC-03: Çoklu Kullanıcı TCP Soket Senkronizasyon ve Yarış Testi")
public class MultiplayerSocketTest {

    @Test
    @DisplayName("TC-03.1: 2 kullanıcı TCP soket üzerinden bağlanmalı, hamleleri senkronize olmalı ve kazanan belirlenmelidir")
    void twoPlayersConnectMoveAndDetermineWinnerOverTcpSocket() throws Exception {
        String[] smallArena = {
                "#######",
                "#1.C.2#",
                "#######"
        };
        Maze maze = Maze.fromLines("Soket Test Arenası", smallArena);

        GameServer server = new GameServer(0, maze, true, 10, false, null);
        GameClient client1 = null;
        GameClient client2 = null;

        try {
            server.start();
            int port = server.getActualPort();
            assertTrue(port > 0, "Sunucu geçerli bir port açmış olmalı");

            CountDownLatch bothWelcomed = new CountDownLatch(2);
            CountDownLatch bothInitialized = new CountDownLatch(2);
            CountDownLatch wallRejected = new CountDownLatch(1);
            CountDownLatch gameWonForBoth = new CountDownLatch(2);

            AtomicReference<NetworkProtocol.StatePayload> latestStateP1 = new AtomicReference<>();
            AtomicReference<NetworkProtocol.StatePayload> latestStateP2 = new AtomicReference<>();

            GameClient.Listener listener1 = new SimpleTestListener() {
                @Override
                public void onWelcome(int playerId, String assignedName) {
                    assertEquals(1, playerId);
                    bothWelcomed.countDown();
                }

                @Override
                public void onInit(NetworkProtocol.InitPayload payload) {
                    if ("Oyuncu2".equals(payload.player2Name())) {
                        bothInitialized.countDown();
                    }
                }

                @Override
                public void onState(NetworkProtocol.StatePayload payload) {
                    latestStateP1.set(payload);
                    if (payload.gameOver()) {
                        gameWonForBoth.countDown();
                    }
                }

                @Override
                public void onFeedback(String code, String message) {
                    if ("WALL".equals(code)) {
                        wallRejected.countDown();
                    }
                }
            };

            GameClient.Listener listener2 = new SimpleTestListener() {
                @Override
                public void onWelcome(int playerId, String assignedName) {
                    assertEquals(2, playerId);
                    bothWelcomed.countDown();
                }

                @Override
                public void onInit(NetworkProtocol.InitPayload payload) {
                    if ("Oyuncu2".equals(payload.player2Name())) {
                        bothInitialized.countDown();
                    }
                }

                @Override
                public void onState(NetworkProtocol.StatePayload payload) {
                    latestStateP2.set(payload);
                    if (payload.gameOver()) {
                        gameWonForBoth.countDown();
                    }
                }
            };

            client1 = new GameClient(listener1);
            client2 = new GameClient(listener2);

            client1.connect("127.0.0.1", port, "Oyuncu1");
            client2.connect("127.0.0.1", port, "Oyuncu2");

            assertTrue(bothWelcomed.await(5, TimeUnit.SECONDS), "Her iki oyuncu WELCOME mesajı almalı");
            assertTrue(bothInitialized.await(5, TimeUnit.SECONDS), "Her iki oyuncu senkronize INIT almalı");

            // Oyuncu 1 önce üst duvara çarpmayı dener -> sunucu WALL feedback göndermeli, hamle artmamalı
            client1.sendMove(Direction.UP);
            assertTrue(wallRejected.await(3, TimeUnit.SECONDS), "Duvar çarpışması sunucu tarafından reddedilmeli");

            // Oyuncu 2 sola 1 adım hareket eder: (1,5) -> (1,4)
            client2.sendMove(Direction.LEFT);
            // Oyuncu 1 sağa 2 adım hareket ederek peynire ulaşır: (1,1) -> (1,2) -> (1,3)[C]
            client1.sendMove(Direction.RIGHT);
            client1.sendMove(Direction.RIGHT);

            assertTrue(gameWonForBoth.await(5, TimeUnit.SECONDS), "Kazanma durumu her iki istemciye ulaşmalı");

            NetworkProtocol.StatePayload s1 = latestStateP1.get();
            NetworkProtocol.StatePayload s2 = latestStateP2.get();
            assertNotNull(s1);
            assertNotNull(s2);

            assertTrue(s1.gameOver());
            assertTrue(s2.gameOver());
            assertEquals(1, s1.winnerId(), "Oyuncu 1 kazanan olmalı");
            assertEquals(1, s2.winnerId(), "Oyuncu 2 de Oyuncu 1'in kazandığını görmeli");
            assertEquals(new Position(1, 3), s1.p1Pos());
            assertEquals(2, s1.p1Moves(), "Oyuncu 1 tam 2 geçerli hamlede kazanmalı (duvar sayılmamalı)");
            assertEquals(1, s1.p2Moves(), "Oyuncu 2'nin 1 hamlesi kaydedilmiş olmalı");
            assertEquals(s1.p1Pos(), s2.p1Pos());
            assertEquals(s1.p2Pos(), s2.p2Pos());
        } finally {
            if (client1 != null) client1.disconnect();
            if (client2 != null) client2.disconnect();
            server.stop();
        }
    }

    @Test
    @DisplayName("TC-03.2: Sıra tabanlı soket modunda sıra dışı hamle reddedilmeli ve rövanş durumu sıfırlamalıdır")
    void turnBasedEnforcementAndRematchReset() throws Exception {
        String[] smallArena = {
                "#######",
                "#1.C.2#",
                "#######"
        };
        Maze maze = Maze.fromLines("Sıra Tabanlı Arena", smallArena);
        GameServer server = new GameServer(0, maze, false, 20, true, null);
        GameClient c1 = null;
        GameClient c2 = null;

        try {
            server.start();
            int port = server.getActualPort();

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch turnRejected = new CountDownLatch(1);
            CountDownLatch p1Moved = new CountDownLatch(1);
            CountDownLatch rematchReset = new CountDownLatch(2);
            AtomicReference<NetworkProtocol.StatePayload> p1State = new AtomicReference<>();

            c1 = new GameClient(new SimpleTestListener() {
                @Override public void onInit(NetworkProtocol.InitPayload payload) {
                    if ("Ali".equals(payload.player1Name()) && "Veli".equals(payload.player2Name())) {
                        ready.countDown();
                    }
                }
                @Override public void onState(NetworkProtocol.StatePayload payload) {
                    p1State.set(payload);
                    if (payload.p1Moves() == 1) {
                        p1Moved.countDown();
                    }
                    if (payload.p1Moves() == 0 && payload.eventText().contains("rövanş")) {
                        rematchReset.countDown();
                    }
                }
            });

            c2 = new GameClient(new SimpleTestListener() {
                @Override public void onInit(NetworkProtocol.InitPayload payload) {
                    if ("Ali".equals(payload.player1Name()) && "Veli".equals(payload.player2Name())) {
                        ready.countDown();
                    }
                }
                @Override public void onFeedback(String code, String message) {
                    if ("TURN".equals(code)) {
                        turnRejected.countDown();
                    }
                }
                @Override public void onState(NetworkProtocol.StatePayload payload) {
                    if (payload.p1Moves() == 0 && payload.eventText().contains("rövanş")) {
                        rematchReset.countDown();
                    }
                }
            });

            c1.connect("127.0.0.1", port, "Ali");
            c2.connect("127.0.0.1", port, "Veli");
            assertTrue(ready.await(5, TimeUnit.SECONDS), "Her iki oyuncu hazır olmalı");

            // İlk sıra Oyuncu 1'de: Oyuncu 2 hareket ederse TURN hatası almalı
            c2.sendMove(Direction.LEFT);
            assertTrue(turnRejected.await(3, TimeUnit.SECONDS), "Sıra dışı hamle reddedilmeli");

            // Oyuncu 1 sağa gider -> hamle 1 ve sıra Oyuncu 2'ye geçer
            c1.sendMove(Direction.RIGHT);
            assertTrue(p1Moved.await(3, TimeUnit.SECONDS), "Oyuncu 1 hareketi işlenmeli");
            assertEquals(2, p1State.get().currentTurnPlayerId());

            // Rövanş isteği her iki oyuncunun hamlesini sıfırlamalı
            c1.sendRematch();
            assertTrue(rematchReset.await(3, TimeUnit.SECONDS), "Rövanş oyunu sıfırlamalı");
            assertEquals(0, p1State.get().p1Moves());
            assertEquals(0, p1State.get().p2Moves());
            assertEquals(1, p1State.get().currentTurnPlayerId());
        } finally {
            if (c1 != null) c1.disconnect();
            if (c2 != null) c2.disconnect();
            server.stop();
        }
    }

    private abstract static class SimpleTestListener implements GameClient.Listener {
        @Override public void onWelcome(int playerId, String assignedName) {}
        @Override public void onInit(NetworkProtocol.InitPayload payload) {}
        @Override public void onState(NetworkProtocol.StatePayload payload) {}
        @Override public void onChat(String sender, String message) {}
        @Override public void onInfo(String message) {}
        @Override public void onFeedback(String code, String message) {}
        @Override public void onError(String message) {}
        @Override public void onDisconnected(String reason) {}
    }
}
