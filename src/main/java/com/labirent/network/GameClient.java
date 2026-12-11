package com.labirent.network;

import com.labirent.model.Direction;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Sunucuya bağlanan ve gelen protokol mesajlarını dinleyiciye ileten TCP istemcisi.
 */
public class GameClient {

    public interface Listener {
        void onWelcome(int playerId, String assignedName);
        void onInit(NetworkProtocol.InitPayload payload);
        void onState(NetworkProtocol.StatePayload payload);
        void onChat(String sender, String message);
        void onInfo(String message);
        void onFeedback(String code, String message);
        void onError(String message);
        void onDisconnected(String reason);
    }

    private final Listener listener;
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Thread readerThread;
    private volatile boolean connected;
    private volatile int playerId = -1;
    private volatile String playerName = "";

    public GameClient(Listener listener) {
        this.listener = listener;
    }

    public void connect(String host, int port, String playerName) throws IOException {
        this.playerName = NetworkProtocol.sanitize(playerName);
        this.socket = new Socket();
        this.socket.connect(new InetSocketAddress(host, port), 5000);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        this.connected = true;

        sendRaw(NetworkProtocol.joinMsg(this.playerName));

        this.readerThread = new Thread(this::readLoop, "Labirent-Client-Reader");
        this.readerThread.setDaemon(true);
        this.readerThread.start();
    }

    private void readLoop() {
        String disconnectReason = "Sunucu bağlantısı kapandı.";
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                dispatchLine(line);
            }
        } catch (IOException e) {
            if (connected) {
                disconnectReason = "Bağlantı kesildi: " + e.getMessage();
            }
        } finally {
            boolean wasConnected = connected;
            connected = false;
            closeQuietly();
            if (wasConnected && listener != null) {
                listener.onDisconnected(disconnectReason);
            }
        }
    }

    private void dispatchLine(String line) {
        if (listener == null) {
            return;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length == 0) {
            return;
        }
        try {
            switch (parts[0]) {
                case "WELCOME" -> {
                    this.playerId = Integer.parseInt(parts[1]);
                    this.playerName = parts[2];
                    listener.onWelcome(this.playerId, this.playerName);
                }
                case "INIT" -> listener.onInit(NetworkProtocol.parseInit(parts));
                case "STATE" -> listener.onState(NetworkProtocol.parseState(parts));
                case "CHAT" -> listener.onChat(parts[1], parts[2]);
                case "INFO" -> listener.onInfo(parts[1]);
                case "FEEDBACK" -> listener.onFeedback(parts[1], parts[2]);
                case "ERROR" -> listener.onError(parts[1]);
                default -> {
                    // Bilinmeyen mesaj yok sayılır
                }
            }
        } catch (Exception e) {
            listener.onError("Paket ayrıştırma hatası: " + e.getMessage());
        }
    }

    public void sendMove(Direction dir) {
        if (connected) {
            sendRaw(NetworkProtocol.moveMsg(dir));
        }
    }

    public void sendChat(String text) {
        String clean = NetworkProtocol.sanitize(text);
        if (connected && !clean.isEmpty()) {
            sendRaw(NetworkProtocol.chatMsg(playerName, clean));
        }
    }

    public void sendRematch() {
        if (connected) {
            sendRaw(NetworkProtocol.rematchMsg());
        }
    }

    private synchronized void sendRaw(String line) {
        if (out != null) {
            out.println(line);
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public int getPlayerId() {
        return playerId;
    }

    public void disconnect() {
        connected = false;
        closeQuietly();
    }

    private void closeQuietly() {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
