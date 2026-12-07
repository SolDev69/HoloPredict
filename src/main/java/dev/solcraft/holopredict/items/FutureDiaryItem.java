package dev.solcraft.holopredict.items;

import com.mojang.logging.LogUtils;
import dev.solcraft.holopredict.HoloPredictEntrypoint;
import dev.solcraft.holopredict.diary.DiaryArchetypes;

import dev.solcraft.holopredict.utilities.DiaryUpdateHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;

import java.util.function.Consumer;

import static dev.solcraft.holopredict.utilities.Helper.ticks;

public class FutureDiaryItem extends WrittenBookItem {
    private static final Logger LOGGER = LogUtils.getLogger();

    public FutureDiaryItem(Properties properties) {
        super(properties);
    }


    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, display, tooltip, flag);

        var archetype = stack.getOrDefault(
                ModComponents.DIARY_ARCHETYPE,
                DiaryArchetypes.ADVENTURE_ARCHETYPE
        );

        var age = stack.getOrDefault(
                ModComponents.DIARY_AGE,
                0
        );

        var unaging = stack.getOrDefault(
                ModComponents.UNAGING,
                false
        );

        switch (archetype) {
            case ADVENTURE_ARCHETYPE ->
                    tooltip.accept(Component.translatable("dev.solcraft.holopredict.adventure_diary")
                            .withStyle(ChatFormatting.GREEN));

            case COMBAT_ARCHETYPE ->
                    tooltip.accept(Component.translatable("dev.solcraft.holopredict.combat_diary")
                            .withStyle(ChatFormatting.RED));
            default ->
                tooltip.accept(Component.translatable("dev.solcraft.holopredict.admin_diary").withStyle(ChatFormatting.DARK_GRAY));
        }

        if (unaging)
            tooltip.accept(Component.translatable("dev.solcraft.holopredict.unaging").withStyle(ChatFormatting.DARK_RED));
//        tooltip.accept(Component.literal(String.format("Age: %s", age)));


    }

    @Override
    public @NonNull InteractionResult use(final Level level, final Player player, final @NonNull InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            player.sendSystemMessage(Component.literal("DEBUG: IS CLIENT SIDE"));
            LocalPlayer clientPlayer = (LocalPlayer) player;
            clientPlayer.openDiaryGUI(itemStack, hand);
        } else {
            player.sendSystemMessage(Component.literal("DEBUG: IS SERVER SIDE"));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }

    private static final long AGE_INTERVAL = ticks(5);
    private static final int REFRESH_INTERVAL = 12;
    private static final int NEARBY_PLAYER_REFRESH_INTERVAL = 2;

    @Override
    public void inventoryTick(
            ItemStack stack,
            ServerLevel level,
            Entity entity,
            EquipmentSlot slot
    ) {
        super.inventoryTick(stack, level, entity, slot);

        boolean unaging = stack.getOrDefault(ModComponents.UNAGING, false);

        if (!(entity instanceof ServerPlayer player))
            return;

        if (DiaryUpdateHelper.isPending(stack))
            return;

        var content = stack.getOrDefault(
                DataComponents.WRITABLE_BOOK_CONTENT,
                WritableBookContent.EMPTY
        );

        boolean empty = content.pages().isEmpty()
                || content.pages().stream()
                .allMatch(page -> page.raw().isBlank());

        if (unaging && !empty)
            return;

        if (empty) {
            stack.set(ModComponents.DIARY_REFRESH_STATE, true);
        }

        int age = stack.getOrDefault(ModComponents.DIARY_AGE, 0);

        if (entity.tickCount % AGE_INTERVAL == 0) {
            stack.set(ModComponents.DIARY_AGE, ++age);
        }

        var telemetry = HoloPredictEntrypoint.telemetryManager
                .getTelemetryMap().get(player);

        boolean nearbyPlayers = telemetry != null
                && telemetry.hasNearbyPlayers();

        int refreshInterval = nearbyPlayers
                ? NEARBY_PLAYER_REFRESH_INTERVAL
                : REFRESH_INTERVAL;

        if (age >= refreshInterval) {
            stack.set(ModComponents.DIARY_REFRESH_STATE, true);
        }

        if (DiaryUpdateHelper.isPending(stack))
            return;

        if (HoloPredictEntrypoint.instance.isAIAvailable()
                && stack.getOrDefault(ModComponents.DIARY_REFRESH_STATE, false)) {
            DiaryUpdateHelper.updateDiary(player, stack, level.getServer());
        }
    }
}
