package com.labirent.network;

import com.labirent.model.Direction;
import com.labirent.model.GameEngine;
import com.labirent.model.Maze;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * 2 oyunculu (fare) labirent yarışması için otoriter TCP Soket sunucusu.
 * Aynı yerel ağ (LAN) veya localhost üzerinden en fazla 2 istemciyi kabul eder.
 */
public class GameServer {

    private final int requestedPort;
    private final GameEngine engine;
    private final Consumer<String> logCallback;
    private final Map<Integer, ClientSession> sessions = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    private volatile ServerSocket serverSocket;
    private volatile boolean running;
    private volatile boolean matchStarted;

    public GameServer(int port, Maze maze, boolean moveLimitEnabled, int moveLimit, boolean turnBased, Consumer<String> logCallback) {
        this.requestedPort = port;
        this.engine = new GameEngine(maze, true);
        this.engine.setMoveLimitEnabled(moveLimitEnabled);
        this.engine.setMoveLimit(moveLimit);
        this.engine.setTurnBased(turnBased);
        this.logCallback = logCallback != null ? logCallback : msg -> {};
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(requestedPort);
        running = true;
        log("Sunucu port " + getActualPort() + " üzerinde dinliyor...");

        executor.submit(() -> {
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    handleIncomingSocket(socket);
                } catch (IOException e) {
                    if (running) {
                        log("Sunucu bağlantı kabul hatası: " + e.getMessage());
                    }
                }
            }
        });
    }

    public int getActualPort() {
        return serverSocket != null ? serverSocket.getLocalPort() : requestedPort;
    }

    public boolean isRunning() {
        return running;
    }

    public synchronized GameEngine getEngine() {
        return engine;
    }

    private synchronized void handleIncomingSocket(Socket socket) {
        int slot = !sessions.containsKey(1) ? 1 : (!sessions.containsKey(2) ? 2 : -1);
        if (slot == -1) {
            try (PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {
                out.println(NetworkProtocol.errorMsg("Oda dolu (en fazla 2 oyuncu)."));
            } catch (IOException ignored) {
            } finally {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
            return;
        }

        try {
            ClientSession session = new ClientSession(slot, socket);
            sessions.put(slot, session);
            executor.submit(session);
        } catch (IOException e) {
            log("İstemci oturumu başlatılamadı: " + e.getMessage());
        }
    }

    private synchronized void onPlayerJoined(ClientSession session, String rawName) {
        String cleanName = NetworkProtocol.sanitize(rawName);
        if (cleanName.isEmpty()) {
            cleanName = "Oyuncu " + session.playerId;
        }
        session.playerName = cleanName;
        session.joined = true;
        engine.getPlayer(session.playerId).setName(cleanName);

        session.send(NetworkProtocol.welcomeMsg(session.playerId, cleanName));
        log("Oyuncu " + session.playerId + " bağlandı: " + cleanName);

        if (getJoinedPlayerCount() < 2) {
            session.send(NetworkProtocol.initMsg(engine.getMaze(), engine));
            session.send(NetworkProtocol.stateMsg(engine, "2. oyuncu bekleniyor..."));
            broadcastToJoined(NetworkProtocol.infoMsg(cleanName + " odaya katıldı. 2. oyuncu bekleniyor..."));
        } else {
            startNewRound("Her iki oyuncu hazır! Yarış başladı!");
        }
    }

    private int getJoinedPlayerCount() {
        int count = 0;
        for (ClientSession s : sessions.values()) {
            if (s.joined) {
                count++;
            }
        }
        return count;
    }

    private void broadcastToJoined(String message) {
        for (ClientSession session : sessions.values()) {
            if (session.joined) {
                session.send(message);
            }
        }
    }

    public synchronized void startNewRound(String announcement) {
        engine.resetSameMaze();
        matchStarted = true;
        broadcast(NetworkProtocol.initMsg(engine.getMaze(), engine));
        broadcast(NetworkProtocol.stateMsg(engine, announcement));
        broadcast(NetworkProtocol.infoMsg(announcement));
        log(announcement);
    }

    public synchronized void updateMazeAndRestart(Maze newMaze, boolean moveLimitEnabled, int moveLimit, boolean turnBased) {
        engine.setMoveLimitEnabled(moveLimitEnabled);
        engine.setMoveLimit(moveLimit);
        engine.setTurnBased(turnBased);
        engine.reset(newMaze, true);
        matchStarted = getJoinedPlayerCount() == 2;
        String msg = matchStarted ? "Yeni harita yüklendi! Yarış başladı!" : "Yeni harita yüklendi. 2. oyuncu bekleniyor...";
        broadcast(NetworkProtocol.initMsg(engine.getMaze(), engine));
        broadcast(NetworkProtocol.stateMsg(engine, msg));
        broadcast(NetworkProtocol.infoMsg(msg));
    }

    private synchronized void onMoveRequest(ClientSession session, Direction dir) {
        if (!matchStarted || getJoinedPlayerCount() < 2) {
            session.send(NetworkProtocol.feedbackMsg("WAIT", "2. oyuncu bağlanmadan hareket edilemez."));
            return;
        }

        GameEngine.MoveOutcome outcome = engine.attemptMove(session.playerId, dir);
        switch (outcome) {
            case MOVED -> broadcast(NetworkProtocol.stateMsg(engine,
                    session.playerName + " " + dir.getLabel() + " hareket etti."));
            case WON -> {
                int moves = engine.getPlayer(session.playerId).getMoveCount();
                String msg = session.playerName + " peynire ulaştı ve " + moves + " hamlede kazandı!";
                broadcast(NetworkProtocol.stateMsg(engine, msg));
                broadcast(NetworkProtocol.infoMsg(msg));
                log(msg);
            }
            case OUT_OF_MOVES -> {
                String msg = engine.isGameOver()
                        ? "Her iki oyuncunun da hamlesi bitti! Oyun sona erdi."
                        : session.playerName + " hamle limitini doldurdu!";
                broadcast(NetworkProtocol.stateMsg(engine, msg));
                broadcast(NetworkProtocol.infoMsg(msg));
            }
            case BLOCKED_WALL -> session.send(NetworkProtocol.feedbackMsg("WALL", "Duvara çarptınız!"));
            case NOT_YOUR_TURN -> session.send(NetworkProtocol.feedbackMsg("TURN", "Sıra rakip oyuncuda."));
            case GAME_ALREADY_OVER -> session.send(NetworkProtocol.feedbackMsg("OVER", "Oyun bitti. Rövanş başlatabilirsiniz."));
        }
    }

    private synchronized void onRematchRequest(ClientSession session) {
        if (getJoinedPlayerCount() < 2) {
            session.send(NetworkProtocol.feedbackMsg("WAIT", "Rövanş için 2 oyuncu gerekli."));
            return;
        }
        startNewRound(session.playerName + " rövanşı başlattı! İyi şanslar!");
    }

    private synchronized void onDisconnect(ClientSession session) {
        if (sessions.remove(session.playerId, session)) {
            matchStarted = false;
            String msg = (session.playerName != null ? session.playerName : "Oyuncu " + session.playerId) + " ayrıldı.";
            log(msg);
            broadcast(NetworkProtocol.infoMsg(msg));
        }
    }

    private void broadcast(String message) {
        for (ClientSession session : sessions.values()) {
            session.send(message);
        }
    }

    private void log(String message) {
        logCallback.accept("[Sunucu] " + message);
    }

    public void stop() {
        running = false;
        matchStarted = false;
        for (ClientSession s : sessions.values()) {
            s.closeQuietly();
        }
        sessions.clear();
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        executor.shutdownNow();
        log("Sunucu kapatıldı.");
    }

    private class ClientSession implements Runnable {
        final int playerId;
        final Socket socket;
        final BufferedReader in;
        final PrintWriter out;
        volatile String playerName;
        volatile boolean joined = false;

        ClientSession(int playerId, Socket socket) throws IOException {
            this.playerId = playerId;
            this.socket = socket;
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        void send(String line) {
            out.println(line);
        }

        void closeQuietly() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }

        @Override
        public void run() {
            try {
                String line;
                while (running && (line = in.readLine()) != null) {
                    String[] parts = line.split("\\|", -1);
                    if (parts.length == 0) {
                        continue;
                    }
                    switch (parts[0]) {
                        case "JOIN" -> onPlayerJoined(this, parts.length > 1 ? parts[1] : "");
                        case "MOVE" -> {
                            if (parts.length > 1) {
                                try {
                                    onMoveRequest(this, Direction.valueOf(parts[1]));
                                } catch (IllegalArgumentException ignored) {
                                }
                            }
                        }
                        case "CHAT" -> {
                            if (parts.length > 2) {
                                broadcast(NetworkProtocol.chatMsg(playerName != null ? playerName : parts[1], parts[2]));
                            }
                        }
                        case "REMATCH" -> onRematchRequest(this);
                        default -> {
                            // Tanımsız komut yok sayılır
                        }
                    }
                }
            } catch (IOException ignored) {
                // Bağlantı kapandı
            } finally {
                closeQuietly();
                onDisconnect(this);
            }
        }
    }
}
