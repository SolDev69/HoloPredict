package dev.solcraft.holopredict.items;

import dev.solcraft.holopredict.HoloPredictEntrypoint;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class ModItemIds {
    public static ResourceKey<Item> create(String name) {
        // Create the item key.
        return ResourceKey.create(Registries.ITEM, HoloPredictEntrypoint.id(name));
    }
}