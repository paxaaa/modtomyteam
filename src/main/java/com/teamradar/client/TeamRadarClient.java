package com.teamradar.client;

import com.teamradar.config.TeamRadarConfig;
import com.teamradar.gui.TeamRadarScreen;
import com.teamradar.network.TeamRadarWebSocketClient;
import com.teamradar.render.EspRenderer;
import com.teamradar.render.WaypointRenderer;
import com.teamradar.team.TeamManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class TeamRadarClient implements ClientModInitializer {
    public static KeyBinding guiKeyBinding;
    public static KeyBinding espModeKeyBinding;
    private long lastSyncTime = 0;

    @Override
    public void onInitializeClient() {
        TeamRadarConfig.load();

        guiKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.teamradar.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.teamradar.main"
        ));

        espModeKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.teamradar.espmode",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_T,
                "category.teamradar.main"
        ));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("teamradar")
                    .then(ClientCommandManager.literal("gui").executes(context -> {
                        net.minecraft.client.MinecraftClient.getInstance().execute(() -> {
                            net.minecraft.client.MinecraftClient.getInstance().setScreen(new TeamRadarScreen());
                        });
                        return 1;
                    })));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (guiKeyBinding.wasPressed()) {
                client.setScreen(new TeamRadarScreen());
            }

            if (espModeKeyBinding.wasPressed()) {
                TeamRadarConfig.getInstance().espMode = TeamRadarConfig.getInstance().espMode == TeamRadarConfig.EspMode.THROUGH_WALLS
                        ? TeamRadarConfig.EspMode.LINE_OF_SIGHT : TeamRadarConfig.EspMode.THROUGH_WALLS;
                TeamRadarConfig.save();
                
                String modeName = TeamRadarConfig.getInstance().espMode == TeamRadarConfig.EspMode.THROUGH_WALLS ? "Przez ściany" : "Tylko widoczny";
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("ESP: " + modeName), true);
                }
            }

            if (client.player != null && !TeamManager.getCurrentTeamHash().isEmpty() && TeamRadarConfig.getInstance().enabled) {
                long now = System.currentTimeMillis();
                if (now - lastSyncTime >= TeamRadarConfig.getInstance().syncIntervalMs) {
                    lastSyncTime = now;
                    String dimension = client.world.getRegistryKey().getValue().toString();
                    TeamRadarWebSocketClient.sendPosition(
                            client.player.getX(),
                            client.player.getY(),
                            client.player.getZ(),
                            client.player.getName().getString(),
                            dimension
                    );
                }
            } else {
                if (TeamRadarWebSocketClient.isConnected() || TeamRadarWebSocketClient.isConnecting()) {
                    TeamRadarWebSocketClient.disconnect();
                }
            }
        });

        HudRenderCallback.EVENT.register(WaypointRenderer::onHudRender);
        WorldRenderEvents.LAST.register(EspRenderer::onWorldRender);
    }
}
