package com.teamradar.network;

import com.google.gson.Gson;
import com.teamradar.config.TeamRadarConfig;
import com.teamradar.team.TeamManager;
import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;

public class TeamRadarWebSocketClient {
    private static final Gson GSON = new Gson();
    private static WebSocket webSocket = null;
    private static boolean connecting = false;
    private static long lastConnectAttempt = 0;
    private static final long RECONNECT_COOLDOWN_MS = 5000;

    public static synchronized void connect() {
        if (webSocket != null || connecting) return;

        // Prevent spamming reconnect attempts
        long now = System.currentTimeMillis();
        if (now - lastConnectAttempt < RECONNECT_COOLDOWN_MS) return;
        lastConnectAttempt = now;

        String serverUrl = TeamRadarConfig.getInstance().websocketUrl;
        if (serverUrl == null || serverUrl.isEmpty()) return;

        String teamHash = TeamManager.getCurrentTeamHash();
        if (teamHash.isEmpty()) return;

        connecting = true;
        try {
            HttpClient client = HttpClient.newHttpClient();
            client.newWebSocketBuilder()
                    .buildAsync(URI.create(serverUrl), new WebSocket.Listener() {
                        private final StringBuilder messageBuffer = new StringBuilder();

                        @Override
                        public void onOpen(WebSocket ws) {
                            synchronized (TeamRadarWebSocketClient.class) {
                                webSocket = ws;
                                connecting = false;
                            }
                            ws.request(1);
                        }

                        @Override
                        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                            messageBuffer.append(data);
                            if (last) {
                                try {
                                    String message = messageBuffer.toString();
                                    messageBuffer.setLength(0);
                                    TeamRadarPacket packet = GSON.fromJson(message, TeamRadarPacket.class);
                                    if (packet != null && TeamManager.getCurrentTeamHash().equals(packet.teamHash())) {
                                        MinecraftClient mc = MinecraftClient.getInstance();
                                        if (mc.player != null && !packet.playerUuid().equals(mc.player.getUuid())) {
                                            mc.execute(() -> {
                                                TeamManager.updatePlayer(
                                                        packet.playerUuid(),
                                                        packet.playerName(),
                                                        packet.x(),
                                                        packet.y(),
                                                        packet.z(),
                                                        packet.dimension()
                                                );
                                            });
                                        }
                                    }
                                } catch (Exception e) {
                                    // Ignore malformed JSON
                                }
                            }
                            ws.request(1);
                            return null;
                        }

                        @Override
                        public CompletionStage<?> onClose(WebSocket ws, int statusCode, String reason) {
                            synchronized (TeamRadarWebSocketClient.class) {
                                webSocket = null;
                                connecting = false;
                            }
                            return null;
                        }

                        @Override
                        public void onError(WebSocket ws, Throwable error) {
                            synchronized (TeamRadarWebSocketClient.class) {
                                webSocket = null;
                                connecting = false;
                            }
                        }
                    });
        } catch (Exception e) {
            connecting = false;
        }
    }

    public static synchronized void disconnect() {
        if (webSocket != null) {
            try {
                webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "Disconnecting");
            } catch (Exception e) {
                // Ignore
            }
            webSocket = null;
        }
        connecting = false;
    }

    public static synchronized boolean isConnected() {
        return webSocket != null;
    }

    public static synchronized boolean isConnecting() {
        return connecting;
    }

    public static synchronized void sendPosition(double x, double y, double z, String name, String dimension) {
        if (webSocket == null) {
            if (!connecting) {
                connect();
            }
            return;
        }

        String teamHash = TeamManager.getCurrentTeamHash();
        if (teamHash.isEmpty()) return;

        TeamRadarPacket packet = new TeamRadarPacket(
                MinecraftClient.getInstance().player.getUuid(),
                teamHash,
                x,
                y,
                z,
                name,
                dimension
        );

        String json = GSON.toJson(packet);
        try {
            webSocket.sendText(json, true);
        } catch (Exception e) {
            // Connection broken, reset
            webSocket = null;
        }
    }
}
