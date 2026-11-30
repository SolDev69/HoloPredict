package dev.solcraft.mirainikkicraft.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.solcraft.mirainikkicraft.client.FutureDiaryScreen;
import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.*;

import java.util.Objects;

@Mixin(LocalPlayer.class)
public class MixinLocalPlayer {

    @Shadow
    @Final
    protected Minecraft minecraft;

    @Shadow
    @Final
    public static Logger LOGGER;

//    @Unique

    /**
     * @author
     * @reason
     */
//    @Overwrite
//    public void openItemGui(final ItemStack itemStack, final InteractionHand hand) {
//        WritableBookContent content = itemStack.get(DataComponents.WRITABLE_BOOK_CONTENT);
//        if (content != null) {
//            Object thisObject = this;
//            LOGGER.info("OPEN BOOK MIXIN");
////            this.minecraft.gui.setScreen(new BookEditScreen((LocalPlayer)thisObject, itemStack, hand, content));
//
//            this.minecraft.gui.setScreen(new FutureDiaryScreen(Objects.requireNonNull(getFutureDiaryItem(itemStack)), (LocalPlayer)thisObject, itemStack, hand, content));
//        }
//    }
}
