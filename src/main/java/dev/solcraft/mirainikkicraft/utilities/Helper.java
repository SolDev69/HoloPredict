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
}
