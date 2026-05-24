package com.teamradar.team;

import net.minecraft.client.MinecraftClient;

import java.security.MessageDigest;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class TeamManager {
    private static String currentTeamHash = "";
    private static final Map<UUID, PlayerData> players = new ConcurrentHashMap<>();

    public static void setTeamPassword(String password) {
        if (password == null || password.isEmpty()) {
            currentTeamHash = "";
            players.clear();
            return;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if(hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            currentTeamHash = hexString.toString();
            players.clear();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String getCurrentTeamHash() {
        return currentTeamHash;
    }
    
    public static void updatePlayer(UUID uuid, String name, double x, double y, double z, String dimension) {
        if (MinecraftClient.getInstance().player != null && uuid.equals(MinecraftClient.getInstance().player.getUuid())) return;
        players.put(uuid, new PlayerData(name, x, y, z, dimension, System.currentTimeMillis()));
    }
    
    public static Map<UUID, PlayerData> getPlayers() {
        long now = System.currentTimeMillis();
        players.entrySet().removeIf(entry -> now - entry.getValue().lastUpdateTime > 2000);
        return players;
    }

    public static class PlayerData {
        public final String name;
        public final double x, y, z;
        public final String dimension;
        public final long lastUpdateTime;
        
        public PlayerData(String name, double x, double y, double z, String dimension, long lastUpdateTime) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
            this.lastUpdateTime = lastUpdateTime;
        }
    }
}
