package dev.solcraft.holopredict.items;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.solcraft.holopredict.HoloPredictEntrypoint;
import dev.solcraft.holopredict.diary.DiaryHandling;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

import java.util.Locale;

public class ModComponents {

    public static final DataComponentType<Integer> DIARY_AGE =
            Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    HoloPredictEntrypoint.id("diary_age"),
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build()
            );

    public static final DataComponentType<Boolean> UNAGING =
            Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    HoloPredictEntrypoint.id("unaging"),
                    DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build()
            );

    public static final DataComponentType<Boolean> DIARY_REFRESH_STATE =
            Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    HoloPredictEntrypoint.id("refresh_state"),
                    DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build()
            );

    public static final DataComponentType<DiaryHandling.DiaryArchetypes> DIARY_ARCHETYPE =
            Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    HoloPredictEntrypoint.id("archetype"),
                    DataComponentType.<DiaryHandling.DiaryArchetypes>builder()
                            .persistent(Codec.STRING.comapFlatMap(
                                    value -> {
                                        try {
                                            return DataResult.success(
                                                    DiaryHandling.DiaryArchetypes.valueOf(
                                                            value.toUpperCase(Locale.ROOT)
                                                    )
                                            );
                                        } catch (IllegalArgumentException e) {
                                            return DataResult.error(
                                                    () -> "Unknown diary archetype: " + value
                                            );
                                        }
                                    },
                                    value -> value.name().toLowerCase(Locale.ROOT)
                            ))
                            .build()
            );

    public static void initialize() {}
}