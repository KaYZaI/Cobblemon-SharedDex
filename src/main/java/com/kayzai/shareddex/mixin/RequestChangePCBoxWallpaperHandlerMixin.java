package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.api.storage.pc.link.PCLinkManager;
import com.cobblemon.mod.common.net.messages.server.storage.pc.RequestChangePCBoxWallpaperPacket;
import com.cobblemon.mod.common.net.serverhandling.storage.pc.RequestChangePCBoxWallpaperHandler;
import com.kayzai.shareddex.pc.GlobalPCManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RequestChangePCBoxWallpaperHandler.class, remap = false)
public class RequestChangePCBoxWallpaperHandlerMixin {
    @Inject(
            method = "handle(Lcom/cobblemon/mod/common/net/messages/server/storage/pc/RequestChangePCBoxWallpaperPacket;Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("TAIL")
    )
    private void shareddex$broadcastWallpaperToGlobalObservers(RequestChangePCBoxWallpaperPacket packet, MinecraftServer server, ServerPlayer player, CallbackInfo ci) {
        PCStore pc = PCLinkManager.INSTANCE.getPC(player);
        if (GlobalPCManager.isGlobalPC(pc)) {
            GlobalPCManager.broadcastBoxWallpaperToOtherObservers(server, pc, player, packet.getBoxNumber());
        }
    }
}
