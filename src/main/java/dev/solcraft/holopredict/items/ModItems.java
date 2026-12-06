package dev.solcraft.holopredict.items;

import dev.solcraft.holopredict.HoloPredictEntrypoint;
import dev.solcraft.holopredict.diary.DiaryArchetype;
import dev.solcraft.holopredict.diary.DiaryHandling;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

    public record ComponentEntry<T>(DataComponentType<T> component, T value) {
        public void apply(ItemStack stack) {
            stack.set(component, value);
        }
    }

    public static ItemStack generateFutureDiary(ComponentEntry<?>... entries) {
        ItemStack stack = new ItemStack(FUTURE_DIARY);
        for (var entry : entries)
            entry.apply(stack);
        return stack;
    }

    ItemStack adventureDiary = generateFutureDiary(
            new ComponentEntry<>(ModComponents.DIARY_ARCHETYPE, DiaryHandling.DiaryArchetypes.ADVENTURE_ARCHETYPE)
    );

    ItemStack combatDiary = generateFutureDiary(
            new ComponentEntry<>(ModComponents.DIARY_ARCHETYPE, DiaryHandling.DiaryArchetypes.COMBAT_ARCHETYPE)
    );

    private static <T extends Item> T register(
            String name,
            Function<Item.Properties, T> factory,
            Item.Properties properties
    ) {
        ResourceKey<Item> key = ResourceKey.create(
                Registries.ITEM,
                HoloPredictEntrypoint.id(name)
        );

        T item = factory.apply(properties.setId(key));

        return Registry.register(
                BuiltInRegistries.ITEM, key, item
        );
    }

    public static void initialize() {}
}