package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.storage.player.PlayerInstancedDataStoreManager;
import com.kayzai.shareddex.pokedex.SharedPokedexManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerInstancedDataStoreManager.class, remap = false)
public class PlayerInstancedDataStoreManagerMixin {
    @Inject(method = "syncAllToPlayer", at = @At("HEAD"))
    private void shareddex$beforeSyncAllToPlayer(ServerPlayer player, CallbackInfo ci) {
        if (player != null && player.getServer() != null) {
            SharedPokedexManager.syncPlayerOnJoin(player.getServer(), player);
        }
    }
}
