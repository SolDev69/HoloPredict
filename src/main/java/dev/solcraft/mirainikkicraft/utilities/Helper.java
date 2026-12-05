package dev.solcraft.mirainikkicraft.utilities;

import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.apache.logging.log4j.Logger;

public class Helper {

    public static final String SEPERATION_STRING = "SEPERATOR";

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
