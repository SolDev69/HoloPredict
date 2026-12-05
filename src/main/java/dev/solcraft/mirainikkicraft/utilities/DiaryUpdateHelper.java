package dev.solcraft.mirainikkicraft.utilities;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.io.OpenRouterQueryCaster;
import dev.solcraft.mirainikkicraft.items.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import org.apache.logging.log4j.LogManager;

import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DiaryUpdateHelper {

    private static final Set<ItemStack> pending =
            Collections.newSetFromMap(new IdentityHashMap<>());

    public static void updateDiary(Player owner, ItemStack stack) {
        var queryCaster = new OpenRouterQueryCaster(
                FutureDiaryMod.telemetryManager.getTelemetryMap().get(owner)
        );

        var pages = Arrays.stream(queryCaster.wrapFormatQuery().split(Helper.SEPERATION_STRING))
                .map(String::trim)
                .map(Filterable::passThrough)
                .toList();

        stack.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(pages));
        Helper.logAndPrint(LogManager.getLogger(), "UPDATE DIARY CALLED", owner);
        stack.set(ModComponents.DIARY_AGE, 0);
        stack.set(ModComponents.DIARY_REFRESH_STATE, false);
    }


    public static boolean isPending(ItemStack stack) {
        return pending.contains(stack);
    }

    private static final Map<UUID, Long> retryAfter =
            new HashMap<>();

    public static void updateRetryAfter(UUID uuid, long time) {
        retryAfter.put(uuid, time);
    }

    private static final long RETRY_COOLDOWN = 30_000;

    public static void updateDiary(
            ServerPlayer owner,
            ItemStack stack,
            MinecraftServer server
    ) {
        if (!FutureDiaryMod.instance.isAIAvailable())
            return;

        if (System.currentTimeMillis() <
                retryAfter.getOrDefault(owner.getUUID(), 0L)) {
            return;
        }

        if (!pending.add(stack))
            return;

        stack.set(
                ModComponents.DIARY_REFRESH_STATE,
                false
        );

        try {
            var queryCaster = new OpenRouterQueryCaster(
                    FutureDiaryMod.telemetryManager
                            .getTelemetryMap().get(owner)
            );

            var prompt = queryCaster.buildPrompt();

            CompletableFuture
                    .supplyAsync(() -> queryCaster.wrapFormatQuery(prompt))
                    .whenComplete((response, error) -> server.execute(() -> {
                        try {
                            if (error != null) {
                                retryAfter.put(
                                        owner.getUUID(),
                                        System.currentTimeMillis() + RETRY_COOLDOWN
                                );

                                stack.set(ModComponents.DIARY_REFRESH_STATE, true);

                                FutureDiaryMod.instance.logger.error(
                                        "Diary generation failed", error
                                );

                                owner.sendSystemMessage(
                                        Component.literal(
                                                "Diary generation failed. Retrying in 30 seconds."
                                        )
                                );

                                return;
                            }

                            var pages = Arrays.stream(
                                            response.split(Helper.SEPERATION_STRING)
                                    )
                                    .map(String::trim)
                                    .filter(entry -> !entry.isBlank())
                                    .map(Filterable::passThrough)
                                    .toList();

                            stack.set(
                                    DataComponents.WRITABLE_BOOK_CONTENT,
                                    new WritableBookContent(pages)
                            );

                            stack.set(ModComponents.DIARY_AGE, 0);

                            owner.getInventory().setChanged();

                            var msg = String.format(
                                    "Diary successfully updated for %s",
                                    owner.getName().getString()
                            );
                            FutureDiaryMod.instance.logger.info(msg);
                            Helper.logAndPrint(LogManager.getLogger(), msg,  owner);

                            retryAfter.remove(owner.getUUID());
                        } finally {
                            pending.remove(stack);
                        }
                    }));

        } catch (Exception e) {
            pending.remove(stack);

            retryAfter.put(
                    owner.getUUID(),
                    System.currentTimeMillis() + RETRY_COOLDOWN
            );

            stack.set(ModComponents.DIARY_REFRESH_STATE, true);

            FutureDiaryMod.instance.logger.error(
                    "Failed to initiate diary update", e
            );
        }
    }
}