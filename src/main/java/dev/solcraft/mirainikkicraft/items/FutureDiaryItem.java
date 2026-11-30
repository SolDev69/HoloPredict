package dev.solcraft.mirainikkicraft.items;

import com.mojang.logging.LogUtils;
import net.minecraft.client.player.LocalPlayer;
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
import net.minecraft.world.item.WritableBookItem;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;

public class FutureDiaryItem extends WritableBookItem {
    private static final Logger LOGGER = LogUtils.getLogger();

    public FutureDiaryItem(Properties properties) {
        super(properties);
    }

    private int age = 0;

    @Override
    public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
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

    private static final int AGE_INTERVAL = 20;
    private static final int REFRESH_INTERVAL = 6;

    @Override
    public void inventoryTick(
            ItemStack stack,
            ServerLevel level,
            Entity entity,
            EquipmentSlot slot
    ) {
        super.inventoryTick(stack, level, entity, slot);

        if (!(entity instanceof ServerPlayer player))
            return;

        if (entity.tickCount % AGE_INTERVAL != 0)
            return;

        int age = stack.getOrDefault(
                ModComponents.DIARY_AGE, 0
        ) + 1;

        stack.set(ModComponents.DIARY_AGE, age);
        LOGGER.info("{}", age);
    }
}
