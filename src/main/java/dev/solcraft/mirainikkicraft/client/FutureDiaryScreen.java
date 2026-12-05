package dev.solcraft.mirainikkicraft.client;

import dev.solcraft.mirainikkicraft.items.FutureDiaryItem;
import dev.solcraft.mirainikkicraft.items.ModComponents;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WritableBookContent;

public class FutureDiaryScreen extends BookViewScreen {

    private final Player owner;
    private final InteractionHand hand;

    private WritableBookContent lastContent;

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
        this.hand = hand;
    }

    @Override
    protected void init() {
        super.init();
        lastContent = null;
        refreshDiary();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        refreshDiary();
    }

    private void refreshDiary() {
        var stack = owner.getItemInHand(hand);

        var content = stack.getOrDefault(
                DataComponents.WRITABLE_BOOK_CONTENT,
                WritableBookContent.EMPTY
        );

        if (content.equals(lastContent))
            return;

        lastContent = content;

        var pages = content.pages().stream()
                .<Component>map(p -> Component.literal(p.raw()))
                .toList();

        if (pages.isEmpty() || pages.stream()
                .allMatch(p -> p.getString().isBlank())) {
            pages = java.util.List.of(
                    Component.literal("Generating predictions...")
            );
        }

        setBookAccess(new BookAccess(pages));
    }
}