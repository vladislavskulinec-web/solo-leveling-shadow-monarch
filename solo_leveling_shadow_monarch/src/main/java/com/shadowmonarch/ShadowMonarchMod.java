package com.shadowmonarch;

import com.shadowmonarch.command.ShadowCommands;
import com.shadowmonarch.item.ModItems;
import com.shadowmonarch.system.PlayerProgression;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ShadowMonarchMod implements ModInitializer {
    public static final String MOD_ID = "shadowmonarch";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModItems.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                ShadowCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            server.getPlayerManager().getPlayerList().forEach(PlayerProgression::applyBonuses);
        });
        LOGGER.info("Solo Leveling: Shadow Monarch initialized.");
    }
}
