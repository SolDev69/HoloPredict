package dev.solcraft.mirainikkicraft.utilities;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.io.OpenRouterQueryCaster;
import dev.solcraft.mirainikkicraft.items.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import org.apache.logging.log4j.LogManager;

import java.util.Arrays;
import java.util.List;

public class DiaryUpdateHelper {

    public static void updateDiary(Player owner, ItemStack stack) {
        var queryCaster = OpenRouterQueryCaster.getInstance(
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
}