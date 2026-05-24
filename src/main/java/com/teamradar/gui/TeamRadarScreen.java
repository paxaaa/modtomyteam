package com.teamradar.gui;

import com.teamradar.config.TeamRadarConfig;
import com.teamradar.network.TeamRadarWebSocketClient;
import com.teamradar.team.TeamManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.Map;
import java.util.UUID;

public class TeamRadarScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget passwordField;
    private TextFieldWidget serverField;
    private TextFieldWidget espColorField;
    private TextFieldWidget nametagColorField;

    public TeamRadarScreen(Screen parent) {
        super(Text.literal("TeamRadar - Zarządzanie drużyną"));
        this.parent = parent;
    }

    public TeamRadarScreen() {
        this(null);
    }

    @Override
    protected void init() {
        super.init();

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // LEFT COLUMN: Connection Settings
        this.serverField = new TextFieldWidget(this.textRenderer, centerX - 180, centerY - 60, 160, 20, Text.literal("Serwer WebSocket"));
        this.serverField.setMaxLength(256);
        this.serverField.setText(TeamRadarConfig.getInstance().websocketUrl);
        this.addDrawableChild(this.serverField);

        this.passwordField = new TextFieldWidget(this.textRenderer, centerX - 180, centerY - 15, 160, 20, Text.literal("Hasło drużyny"));
        this.passwordField.setMaxLength(64);
        this.addDrawableChild(this.passwordField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Dołącz"), button -> {
            TeamRadarConfig.getInstance().websocketUrl = this.serverField.getText();
            saveColors(); // Make sure current color edits are saved too
            TeamRadarConfig.save();
            TeamManager.setTeamPassword(this.passwordField.getText());
            TeamRadarWebSocketClient.disconnect();
            TeamRadarWebSocketClient.connect();
        }).dimensions(centerX - 180, centerY + 20, 78, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Opuść"), button -> {
            TeamManager.setTeamPassword("");
            this.passwordField.setText("");
            TeamRadarWebSocketClient.disconnect();
        }).dimensions(centerX - 98, centerY + 20, 78, 20).build());

        // RIGHT COLUMN: Aesthetic Settings (Colors)
        this.espColorField = new TextFieldWidget(this.textRenderer, centerX + 20, centerY - 60, 80, 20, Text.literal("Kolor ESP"));
        this.espColorField.setMaxLength(6);
        this.espColorField.setText(toHexString(TeamRadarConfig.getInstance().espColor));
        this.addDrawableChild(this.espColorField);

        // ESP Preset Buttons
        this.addDrawableChild(ButtonWidget.builder(Text.literal("G"), b -> this.espColorField.setText("00FF00"))
                .dimensions(centerX + 105, centerY - 60, 18, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("R"), b -> this.espColorField.setText("FF0000"))
                .dimensions(centerX + 125, centerY - 60, 18, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("B"), b -> this.espColorField.setText("0000FF"))
                .dimensions(centerX + 145, centerY - 60, 18, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Y"), b -> this.espColorField.setText("FFFF00"))
                .dimensions(centerX + 165, centerY - 60, 18, 20).build());

        this.nametagColorField = new TextFieldWidget(this.textRenderer, centerX + 20, centerY - 15, 80, 20, Text.literal("Kolor Nametagu"));
        this.nametagColorField.setMaxLength(6);
        this.nametagColorField.setText(toHexString(TeamRadarConfig.getInstance().nametagColor));
        this.addDrawableChild(this.nametagColorField);

        // Nametag Preset Buttons
        this.addDrawableChild(ButtonWidget.builder(Text.literal("W"), b -> this.nametagColorField.setText("FFFFFF"))
                .dimensions(centerX + 105, centerY - 15, 18, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("G"), b -> this.nametagColorField.setText("00FF00"))
                .dimensions(centerX + 125, centerY - 15, 18, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("R"), b -> this.nametagColorField.setText("FF0000"))
                .dimensions(centerX + 145, centerY - 15, 18, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Y"), b -> this.nametagColorField.setText("FFFF00"))
                .dimensions(centerX + 165, centerY - 15, 18, 20).build());
    }

    private void saveColors() {
        TeamRadarConfig.getInstance().espColor = parseHexColor(this.espColorField.getText(), 0x00FF00);
        TeamRadarConfig.getInstance().nametagColor = parseHexColor(this.nametagColorField.getText(), 0xFFFFFF);
        // Also update teamColor (waypoint color) to match espColor for visual harmony
        TeamRadarConfig.getInstance().teamColor = TeamRadarConfig.getInstance().espColor;
    }

    private String toHexString(int color) {
        return String.format("%06X", color & 0xFFFFFF);
    }

    private int parseHexColor(String hex, int defaultColor) {
        try {
            if (hex.startsWith("#")) hex = hex.substring(1);
            return Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return defaultColor;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        
        int centerX = this.width / 2;
        int centerY = this.height / 2;

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, centerX, centerY - 105, 0xFFFFFF);
        
        // Left column titles/labels
        context.drawTextWithShadow(this.textRenderer, Text.literal("Zarządzanie połączeniem:"), centerX - 180, centerY - 85, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Serwer WebSocket:"), centerX - 180, centerY - 72, 0xA0A0A0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Hasło teamu:"), centerX - 180, centerY - 27, 0xA0A0A0);

        // Right column titles/labels
        context.drawTextWithShadow(this.textRenderer, Text.literal("Wygląd (Kolory):"), centerX + 20, centerY - 85, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Kolor ESP (Hex):"), centerX + 20, centerY - 72, 0xA0A0A0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Kolor Nametagu (Hex):"), centerX + 20, centerY - 27, 0xA0A0A0);

        String statusStr;
        if (TeamManager.getCurrentTeamHash().isEmpty()) {
            statusStr = "Brak połączenia";
        } else if (TeamRadarWebSocketClient.isConnected()) {
            statusStr = "Połączono (Hash: " + TeamManager.getCurrentTeamHash().substring(0, 8) + "...)";
        } else if (TeamRadarWebSocketClient.isConnecting()) {
            statusStr = "Łączenie...";
        } else {
            statusStr = "Rozłączono (brak połączenia)";
        }
        
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Status: " + statusStr), centerX, centerY + 50, 0xFFFF00);

        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("Członkowie online:"), centerX, centerY + 70, 0xFFFFFF);
        
        int y = centerY + 85;
        Map<UUID, TeamManager.PlayerData> players = TeamManager.getPlayers();
        for (TeamManager.PlayerData data : players.values()) {
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("- " + data.name + " (" + data.dimension + ")"), centerX, y, 0x00FF00);
            y += 12;
        }
    }
    
    @Override
    public void close() {
        saveColors();
        TeamRadarConfig.save();
        if (this.parent != null && this.client != null) {
            this.client.setScreen(this.parent);
        } else {
            super.close();
        }
    }
    
    @Override
    public boolean shouldPause() {
        return false;
    }
}
