package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.pokedex.PokedexManager;
import com.cobblemon.mod.common.api.pokedex.SpeciesDexRecord;
import com.kayzai.shareddex.SharedDexMod;
import com.kayzai.shareddex.pokedex.SharedPokedexManager;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(value = PokedexManager.class, remap = false)
public abstract class PokedexManagerMixin {
    @Shadow
    public abstract UUID getUuid();

    @Inject(method = "onSpeciesRecordUpdated", at = @At("TAIL"))
    private void shareddex$onSpeciesRecordUpdated(SpeciesDexRecord speciesDexRecord, CallbackInfo ci) {
        if (SharedPokedexManager.isSyncing()) {
            return;
        }
        MinecraftServer server = SharedDexMod.getServer();
        if (server != null) {
            SharedPokedexManager.onPlayerSpeciesRecordUpdated(server, this.getUuid(), speciesDexRecord);
        }
    }
}
