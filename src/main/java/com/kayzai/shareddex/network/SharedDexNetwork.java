package com.kayzai.shareddex.network;

import com.kayzai.shareddex.config.SharedDexConfig;
import com.kayzai.shareddex.pc.GlobalPCManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class SharedDexNetwork {
    private SharedDexNetwork() {
    }

    public static void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(SwitchPCTabPayload.TYPE, SwitchPCTabPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncConfigPayload.TYPE, SyncConfigPayload.CODEC);
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(SwitchPCTabPayload.TYPE, (payload, context) ->
                context.server().execute(() ->
                        GlobalPCManager.handleSwitchTab(context.player(), payload.openGlobal(), payload.requestedBox())
                )
        );
    }

    public static void sendConfigToPlayer(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, SyncConfigPayload.TYPE)) {
            ServerPlayNetworking.send(player, new SyncConfigPayload(SharedDexConfig.get().enableGlobalPc));
        }
    }
}
