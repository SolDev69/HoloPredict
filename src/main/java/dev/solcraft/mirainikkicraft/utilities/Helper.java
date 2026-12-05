package dev.solcraft.mirainikkicraft.utilities;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.io.OpenRouterQueryCaster;
import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import dev.solcraft.mirainikkicraft.items.ModComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

public class Helper {
    public static final boolean FORCE_REFRESH_DIARIES = false;

    public static FutureDiaryItem getFutureDiaryItem(ItemStack itemStack) {
        var item = itemStack.getItem();
        if (item instanceof FutureDiaryItem) {
            return (FutureDiaryItem) item;
        }
        return null;
    }

    public static long seconds(long ticksPassed) {
        return ticksPassed / 20;
    }

    public static long ticks(long seconds) {
        return seconds * 20L;
    }


    public static void logAndPrint(Logger logger, String message, Player player) {
        logger.info(message);
        player.sendSystemMessage(Component.literal(message));

    }
}
