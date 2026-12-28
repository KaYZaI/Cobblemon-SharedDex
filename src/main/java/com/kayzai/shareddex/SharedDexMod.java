package com.kayzai.shareddex;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.kayzai.shareddex.command.SharedDexCommands;
import com.kayzai.shareddex.config.SharedDexConfig;
import com.kayzai.shareddex.network.SharedDexNetwork;
import com.kayzai.shareddex.pc.GlobalPCManager;
import com.kayzai.shareddex.pc.GlobalPCSavedData;
import com.kayzai.shareddex.pokedex.SharedPokedexSavedData;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SharedDexMod implements ModInitializer {
    public static final String MOD_ID = "cobblemon_shareddex";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static volatile MinecraftServer activeServer;

    public static MinecraftServer getServer() {
        return activeServer;
    }

    @Override
    public void onInitialize() {
        SharedDexConfig.load();
        SharedDexNetwork.registerPayloads();
        SharedDexNetwork.registerServerReceivers();

        ServerLifecycleEvents.SERVER_STARTING.register(server -> activeServer = server);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            activeServer = server;
            // Preload saved data on startup so Global PC & Shared Pokedex are immediately ready
            GlobalPCSavedData.get(server);
            SharedPokedexSavedData.get(server);
            LOGGER.info("Cobblemon SharedDex initialized (Global PC boxes: {}, Sync Pokedex: {})",
                    SharedDexConfig.get().globalPcBoxCount,
                    SharedDexConfig.get().syncPokedex);
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (activeServer == server) {
                activeServer = null;
            }
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            SharedDexNetwork.sendConfigToPlayer(handler.getPlayer());
            GlobalPCManager.onPlayerJoin(server, handler.getPlayer());
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                GlobalPCManager.onPlayerDisconnect(server, handler.getPlayer())
        );

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                SharedDexCommands.register(dispatcher)
        );

        // Optional release protection if server owner sets allowGlobalPcRelease = false in config
        CobblemonEvents.POKEMON_RELEASED_EVENT_PRE.subscribe(Priority.HIGH, event -> {
            if (!SharedDexConfig.get().allowGlobalPcRelease
                    && GlobalPCManager.isGlobalPC(event.getStorage().getUuid())) {
                event.cancel();
            }
        });

        // Lock Global PC box wallpapers so they always keep their distinct yellow theme
        CobblemonEvents.CHANGE_PC_BOX_WALLPAPER_EVENT_PRE.subscribe(Priority.HIGHEST, event -> {
            if (GlobalPCManager.isGlobalPC(event.getBox().getPc())) {
                event.cancel();
            }
        });
    }
}
