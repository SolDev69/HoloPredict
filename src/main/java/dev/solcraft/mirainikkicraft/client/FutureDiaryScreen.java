package dev.solcraft.mirainikkicraft.client;

import com.mojang.logging.LogUtils;
import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.io.OpenRouterQueryCaster;
import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import dev.solcraft.mirainikkicraft.items.ModComponents;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;

public class FutureDiaryScreen extends BookViewScreen {
    private final Player owner;
    private final FutureDiaryItem item;
    private static final Logger LOGGER = LogUtils.getLogger();
    private final ItemStack stack;
    private final BookViewScreen.BookAccess access;
    public FutureDiaryScreen(final BookViewScreen.BookAccess bookAccess) {
        this(bookAccess, true);
    }

    public FutureDiaryScreen() {
        this(EMPTY_ACCESS, false);
    }

    private FutureDiaryScreen(final BookViewScreen.BookAccess bookAccess, final boolean playTurnSound) {
        super(TITLE);
        this.bookAccess = bookAccess;
        this.playTurnSound = playTurnSound;
    }
    @Override
    protected void init() {
        if (FutureDiaryMod.instance.isAIAvailable()) {
            if (this.access.pages().getFirst().getString().isEmpty()) {
                this.access.pages().getFirst().s
            }
            var age = Objects.requireNonNullElse(this.stack.get(ModComponents.DIARY_AGE), 0);
            if (age >= 5000 || super.pages.isEmpty()) {
                OpenRouterQueryCaster queryCaster = OpenRouterQueryCaster.getInstance(FutureDiaryMod.telemetryManager.telemetry.get(owner));
                var entries = queryCaster.wrapFormatQuery().split("SEPERATOR");
                IO.println(Arrays.toString(entries.clone()));
                for (String entry : entries) {
                    super.pages.add(entry.trim()); // TODO: this could cause issues later, modify prompt to fix.
                }
                this.stack.set(ModComponents.DIARY_AGE, 0);
            }
        } else if (!super.pages.isEmpty() && super.pages.getFirst().isEmpty()) {
            super.pages.clear();
            super.pages.add(
                    """
                    ERROR: AI is not available, new future diaries will show this message.
                    Please set the env variable `MNC_TOKEN` to a valid OpenRouter API key.
                    """
            );
        }
        super.init();
    }
}
