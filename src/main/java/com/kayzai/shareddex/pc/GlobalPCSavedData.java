package com.kayzai.shareddex.pc;

import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.kayzai.shareddex.SharedDexMod;
import com.kayzai.shareddex.config.SharedDexConfig;
import kotlin.Unit;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class GlobalPCSavedData extends SavedData {
    private static final String DATA_NAME = SharedDexMod.MOD_ID + "_global_pc";

    private static final SavedData.Factory<GlobalPCSavedData> FACTORY =
            new SavedData.Factory<>(GlobalPCSavedData::createFresh, GlobalPCSavedData::load, null);

    private final PCStore globalPC;

    private GlobalPCSavedData(PCStore globalPC) {
        this.globalPC = globalPC;
        this.globalPC.getObservingUUIDs().clear();
        this.globalPC.getAnyChangeObservable().subscribe(unit -> this.setDirty());
    }

    public static GlobalPCSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public PCStore getGlobalPC() {
        return globalPC;
    }

    private static GlobalPCSavedData createFresh() {
        PCStore pc = createBaseStore();
        int targetBoxes = SharedDexConfig.get().globalPcBoxCount;
        pc.resize(targetBoxes, true, pokemon -> {
            pc.relocateEvictedBoxPokemon(pokemon);
            return Unit.INSTANCE;
        });
        GlobalPCManager.enforceGlobalWallpaper(pc);
        pc.initialize();
        GlobalPCSavedData data = new GlobalPCSavedData(pc);
        data.setDirty();
        return data;
    }

    private static GlobalPCSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        PCStore pc = createBaseStore();
        RegistryAccess registryAccess = resolveRegistryAccess(registries);
        if (tag.contains("PCStore", Tag.TAG_COMPOUND) && registryAccess != null) {
            pc.loadFromNBT(tag.getCompound("PCStore"), registryAccess);
        }

        int targetBoxes = SharedDexConfig.get().globalPcBoxCount;
        boolean resized = false;
        if (pc.getBoxes().size() != targetBoxes) {
            pc.resize(targetBoxes, true, pokemon -> {
                pc.relocateEvictedBoxPokemon(pokemon);
                return Unit.INSTANCE;
            });
            resized = true;
        }
        boolean wallpaperUpdated = GlobalPCManager.enforceGlobalWallpaper(pc);
        // Always initialize AFTER loadFromNBT & resize so every PCBox emits changes to pcChangeObservable
        pc.initialize();

        GlobalPCSavedData data = new GlobalPCSavedData(pc);
        if (resized || wallpaperUpdated) {
            data.setDirty();
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        RegistryAccess registryAccess = resolveRegistryAccess(registries);
        if (registryAccess != null) {
            CompoundTag pcTag = new CompoundTag();
            globalPC.saveToNBT(pcTag, registryAccess);
            tag.put("PCStore", pcTag);
        }
        return tag;
    }

    private static PCStore createBaseStore() {
        return new PCStore(
                GlobalPCManager.GLOBAL_PC_UUID,
                Component.translatable("cobblemon_shareddex.pc.global_name")
        );
    }

    private static RegistryAccess resolveRegistryAccess(HolderLookup.Provider registries) {
        if (registries instanceof RegistryAccess ra) {
            return ra;
        }
        MinecraftServer server = SharedDexMod.getServer();
        return server != null ? server.registryAccess() : null;
    }
}
