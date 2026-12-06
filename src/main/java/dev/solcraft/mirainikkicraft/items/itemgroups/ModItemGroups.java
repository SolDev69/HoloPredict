package dev.solcraft.mirainikkicraft.items.itemgroups;

import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import dev.solcraft.mirainikkicraft.items.ModItems;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModItemGroups {

    public static final ResourceKey<CreativeModeTab> DIARIES_KEY =
            ResourceKey.create(
                    Registries.CREATIVE_MODE_TAB,
                    Identifier.fromNamespaceAndPath(
                            "mirainikkicraft", "diaries"
                    )
            );

    public static final CreativeModeTab DIARIES =
            FabricCreativeModeTab.builder()
                    .title(Component.translatable(
                            "itemGroup.mirainikkicraft.diaries"
                    ))
                    .icon(() -> new ItemStack(ModItems.FUTURE_DIARY))
                    .displayItems((context, output) -> {
                        output.accept(ModItems.generateFutureDiary(DiaryHandling.DiaryArchetypes.ADVENTURE_ARCHETYPE));
                        output.accept(ModItems.generateFutureDiary(DiaryHandling.DiaryArchetypes.COMBAT_ARCHETYPE));
                    })
                    .build();

    public static void register() {
        Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                DIARIES_KEY,
                DIARIES
        );
    }
}