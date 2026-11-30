package dev.solcraft.mirainikkicraft;

import dev.solcraft.mirainikkicraft.client.FutureDiaryScreen;
import dev.solcraft.mirainikkicraft.utilities.Helper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;

public interface LocalPlayerDiary {
    default void openDiaryGUI(final ItemStack itemStack, final InteractionHand hand) {
        LocalPlayer localPlayer = (LocalPlayer) (Object) this;
        WritableBookContent content = itemStack.get(DataComponents.WRITABLE_BOOK_CONTENT);
        if (content != null) {
            Minecraft.getInstance().gui.setScreen(new FutureDiaryScreen(Helper.getFutureDiaryItem(itemStack), localPlayer, itemStack, hand, content));
        } else {
            localPlayer.sendSystemMessage(Component.literal("ERROR: content is null"));
        }
        IO.println("INJECTION WORKED!");
    }
}
