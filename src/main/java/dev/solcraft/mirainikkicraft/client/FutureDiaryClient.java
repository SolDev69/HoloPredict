package dev.solcraft.mirainikkicraft.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class FutureDiaryClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
    }

//    public void updateOverlay(String message) {
//
//        Minecraft client = Minecraft.getInstance();
//
//        client.execute(() -> {
//            if (client.player != null) {
//                client.player.sendOverlayMessage(
//                        Component.literal(message)
//                );
//            }
//        });
//    }
}
