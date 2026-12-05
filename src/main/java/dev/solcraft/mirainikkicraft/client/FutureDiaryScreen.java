package dev.solcraft.mirainikkicraft.client;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import dev.solcraft.mirainikkicraft.items.ModComponents;

import dev.solcraft.mirainikkicraft.utilities.DiaryUpdateHelper;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;

import java.util.ArrayList;

public class FutureDiaryScreen extends BookViewScreen {

    private final Player owner;
    private final ItemStack stack;

    public FutureDiaryScreen(
            FutureDiaryItem item,
            Player owner,
            ItemStack book,
            InteractionHand hand,
            WritableBookContent content
    ) {
        super(new BookAccess(
                content.pages().stream()
                        .<Component>map(p -> Component.literal(p.raw()))
                        .toList()
        ));

        this.owner = owner;
        this.stack = book;
    }

    @Override
    protected void init() {
        super.init();
        refreshDiary();
    }

    private void refreshDiary() {
        var content = stack.getOrDefault(
                DataComponents.WRITABLE_BOOK_CONTENT,
                WritableBookContent.EMPTY
        );

        boolean empty = content.pages().isEmpty()
                || content.pages().stream()
                .allMatch(page -> page.raw().isBlank());

        int age = stack.getOrDefault(ModComponents.DIARY_AGE, 0);

        boolean refreshState = stack.getOrDefault(
                ModComponents.DIARY_REFRESH_STATE, false
        );

        if (FutureDiaryMod.instance.isAIAvailable()) {
            if (refreshState || age >= 5000 || empty) {
                DiaryUpdateHelper.updateDiary(owner, stack);
            }
        }

        // Retrieve the NEW content after generation.
        content = stack.getOrDefault(
                DataComponents.WRITABLE_BOOK_CONTENT,
                WritableBookContent.EMPTY
        );

        var pages = new ArrayList<>(
                content.pages().stream()
                        .map(Filterable::raw)
                        .toList()
        );

        if (!FutureDiaryMod.instance.isAIAvailable() && empty) {
            pages.clear();
            pages.add("""
                ERROR: AI is not available.
                Please set MNC_TOKEN to a valid OpenRouter API key.
                """);
        }

        setBookAccess(new BookAccess(
                pages.stream()
                        .<Component>map(Component::literal)
                        .toList()
        ));
    }
}