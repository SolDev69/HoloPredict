package dev.solcraft.mirainikkicraft.client;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.io.OpenRouterQueryCaster;
import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import dev.solcraft.mirainikkicraft.items.ModComponents;

import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;

import java.util.ArrayList;
import java.util.Objects;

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

        var pages = new ArrayList<>(
                content.pages().stream()
                        .map(Filterable::raw)
                        .toList()
        );

        if (pages.size() == 1 && pages.getFirst().isEmpty()) {
            pages.clear();
        }

        if (FutureDiaryMod.instance.isAIAvailable()) {
            var age = Objects.requireNonNullElse(
                    stack.get(ModComponents.DIARY_AGE), 0
            );

            if (age >= 5000 || pages.isEmpty()) {
                var queryCaster = OpenRouterQueryCaster.getInstance(
                        FutureDiaryMod.telemetryManager.getTelemetryMap().get(owner)
                );

                var entries = queryCaster.wrapFormatQuery()
                        .split("SEPERATOR");

                pages.clear();

                for (String entry : entries) {
                    pages.add(entry.trim());
                }

                stack.set(ModComponents.DIARY_AGE, 0);
            }
        } else if (pages.isEmpty()) {
            pages.add("""
                    ERROR: AI is not available.
                    Please set MNC_TOKEN to a valid OpenRouter API key.
                    """);
        }

        stack.set(
                DataComponents.WRITABLE_BOOK_CONTENT,
                new WritableBookContent(
                        pages.stream()
                                .map(Filterable::passThrough)
                                .toList()
                )
        );

        setBookAccess(new BookAccess(
                pages.stream()
                        .<Component>map(Component::literal)
                        .toList()
        ));
    }
}