package dev.solcraft.mirainikkicraft.items;

import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class ModItemIds {
    public static ResourceKey<Item> create(String name) {
        // Create the item key.
        return ResourceKey.create(Registries.ITEM, FutureDiaryMod.id(name));
    }
}