package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.storage.pc.link.PCLink;
import com.cobblemon.mod.common.api.storage.pc.link.PCLinkManager;
import com.kayzai.shareddex.pc.GlobalPCManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(value = PCLinkManager.class, remap = false)
public class PCLinkManagerMixin {
    @Inject(method = "removeLink", at = @At("HEAD"))
    private void shareddex$beforeRemoveLink(UUID playerID, CallbackInfo ci) {
        PCLink existing = PCLinkManager.INSTANCE.getLink(playerID);
        if (existing != null) {
            GlobalPCManager.onLinkRemoved(playerID, existing);
        }
    }
}
