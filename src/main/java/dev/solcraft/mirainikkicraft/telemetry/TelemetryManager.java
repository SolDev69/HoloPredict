package dev.solcraft.mirainikkicraft.telemetry;

import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;

public class TelemetryManager {
    private Map<Player, TelemetryForPlayer> telemetry = new HashMap<>();

    public String compileTelemetry() {
        StringJoiner joiner = new StringJoiner("\n");
        for (var playerTelemetry : telemetry.values()) {
            joiner.add(playerTelemetry.toString());
        }
        return joiner.toString();
    }

    /**
     * Get a copy of the telemetry map
     * @return the telemetry map
     */
    public Map<Player, TelemetryForPlayer> getTelemetryMap() {
        return Map.copyOf(telemetry);
    }

    public void mapTelemetry(Player player, TelemetryForPlayer playerTelemetry) {
        telemetry.put(player, playerTelemetry);
    }


}
