package com.teamradar.render;

import com.teamradar.config.TeamRadarConfig;
import com.teamradar.team.TeamManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.UUID;

public class EspRenderer {

    public static class ModRenderLayers extends RenderLayer {
        public ModRenderLayers(String name, VertexFormat vertexFormat, VertexFormat.DrawMode drawMode, int expectedBufferSize, boolean hasCrumbling, boolean translucent, Runnable startAction, Runnable endAction) {
            super(name, vertexFormat, drawMode, expectedBufferSize, hasCrumbling, translucent, startAction, endAction);
        }

        public static final RenderLayer ESP_LINES_NO_DEPTH = RenderLayer.of("esp_lines_no_depth",
                VertexFormats.POSITION_COLOR,
                VertexFormat.DrawMode.LINES,
                256,
                false,
                false,
                RenderLayer.MultiPhaseParameters.builder()
                        .program(RenderPhase.LINES_PROGRAM)
                        .lineWidth(new RenderPhase.LineWidth(java.util.OptionalDouble.of(2.0)))
                        .layering(RenderPhase.VIEW_OFFSET_Z_LAYERING)
                        .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
                        .target(RenderPhase.ITEM_ENTITY_TARGET)
                        .writeMaskState(RenderPhase.ALL_MASK)
                        .cull(RenderPhase.DISABLE_CULLING)
                        .depthTest(RenderPhase.ALWAYS_DEPTH_TEST)
                        .build(false)
        );
    }

    public static void onWorldRender(WorldRenderContext context) {
        if (!TeamRadarConfig.getInstance().enabled || TeamManager.getCurrentTeamHash().isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        Map<UUID, TeamManager.PlayerData> players = TeamManager.getPlayers();
        if (players.isEmpty()) return;

        Vec3d cameraPos = context.camera().getPos();
        String currentDimension = client.world.getRegistryKey().getValue().toString();
        MatrixStack matrices = context.matrixStack();
        
        int espRange = TeamRadarConfig.getInstance().espRange;
        int espColor = TeamRadarConfig.getInstance().espColor;
        float r = ((espColor >> 16) & 0xFF) / 255.0f;
        float g = ((espColor >> 8) & 0xFF) / 255.0f;
        float b = (espColor & 0xFF) / 255.0f;
        float a = 1.0f;

        boolean throughWalls = TeamRadarConfig.getInstance().espMode == TeamRadarConfig.EspMode.THROUGH_WALLS;

        VertexConsumer provider = context.consumers().getBuffer(
            throughWalls ? ModRenderLayers.ESP_LINES_NO_DEPTH : RenderLayer.getLines()
        );

        for (TeamManager.PlayerData pd : players.values()) {
            if (!pd.dimension.equals(currentDimension)) continue;

            double dx = pd.x - client.player.getX();
            double dy = pd.y - client.player.getY();
            double dz = pd.z - client.player.getZ();
            double distSq = dx * dx + dy * dy + dz * dz;

            if (distSq > espRange * espRange) continue;

            double x = pd.x - cameraPos.x;
            double y = pd.y - cameraPos.y;
            double z = pd.z - cameraPos.z;

            matrices.push();
            matrices.translate(x, y, z);
            
            Box box = new Box(-0.4, 0, -0.4, 0.4, 1.9, 0.4);
            drawBox(provider, matrices.peek().getPositionMatrix(), box, r, g, b, a);
            
            matrices.pop();
        }

        VertexConsumerProvider.Immediate immediate = client.getBufferBuilders().getEntityVertexConsumers();

        for (TeamManager.PlayerData pd : players.values()) {
            if (!pd.dimension.equals(currentDimension)) continue;

            double dx = pd.x - client.player.getX();
            double dy = pd.y - client.player.getY();
            double dz = pd.z - client.player.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

            if (dist > espRange) continue;

            double x = pd.x - cameraPos.x;
            double y = pd.y - cameraPos.y;
            double z = pd.z - cameraPos.z;

            matrices.push();
            matrices.translate(x, y + 2.4, z);
            matrices.multiply(context.camera().getRotation());
            matrices.scale(-0.025f, -0.025f, 0.025f);
            
            String text = pd.name + " | " + String.format("%.1fm", dist);
            float textWidth = client.textRenderer.getWidth(text);
            
            int nametagColor = TeamRadarConfig.getInstance().nametagColor;

            // Renders the Minecraft nametag style (translucent background, always see-through)
            client.textRenderer.draw(
                    text,
                    -textWidth / 2,
                    0,
                    nametagColor,
                    false,
                    matrices.peek().getPositionMatrix(),
                    immediate,
                    net.minecraft.client.font.TextRenderer.TextLayerType.SEE_THROUGH,
                    0x40000000,
                    0xF000F0
            );
            matrices.pop();
        }
    }

    private static void drawBox(VertexConsumer buffer, Matrix4f matrix, Box box, float r, float g, float b, float a) {
        float x1 = (float) box.minX; float y1 = (float) box.minY; float z1 = (float) box.minZ;
        float x2 = (float) box.maxX; float y2 = (float) box.maxY; float z2 = (float) box.maxZ;

        buffer.vertex(matrix, x1, y1, z1).color(r, g, b, a); buffer.vertex(matrix, x2, y1, z1).color(r, g, b, a);
        buffer.vertex(matrix, x2, y1, z1).color(r, g, b, a); buffer.vertex(matrix, x2, y1, z2).color(r, g, b, a);
        buffer.vertex(matrix, x2, y1, z2).color(r, g, b, a); buffer.vertex(matrix, x1, y1, z2).color(r, g, b, a);
        buffer.vertex(matrix, x1, y1, z2).color(r, g, b, a); buffer.vertex(matrix, x1, y1, z1).color(r, g, b, a);

        buffer.vertex(matrix, x1, y2, z1).color(r, g, b, a); buffer.vertex(matrix, x2, y2, z1).color(r, g, b, a);
        buffer.vertex(matrix, x2, y2, z1).color(r, g, b, a); buffer.vertex(matrix, x2, y2, z2).color(r, g, b, a);
        buffer.vertex(matrix, x2, y2, z2).color(r, g, b, a); buffer.vertex(matrix, x1, y2, z2).color(r, g, b, a);
        buffer.vertex(matrix, x1, y2, z2).color(r, g, b, a); buffer.vertex(matrix, x1, y2, z1).color(r, g, b, a);

        buffer.vertex(matrix, x1, y1, z1).color(r, g, b, a); buffer.vertex(matrix, x1, y2, z1).color(r, g, b, a);
        buffer.vertex(matrix, x2, y1, z1).color(r, g, b, a); buffer.vertex(matrix, x2, y2, z1).color(r, g, b, a);
        buffer.vertex(matrix, x2, y1, z2).color(r, g, b, a); buffer.vertex(matrix, x2, y2, z2).color(r, g, b, a);
        buffer.vertex(matrix, x1, y1, z2).color(r, g, b, a); buffer.vertex(matrix, x1, y2, z2).color(r, g, b, a);
    }
}
