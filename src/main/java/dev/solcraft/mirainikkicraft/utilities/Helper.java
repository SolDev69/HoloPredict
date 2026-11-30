package dev.solcraft.mirainikkicraft.utilities;

import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import net.minecraft.world.item.ItemStack;

public class Helper {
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
}
