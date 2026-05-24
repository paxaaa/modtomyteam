package com.teamradar.render;

import com.teamradar.config.TeamRadarConfig;
import com.teamradar.team.TeamManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;

public class WaypointRenderer {
    public static void onHudRender(DrawContext context, RenderTickCounter tickCounter) {
        if (!TeamRadarConfig.getInstance().enabled || TeamManager.getCurrentTeamHash().isEmpty()) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return;

        Map<UUID, TeamManager.PlayerData> players = TeamManager.getPlayers();
        if (players.isEmpty()) return;

        int espRange = TeamRadarConfig.getInstance().espRange;
        String currentDimension = client.world.getRegistryKey().getValue().toString();
        Camera camera = client.gameRenderer.getCamera();
        Vec3d cameraPos = camera.getPos();
        
        int color = TeamRadarConfig.getInstance().teamColor;

        int screenWidth = client.getWindow().getScaledWidth();
        int screenHeight = client.getWindow().getScaledHeight();

        double fov = client.options.getFov().getValue();
        double halfFovRad = Math.toRadians(fov / 2.0);
        double scaleY = 1.0 / Math.tan(halfFovRad);
        double aspectRatio = (double) screenWidth / screenHeight;
        double scaleX = scaleY / aspectRatio;

        double margin = 35.0;
        double minX = margin;
        double maxX = screenWidth - margin;
        double minY = margin;
        double maxY = screenHeight - margin;

        int diffDimCount = 0;

        for (TeamManager.PlayerData pd : players.values()) {
            boolean sameDimension = pd.dimension.equals(currentDimension);
            
            // Render different-dimension players at the top of the screen
            if (!sameDimension) {
                String label = pd.name + " [" + getDimensionShortName(pd.dimension) + "]";
                float textWidth = client.textRenderer.getWidth(label);
                int textX = (int) (screenWidth / 2.0 - textWidth / 2.0);
                int textY = 25 + diffDimCount * 14;
                
                context.fill(textX - 3, textY - 2, (int) (textX + textWidth + 3), textY + 10, 0x90000000);
                context.drawText(client.textRenderer, label, textX, textY, color, false);
                diffDimCount++;
                continue;
            }

            double dx = pd.x - client.player.getX();
            double dy = pd.y - client.player.getY();
            double dz = pd.z - client.player.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

            // Skip rendering if they are within ESP range (they will be rendered in world-space ESP)
            if (dist <= espRange) continue;

            // Target relative position to camera eye level (approx. 1.62m off the ground)
            double tx = pd.x - cameraPos.x;
            double ty = pd.y + 1.62 - cameraPos.y;
            double tz = pd.z - cameraPos.z;

            Vector3f relativePos = new Vector3f((float) tx, (float) ty, (float) tz);
            
            // Transform world-space coordinates to camera space
            Quaternionf invRot = new Quaternionf(camera.getRotation()).conjugate();
            relativePos.rotate(invRot);

            // In camera space, -Z is forward.
            boolean inFront = relativePos.z < 0;
            double depth = -relativePos.z;

            double projX = 0;
            double projY = 0;

            if (inFront && depth > 0.01) {
                double clipX = (relativePos.x * scaleX) / depth;
                double clipY = (relativePos.y * scaleY) / depth;

                projX = (screenWidth / 2.0) * (1.0 + clipX);
                projY = (screenHeight / 2.0) * (1.0 - clipY);
            }

            boolean onScreen = inFront && depth > 0.01 && projX >= minX && projX <= maxX && projY >= minY && projY <= maxY;

            String label = pd.name + " (" + String.format("%.0fm", dist) + ")";
            float labelW = client.textRenderer.getWidth(label);

            if (onScreen) {
                // RENDER IN FIELD OF VIEW: Diamond icon + Name & Distance below it
                String icon = "◆";
                float iconW = client.textRenderer.getWidth(icon);
                int iconX = (int) (projX - iconW / 2);
                int iconY = (int) (projY - 4);
                
                context.drawText(client.textRenderer, icon, iconX, iconY, color, true);

                int labelX = (int) (projX - labelW / 2);
                int labelY = (int) (projY + 6);
                
                labelX = MathHelper.clamp(labelX, 10, (int) (screenWidth - 10 - labelW));
                labelY = MathHelper.clamp(labelY, 10, screenHeight - 20);

                context.fill(labelX - 3, labelY - 2, (int) (labelX + labelW + 3), labelY + 10, 0x90000000);
                context.drawText(client.textRenderer, label, labelX, labelY, color, false);
            } else {
                // RENDER OUT OF FIELD OF VIEW: Clamped to screen edges with direction arrow
                double theta = Math.atan2(-relativePos.y, relativePos.x);
                double cos = Math.cos(theta);
                double sin = Math.sin(theta);

                double centerX = screenWidth / 2.0;
                double centerY = screenHeight / 2.0;

                double tX = Double.MAX_VALUE;
                double tY = Double.MAX_VALUE;

                if (cos > 0) {
                    tX = (maxX - centerX) / cos;
                } else if (cos < 0) {
                    tX = (minX - centerX) / cos;
                }

                if (sin > 0) {
                    tY = (maxY - centerY) / sin;
                } else if (sin < 0) {
                    tY = (minY - centerY) / sin;
                }

                double t = Math.min(tX, tY);
                double drawX = centerX + cos * t;
                double drawY = centerY + sin * t;

                // Draw the directional arrow rotated towards the waypoint
                context.getMatrices().push();
                context.getMatrices().translate((float) drawX, (float) drawY, 0.0f);
                context.getMatrices().multiply(new Quaternionf().rotationZ((float) (theta + Math.toRadians(90))));
                
                String arrow = "▲";
                float arrowW = client.textRenderer.getWidth(arrow);
                context.drawText(client.textRenderer, arrow, (int) (-arrowW / 2), -4, color, true);
                context.getMatrices().pop();

                // Draw label offset slightly inwards from the arrow
                int labelX = (int) (drawX - cos * 18 - labelW / 2);
                int labelY = (int) (drawY - sin * 18 - 4);

                labelX = MathHelper.clamp(labelX, 10, (int) (screenWidth - 10 - labelW));
                labelY = MathHelper.clamp(labelY, 10, screenHeight - 20);

                context.fill(labelX - 3, labelY - 2, (int) (labelX + labelW + 3), labelY + 10, 0x90000000);
                context.drawText(client.textRenderer, label, labelX, labelY, color, false);
            }
        }
    }

    private static String getDimensionShortName(String dimension) {
        if (dimension == null) return "???";
        if (dimension.equals("minecraft:overworld")) return "Overworld";
        if (dimension.equals("minecraft:the_nether")) return "Nether";
        if (dimension.equals("minecraft:the_end")) return "End";
        int colonIndex = dimension.indexOf(':');
        if (colonIndex != -1 && colonIndex < dimension.length() - 1) {
            String path = dimension.substring(colonIndex + 1);
            if (path.length() > 0) {
                return Character.toUpperCase(path.charAt(0)) + path.substring(1);
            }
        }
        return dimension;
    }
}
