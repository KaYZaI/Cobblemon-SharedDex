package com.kayzai.shareddex.client;

import com.kayzai.shareddex.SharedDexMod;
import com.kayzai.shareddex.network.SyncConfigPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class SharedDexClientMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SyncConfigPayload.TYPE, (payload, context) ->
                context.client().execute(() -> SharedDexClientState.setGlobalPcEnabled(payload.globalPcEnabled()))
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(SharedDexClientState::reset)
        );

        SharedDexMod.LOGGER.info("Cobblemon SharedDex Client initialized");
    }
}
