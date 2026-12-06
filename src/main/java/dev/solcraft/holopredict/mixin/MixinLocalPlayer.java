package dev.solcraft.holopredict.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.*;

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
