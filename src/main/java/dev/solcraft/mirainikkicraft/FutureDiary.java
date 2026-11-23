package dev.solcraft.mirainikkicraft;

import com.google.gson.JsonParser;
import dev.solcraft.mirainikkicraft.ai.OpenRouterQueryCaster;
import dev.solcraft.mirainikkicraft.diary.AdventureDiary;
import dev.solcraft.mirainikkicraft.diary.DiaryArchetype;
import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import dev.solcraft.mirainikkicraft.telemetry.TelemetryForPlayer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.util.*;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;


public class FutureDiary implements ModInitializer {

    public Logger logger = LogManager.getLogger();
    public Map<Player, TelemetryForPlayer> telemetry = new HashMap<>();
    public static Map<DiaryHandling.DiaryArchetypes, DiaryArchetype> archetypeRegistry = Map.of(
            DiaryHandling.DiaryArchetypes.DISCOVERY, new AdventureDiary()
    );
    public static FutureDiary instance;

    public String formatPrediction(String response) {
        var root = JsonParser.parseString(response).getAsJsonObject();

        return root
                .getAsJsonArray("choices")
                .get(0)
                .getAsJsonObject()
                .getAsJsonObject("message")
                .get("content")
                .getAsString();
    }

    public String compileTelemetry() {
        StringJoiner joiner = new StringJoiner("\n");
        for (var playerTelemetry : telemetry.values()) {
            joiner.add(playerTelemetry.toString());
        }
        return joiner.toString();
    }
    @Override
    public void onInitialize() {
        instance = this;
        logger.info("Loading");

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {


            dispatcher.register(Commands.literal("holon").executes(context -> {
                var player = context.getSource().getPlayerOrException();
                try {
                    var tel = telemetry.get(player);

                    FutureDiary.instance.logger.info(
                            "Player: {}, Telemetry exists: {}, Level: {}",
                            player.getName().getString(),
                            tel != null,
                            player.level().dimension()
                    );

                    var response = new OpenRouterQueryCaster(telemetry.get(player)).castQuery();
                    var prediction = formatPrediction(response);
                    player.sendSystemMessage(
                            Component.literal(prediction)
                    );
                } catch (IOException e) {
                    player.sendSystemMessage(
                            Component.literal("ERROR: " + e.getMessage() + Arrays.toString(e.getStackTrace()))
                    );
                }
                return 1;
            }).then(Commands.literal("debug")
                    .then(Commands.literal("structuresVisited").executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        player.sendSystemMessage(Component.literal(telemetry.get(player).getStructuresVisited().toString()));
                        return 1;
                    }))
                    .then(Commands.literal("prompt").executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        var tel =  telemetry.get(player);
                        FutureDiary.instance.logger.info(
                                "Player: {}, Telemetry exists: {}, Level: {}",
                                player.getName().getString(),
                                tel != null,
                                player.level().dimension()
                        );
                        var prompt = new OpenRouterQueryCaster(telemetry.get(player)).buildQuery();
                        player.sendSystemMessage(Component.literal(prompt));
                        return 1;
                    })))
            );
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long tick = server.getTickCount();

            for (var player : telemetry.keySet()) {
                if (server.getPlayerList().getPlayers().contains(player)) {
                    var tel = telemetry.get(player);
                    tel.passTime();
                }
            }

            if (tick % 20 == 0) {
                for (var tel : telemetry.values()) {
                    tel.updatePlayerDataInfo();
                    tel.syncInventory();
                }
            }

            Minecraft client = Minecraft.getInstance();
            client.execute(() -> {

                var localPlayer = client.player;

                for (var player : telemetry.keySet()) {
                    if (player.getUUID().equals(localPlayer.getUUID())) {
                        Player remotePlayer = player;
                        localPlayer.sendOverlayMessage(Component.literal(String.format("Time: %s", telemetry.get(player).formatTime(remotePlayer.level().getDefaultClockTime()))));
                    }
                }
            });
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            logger.info("HOLON connected to Minecraft server");
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();
            var tel = new TelemetryForPlayer(player);
            telemetry.put(player, tel);
            Random random = new Random();
//            int randomInt;
//            do {
//                randomInt = random.nextInt(0, 2);
//            } while (randomInt < archetypeRegistry.keySet().stream().toList().toArray().length);
            int randomInt = random.nextInt(0, archetypeRegistry.keySet().stream().toList().toArray().length);
            DiaryHandling.map.put(player, archetypeRegistry.keySet().stream().toList().get(randomInt));
        });
    }
}
