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

//        var entries = queryCaster.wrapFormatQuery()
//                .split("SEPERATOR");

        var pages = Arrays.stream(queryCaster.wrapFormatQuery().split("SEPERATOR"))
                .map(String::trim)
                .map(Filterable::passThrough)
                .toList();

        stack.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(pages));
        Helper.logAndPrint(LogManager.getLogger(), "UPDATE DIARY CALLED", owner);
        stack.set(ModComponents.DIARY_AGE, 0);
        stack.set(ModComponents.DIARY_REFRESH_STATE, false);
    }

    public static void updateDiary(
            ServerPlayer owner,
            ItemStack stack,
            MinecraftServer server
    ) {
        if (!FutureDiaryMod.instance.isAIAvailable())
            return;

        if (!pending.add(stack))
            return;

        try {
            var queryCaster = new OpenRouterQueryCaster(
                    FutureDiaryMod.telemetryManager
                            .getTelemetryMap().get(owner)
            );

            var prompt = queryCaster.buildQuery();

            CompletableFuture
                    .supplyAsync(() -> queryCaster.wrapFormatQuery(prompt))
                    .whenComplete((response, error) -> server.execute(() -> {
                        try {
                            if (error != null) {
                                var diaryFailed = "Diary generation failed";
                                FutureDiaryMod.instance.logger.error(
                                        diaryFailed, error
                                );
                                owner.sendSystemMessage(Component.literal(diaryFailed));
                                return;
                            }

                            var pages = Arrays.stream(
                                            response.split("SEPERATOR")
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
                            stack.set(
                                    ModComponents.DIARY_REFRESH_STATE,
                                    false
                            );

                            owner.getInventory().setChanged();

                            var msg = String.format(
                                    "Diary successfully updated for %s",
                                    owner.getName().getString()
                            );
                            FutureDiaryMod.instance.logger.info(msg);
                            Helper.logAndPrint(LogManager.getLogger(), msg,  owner);

                        } finally {
                            pending.remove(stack);
                        }
                    }));

        } catch (Exception e) {
            pending.remove(stack);
            FutureDiaryMod.instance.logger.error(
                    "Failed to initiate diary update", e
            );
        }
    }
}