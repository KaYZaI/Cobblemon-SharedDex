package com.kayzai.shareddex.pokedex;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonNetwork;
import com.cobblemon.mod.common.api.pokedex.PokedexManager;
import com.cobblemon.mod.common.api.pokedex.SpeciesDexRecord;
import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.api.storage.player.PlayerInstancedDataStoreManager;
import com.cobblemon.mod.common.api.storage.player.PlayerInstancedDataStoreTypes;
import com.cobblemon.mod.common.net.messages.client.SetClientPlayerDataPacket;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.kayzai.shareddex.SharedDexMod;
import com.kayzai.shareddex.config.SharedDexConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SharedPokedexManager {
    private static boolean syncing = false;

    private SharedPokedexManager() {
    }

    public static boolean isSyncing() {
        return syncing;
    }

    /**
     * Called right before Cobblemon sends a player's instanced data upon joining.
     * Merges the joining player's existing Pokedex into the global Pokedex (if configured),
     * propagates any newly discovered entries to other online players, and pulls all
     * global entries into the joining player's Pokedex silently.
     */
    public static void syncPlayerOnJoin(MinecraftServer server, ServerPlayer player) {
        if (server == null || player == null || !SharedDexConfig.get().syncPokedex) {
            return;
        }
        if (syncing) {
            return;
        }

        syncing = true;
        try {
            PlayerInstancedDataStoreManager dataManager = Cobblemon.INSTANCE.getPlayerDataManager();
            PokedexManager playerDex = dataManager.getPokedexData(player);
            SharedPokedexSavedData sharedData = SharedPokedexSavedData.get(server);

            List<ResourceLocation> newlyDiscoveredForOthers = new ArrayList<>();
            boolean sharedChanged = false;

            if (SharedDexConfig.get().mergeExistingPokedexOnJoin) {
                for (Map.Entry<ResourceLocation, SpeciesDexRecord> entry : playerDex.getSpeciesRecords().entrySet()) {
                    ResourceLocation speciesId = entry.getKey();
                    SpeciesDexRecord playerRecord = entry.getValue();
                    if (speciesId == null || playerRecord == null) {
                        continue;
                    }
                    SpeciesDexRecord globalRecord = sharedData.getOrCreateSpeciesRecord(speciesId);
                    if (SharedPokedexSavedData.mergeSpeciesRecord(globalRecord, playerRecord)) {
                        sharedChanged = true;
                        newlyDiscoveredForOthers.add(speciesId);
                    }
                }
            }

            if (sharedChanged) {
                sharedData.setDirty();
            }

            boolean playerChanged = mergeGlobalIntoPlayer(playerDex, sharedData);
            if (playerChanged) {
                playerDex.clearCalculatedValues();
                dataManager.saveSingle(playerDex, PlayerInstancedDataStoreTypes.INSTANCE.getPOKEDEX());
            }

            if (!newlyDiscoveredForOthers.isEmpty()) {
                for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                    if (other.getUUID().equals(player.getUUID())) {
                        continue;
                    }
                    PokedexManager otherDex = dataManager.getPokedexData(other);
                    boolean otherChanged = false;
                    for (ResourceLocation speciesId : newlyDiscoveredForOthers) {
                        SpeciesDexRecord globalRecord = sharedData.getSpeciesRecords().get(speciesId);
                        if (globalRecord == null) {
                            continue;
                        }
                        SpeciesDexRecord otherRecord = otherDex.getOrCreateSpeciesRecord(speciesId);
                        if (SharedPokedexSavedData.mergeSpeciesRecord(otherRecord, globalRecord)) {
                            otherChanged = true;
                            otherDex.onSpeciesRecordUpdated(otherRecord);
                        }
                    }
                    if (otherChanged) {
                        dataManager.saveSingle(otherDex, PlayerInstancedDataStoreTypes.INSTANCE.getPOKEDEX());
                    }
                }
            }
        } catch (Exception e) {
            SharedDexMod.LOGGER.error("Failed to sync shared Pokedex on join for {}", player.getGameProfile().getName(), e);
        } finally {
            syncing = false;
        }
    }

    /**
     * Called from PokedexManager#onSpeciesRecordUpdated when any player's Pokedex updates
     * (scanning, encountering, capturing, evolving, hatching, leveling, aspect changes, etc.).
     */
    public static void onPlayerSpeciesRecordUpdated(MinecraftServer server, UUID sourcePlayerUuid, SpeciesDexRecord updatedRecord) {
        if (server == null || updatedRecord == null || updatedRecord.id == null || !SharedDexConfig.get().syncPokedex) {
            return;
        }
        if (syncing) {
            return;
        }

        syncing = true;
        try {
            ResourceLocation speciesId = updatedRecord.getId();
            SharedPokedexSavedData sharedData = SharedPokedexSavedData.get(server);
            SpeciesDexRecord globalRecord = sharedData.getOrCreateSpeciesRecord(speciesId);

            boolean globalChanged = SharedPokedexSavedData.mergeSpeciesRecord(globalRecord, updatedRecord);
            if (globalChanged) {
                sharedData.setDirty();
            }

            PlayerInstancedDataStoreManager dataManager = Cobblemon.INSTANCE.getPlayerDataManager();
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (other.getUUID().equals(sourcePlayerUuid)) {
                    continue;
                }
                PokedexManager otherDex = dataManager.getPokedexData(other);
                SpeciesDexRecord otherRecord = otherDex.getOrCreateSpeciesRecord(speciesId);
                if (SharedPokedexSavedData.mergeSpeciesRecord(otherRecord, globalRecord)) {
                    // Sends Cobblemon's native silent incremental SetClientPlayerDataPacket to `other`
                    otherDex.onSpeciesRecordUpdated(otherRecord);
                    dataManager.saveSingle(otherDex, PlayerInstancedDataStoreTypes.INSTANCE.getPOKEDEX());
                }
            }
        } catch (Exception e) {
            SharedDexMod.LOGGER.error("Failed to broadcast Pokedex update for species {}", updatedRecord.id, e);
        } finally {
            syncing = false;
        }
    }

    /**
     * Admin utility: merges all online players' Pokedexes and all Pokemon currently in the Global PC,
     * then sends a full silent Pokedex update to every online player.
     */
    public static int resyncAllOnlinePlayers(MinecraftServer server, PCStore globalPc) {
        if (server == null || !SharedDexConfig.get().syncPokedex) {
            return 0;
        }

        syncing = true;
        try {
            PlayerInstancedDataStoreManager dataManager = Cobblemon.INSTANCE.getPlayerDataManager();
            SharedPokedexSavedData sharedData = SharedPokedexSavedData.get(server);
            boolean sharedChanged = false;

            // Merge every online player's Pokedex into global
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                PokedexManager playerDex = dataManager.getPokedexData(player);
                for (Map.Entry<ResourceLocation, SpeciesDexRecord> entry : playerDex.getSpeciesRecords().entrySet()) {
                    if (entry.getKey() == null || entry.getValue() == null) {
                        continue;
                    }
                    SpeciesDexRecord globalRecord = sharedData.getOrCreateSpeciesRecord(entry.getKey());
                    if (SharedPokedexSavedData.mergeSpeciesRecord(globalRecord, entry.getValue())) {
                        sharedChanged = true;
                    }
                }
            }

            // Also ensure any Pokemon stored in the Global PC is registered as OWNED
            if (globalPc != null) {
                for (Pokemon pokemon : globalPc) {
                    if (pokemon != null && SharedPokedexSavedData.registerPokemonAsOwned(sharedData, pokemon)) {
                        sharedChanged = true;
                    }
                }
            }

            if (sharedChanged) {
                sharedData.setDirty();
            }

            // Push full merged global Pokedex to every online player
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                PokedexManager playerDex = dataManager.getPokedexData(player);
                mergeGlobalIntoPlayer(playerDex, sharedData);
                playerDex.clearCalculatedValues();
                dataManager.saveSingle(playerDex, PlayerInstancedDataStoreTypes.INSTANCE.getPOKEDEX());
                CobblemonNetwork.INSTANCE.sendPacket(
                        player,
                        new SetClientPlayerDataPacket(
                                PlayerInstancedDataStoreTypes.INSTANCE.getPOKEDEX(),
                                playerDex.toClientData(),
                                false
                        )
                );
            }

            return sharedData.getSpeciesRecords().size();
        } finally {
            syncing = false;
        }
    }

    private static boolean mergeGlobalIntoPlayer(PokedexManager playerDex, SharedPokedexSavedData sharedData) {
        boolean playerChanged = false;
        for (Map.Entry<ResourceLocation, SpeciesDexRecord> entry : sharedData.getSpeciesRecords().entrySet()) {
            ResourceLocation speciesId = entry.getKey();
            SpeciesDexRecord globalRecord = entry.getValue();
            if (speciesId == null || globalRecord == null) {
                continue;
            }
            SpeciesDexRecord playerRecord = playerDex.getOrCreateSpeciesRecord(speciesId);
            if (SharedPokedexSavedData.mergeSpeciesRecord(playerRecord, globalRecord)) {
                playerChanged = true;
            }
        }
        return playerChanged;
    }
}
