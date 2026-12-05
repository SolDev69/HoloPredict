package dev.solcraft.mirainikkicraft;

import dev.solcraft.mirainikkicraft.diary.CombatDiary;
import dev.solcraft.mirainikkicraft.io.OpenRouterQueryCaster;
import dev.solcraft.mirainikkicraft.diary.AdventureDiary;
import dev.solcraft.mirainikkicraft.diary.DiaryArchetype;
import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import dev.solcraft.mirainikkicraft.items.ModComponents;
import dev.solcraft.mirainikkicraft.items.ModItems;
import dev.solcraft.mirainikkicraft.items.itemgroups.ModItemGroups;
import dev.solcraft.mirainikkicraft.telemetry.PlayerTelemetry;
import dev.solcraft.mirainikkicraft.telemetry.TelemetryManager;
import dev.solcraft.mirainikkicraft.utilities.DiaryUpdateHelper;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;


public class FutureDiaryMod implements ModInitializer {

    private final String token = System.getenv("MNC_TOKEN");

    public boolean isAIAvailable() {
        return token != null && !token.isBlank();
    }

    public String getToken() {
        return token;
    }

    public static final String MOD_ID = "mirainikkicraft";

    public static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, name);
    }

    public static TelemetryManager telemetryManager = new TelemetryManager();

    public Logger logger = LogManager.getLogger();

    public static Map<DiaryHandling.DiaryArchetypes, DiaryArchetype> archetypeRegistry = Map.of(
            DiaryHandling.DiaryArchetypes.ADVENTURE_ARCHETYPE, new AdventureDiary(),
            DiaryHandling.DiaryArchetypes.COMBAT_ARCHETYPE, new CombatDiary()
    );
    public static FutureDiaryMod instance;

    @Override
    public void onInitialize() {
        if (token == null || token.isBlank()) {
            logger.warn("MNC_TOKEN is not set. AI diary generation will be disabled.");
        }

        logger.info("Java classpath:");

        String classpath = System.getProperty("java.class.path");

        for (String entry : classpath.split(
                java.io.File.pathSeparator)) {

            logger.info("Class path: {}", entry);
        }

        instance = this;
        logger.info("Loading");
        ModComponents.initialize();
        logger.info("Loaded components.");
        ModItems.initialize();

        logger.info("Loaded items");

        ModItemGroups.register();
        logger.info("Loaded groups");
        logger.info("Loading commands");
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {


            dispatcher.register(Commands.literal("holon").executes(context -> {
                var player = context.getSource().getPlayerOrException();
                        var tel = telemetryManager.getTelemetryMap().get(player);

                        FutureDiaryMod.instance.logger.info(
                                "Player: {}, Telemetry exists: {}, Level: {}",
                                player.getName().getString(),
                                tel != null,
                                player.level().dimension()
                        );

                        var response = new OpenRouterQueryCaster(telemetryManager.getTelemetryMap().get(player)).wrapFormatQuery();
                        player.sendSystemMessage(
                                Component.literal(response)
                        );
                        return 1;
            }).then(Commands.literal("debug")
                    .then(Commands.literal("structuresVisited").executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        player.sendSystemMessage(Component.literal(telemetryManager.getTelemetryMap().get(player).getStructuresVisited().toString()));
                        return 1;
                    }))
                    .then(Commands.literal("prompt").executes(context -> {
                        var player = context.getSource().getPlayerOrException();
                        var tel =  telemetryManager.getTelemetryMap().get(player);
//                        FutureDiary.instance.logger.info(
//                                "Player: {}, Telemetry exists: {}, Level: {}",
//                                player.getName().getString(),
//                                tel != null,
//                                player.level().dimension()
//                        );
                        var prompt = new OpenRouterQueryCaster(telemetryManager.getTelemetryMap().get(player)).buildPrompt();
                        player.sendSystemMessage(Component.literal(prompt));
                        return 1;
                    }))
            ).then(Commands.literal("refresh").executes(context -> {
                var player = context.getSource().getPlayerOrException();
                var inventory = player.getInventory();

                for (int i = 0; i < inventory.getContainerSize(); i++) {
                    var stack = inventory.getItem(i);

                    if (stack.getItem() instanceof FutureDiaryItem) {
                        DiaryUpdateHelper.updateRetryAfter(player.getUUID(), 0);
                        stack.set(ModComponents.DIARY_REFRESH_STATE, true);
                    }
                }

                inventory.setChanged();
                return 1;
            })));
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register(
                (entity, source, baseDamage, damage, blocked) -> {
                    if (!(entity instanceof ServerPlayer victim))
                        return;

                    if (!(source.getEntity() instanceof Player attacker))
                        return;

                    if (attacker == victim)
                        return;

                    var telemetry = telemetryManager
                            .getTelemetryMap().get(victim);

                    if (telemetry == null)
                        return;

                    boolean shouldRefresh =
                            telemetry.recordPlayerAttack(attacker);

                    if (shouldRefresh) {
                        for (var stack : victim.getInventory()) {
                            if (stack.getItem() instanceof FutureDiaryItem) {
                                stack.set(
                                        ModComponents.DIARY_REFRESH_STATE,
                                        true
                                );
                            }
                        }

                        victim.getInventory().setChanged();
                    }
                }
        );

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long tick = server.getTickCount();

            for (var player : telemetryManager.getTelemetryMap().keySet()) {
                if (server.getPlayerList().getPlayers().contains(player)) {
                    var tel = telemetryManager.getTelemetryMap().get(player);
                    tel.passTime();
                }
            }

            if (tick % 20 == 0) {
                for (var tel : telemetryManager.getTelemetryMap().values()) {
                    tel.updatePlayerDataInfo();
                    tel.syncInventory();
                }
            }
            for (Player player : telemetryManager.getTelemetryMap().keySet()) {
                var data = telemetryManager.getTelemetryMap().get(player);
                player.sendOverlayMessage(Component.literal(String.format("Time: %s", data.formatTime(player.level().getDefaultClockTime()))));
            }
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            logger.info("HOLON connected to Minecraft server");
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            var player = handler.getPlayer();

            var archetypes = FutureDiaryMod.archetypeRegistry.keySet().stream().toList();

            var selected = archetypes.get(
                    new Random().nextInt(archetypes.size())
            );

            DiaryHandling.map.put(player, selected);

            var tel = new PlayerTelemetry(player);
            telemetryManager.mapTelemetry(player, tel);
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, sender) -> {

        });
    }
}
