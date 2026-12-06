package dev.solcraft.holopredict.utilities.telemetry;

import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;

public class TelemetryManager {
    private Map<Player, PlayerTelemetry> telemetry = new HashMap<>();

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
    public Map<Player, PlayerTelemetry> getTelemetryMap() {
        return Map.copyOf(telemetry);
    }

    public void mapTelemetry(Player player, PlayerTelemetry playerTelemetry) {
        telemetry.put(player, playerTelemetry);
    }


}
