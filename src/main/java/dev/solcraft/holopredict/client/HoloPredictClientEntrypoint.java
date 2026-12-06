package dev.solcraft.holopredict.client;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;


public class HoloPredictClientEntrypoint implements ClientModInitializer {
    private static Logger logger = LogManager.getLogger();
    @Override
    public void onInitializeClient() {
        logger.info("Hello from client entrypoint");
    }

}
