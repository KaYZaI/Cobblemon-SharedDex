package com.kayzai.shareddex.mixin;

import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.api.storage.pc.link.PCLinkManager;
import com.cobblemon.mod.common.net.messages.server.storage.SwapPCPartyPokemonPacket;
import com.cobblemon.mod.common.net.serverhandling.storage.SwapPCPartyPokemonHandler;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.kayzai.shareddex.pc.GlobalPCManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SwapPCPartyPokemonHandler.class, remap = false)
public class SwapPCPartyPokemonHandlerMixin {
    @Inject(
            method = "handle(Lcom/cobblemon/mod/common/net/messages/server/storage/SwapPCPartyPokemonPacket;Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("TAIL")
    )
    private void shareddex$cleanupSwappedUuidInGlobalPC(SwapPCPartyPokemonPacket packet, MinecraftServer server, ServerPlayer player, CallbackInfo ci) {
        PCStore pc = PCLinkManager.INSTANCE.getPC(player);
        if (!GlobalPCManager.isGlobalPC(pc)) {
            return;
        }
        // Cobblemon swaps party.set(partyPos, pcPokemon) before pc.set(pcPos, partyPokemon),
        // which can leave pcPokemon's UUID stale in pc.pokemonByUuid. Remove it if it moved out.
        Pokemon currentAtSlot = pc.get(packet.getPcPosition());
        if (currentAtSlot == null || !currentAtSlot.getUuid().equals(packet.getPcPokemonID())) {
            ((PokemonStoreAccessor) pc).shareddex$getPokemonByUuid().remove(packet.getPcPokemonID());
        }
        GlobalPCManager.markDirty(server);
    }
}
