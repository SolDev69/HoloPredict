package dev.solcraft.holopredict.items.itemgroups;

import dev.solcraft.holopredict.HoloPredictEntrypoint;
import dev.solcraft.holopredict.diary.DiaryHandling;
import dev.solcraft.holopredict.items.ModComponents;
import dev.solcraft.holopredict.items.ModItems;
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
                    HoloPredictEntrypoint.id("diaries")
            );

    public static final CreativeModeTab DIARIES =
            FabricCreativeModeTab.builder()
                    .title(Component.translatable(
                            "itemGroup.holopredict.diaries"
                    ))
                    .icon(() -> new ItemStack(ModItems.FUTURE_DIARY))
                    .displayItems((context, output) -> {
                        var adventureDiary = new ModItems.ComponentEntry<>(ModComponents.DIARY_ARCHETYPE, DiaryHandling.DiaryArchetypes.ADVENTURE_ARCHETYPE);
                        var combatDiary = new ModItems.ComponentEntry<>(ModComponents.DIARY_ARCHETYPE, DiaryHandling.DiaryArchetypes.COMBAT_ARCHETYPE);
                        output.accept(ModItems.generateFutureDiary(adventureDiary));
                        output.accept(ModItems.generateFutureDiary(combatDiary));
                        output.accept(ModItems.generateFutureDiary(
                                adventureDiary,
                                new ModItems.ComponentEntry<>(ModComponents.UNAGING, true)
                        ));
                        output.accept(ModItems.generateFutureDiary(
                                combatDiary,
                                new ModItems.ComponentEntry<>(ModComponents.UNAGING, true)
                        ));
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