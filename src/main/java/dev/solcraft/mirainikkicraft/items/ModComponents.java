package dev.solcraft.mirainikkicraft.items;

import com.mojang.serialization.Codec;
import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

public class ModComponents {

    public static final DataComponentType<Integer> DIARY_AGE =
            Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    FutureDiaryMod.id("diary_age"),
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build()
            );

    public static final DataComponentType<Boolean> DIARY_REFRESH_STATE =
            Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    FutureDiaryMod.id("refresh_state"),
                    DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build()
            );

    public static void initialize() {}
}