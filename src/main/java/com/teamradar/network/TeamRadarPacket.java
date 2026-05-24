package com.teamradar.network;

import java.util.UUID;

public record TeamRadarPacket(UUID playerUuid, String teamHash, double x, double y, double z, String playerName, String dimension) {
}
