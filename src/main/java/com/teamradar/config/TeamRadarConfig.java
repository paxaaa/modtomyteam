package com.teamradar.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class TeamRadarConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File FILE = new File(FabricLoader.getInstance().getConfigDir().toFile(), "teamradar.json");

    public int espRange = 128;
    public int teamColor = 0x00FF00; // Waypoint color
    public int espColor = 0x00FF00;   // ESP box color
    public int nametagColor = 0xFFFFFF; // Nametag text color
    public boolean enabled = true;
    public int syncIntervalMs = 500;
    public EspMode espMode = EspMode.THROUGH_WALLS;
    public String websocketUrl = "";

    public enum EspMode {
        THROUGH_WALLS,
        LINE_OF_SIGHT
    }

    private static TeamRadarConfig instance = new TeamRadarConfig();

    public static TeamRadarConfig getInstance() {
        return instance;
    }

    public static void load() {
        if (FILE.exists()) {
            try (FileReader reader = new FileReader(FILE)) {
                instance = GSON.fromJson(reader, TeamRadarConfig.class);
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            save();
        }
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(FILE)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
