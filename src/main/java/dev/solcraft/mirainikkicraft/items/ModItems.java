package dev.solcraft.mirainikkicraft.items;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.WritableBookContent;

import java.util.function.Function;

public class ModItems {

    public static final FutureDiaryItem FUTURE_DIARY = register(
            "future_diary",
            FutureDiaryItem::new,
            new Item.Properties().stacksTo(1).component(
                    DataComponents.WRITABLE_BOOK_CONTENT,
                    WritableBookContent.EMPTY
            ).component(
                    ModComponents.DIARY_AGE,
                    0
            ).component(
                    ModComponents.DIARY_REFRESH_STATE,
                    true
            )
    );

    private static <T extends Item> T register(
            String name,
            Function<Item.Properties, T> factory,
            Item.Properties properties
    ) {
        ResourceKey<Item> key = ResourceKey.create(
                Registries.ITEM,
                FutureDiaryMod.id(name)
        );

        T item = factory.apply(properties.setId(key));

        return Registry.register(
                BuiltInRegistries.ITEM, key, item
        );
    }

    public static void initialize() {}
}