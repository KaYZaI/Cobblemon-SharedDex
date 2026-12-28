package com.kayzai.shareddex.pc;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.CobblemonNetwork;
import com.cobblemon.mod.common.api.net.NetworkPacket;
import com.cobblemon.mod.common.api.storage.pc.PCBox;
import com.cobblemon.mod.common.api.storage.pc.PCStore;
import com.cobblemon.mod.common.api.storage.pc.link.PCLink;
import com.cobblemon.mod.common.api.storage.pc.link.PCLinkManager;
import com.cobblemon.mod.common.api.storage.pc.link.ProximityPCLink;
import com.cobblemon.mod.common.block.entity.PCBlockEntity;
import com.cobblemon.mod.common.net.messages.client.storage.pc.ClosePCPacket;
import com.cobblemon.mod.common.net.messages.client.storage.pc.OpenPCPacket;
import com.cobblemon.mod.common.net.messages.client.storage.pc.RenamePCBoxPacket;
import com.cobblemon.mod.common.net.messages.client.storage.pc.SetPCBoxPacket;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import com.kayzai.shareddex.SharedDexMod;
import com.kayzai.shareddex.config.SharedDexConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class GlobalPCManager {
    public static final UUID GLOBAL_PC_UUID =
            UUID.nameUUIDFromBytes("cobblemon_shareddex:global_pc".getBytes(StandardCharsets.UTF_8));

    /** Cobblemon's built-in yellow PC box wallpaper (with matching yellow screen glow). */
    public static final ResourceLocation GLOBAL_PC_WALLPAPER =
            ResourceLocation.fromNamespaceAndPath("cobblemon", "textures/gui/pc/wallpaper/basic/wallpaper_basic_03.png");

    private GlobalPCManager() {
    }

    public static boolean isGlobalPC(UUID storeUuid) {
        return GLOBAL_PC_UUID.equals(storeUuid);
    }

    public static boolean isGlobalPC(PCStore store) {
        return store != null && GLOBAL_PC_UUID.equals(store.getUuid());
    }

    public static PCStore getGlobalPC(MinecraftServer server) {
        return GlobalPCSavedData.get(server).getGlobalPC();
    }

    public static void markDirty(MinecraftServer server) {
        if (server != null) {
            GlobalPCSavedData.get(server).setDirty();
        }
    }

    /**
     * Pre-syncs the Global PC to a joining player once on login (mirroring how Cobblemon syncs personal PCs),
     * so switching between Personal PC and Global PC requires only a single instant OpenPCPacket.
     */
    public static void onPlayerJoin(MinecraftServer server, ServerPlayer player) {
        if (server == null || player == null || !SharedDexConfig.get().enableGlobalPc) {
            return;
        }
        PCStore globalPC = getGlobalPC(server);
        if (enforceGlobalWallpaper(globalPC)) {
            markDirty(server);
        }
        globalPC.addObserver(player);
    }

    /**
     * Switches a player between their personal PC and the shared Global PC.
     * Strictly requires an active, permitted ProximityPCLink to a physical PCBlockEntity.
     */
    public static void handleSwitchTab(ServerPlayer player, boolean openGlobal, int requestedBox) {
        if (player == null || player.getServer() == null || !SharedDexConfig.get().enableGlobalPc) {
            return;
        }
        if (PlayerExtensionsKt.isInBattle(player)) {
            return;
        }

        PCLink currentLink = PCLinkManager.INSTANCE.getLink(player.getUUID());
        if (!(currentLink instanceof ProximityPCLink proximityLink) || !proximityLink.isPermitted(player)) {
            new ClosePCPacket(null).sendToPlayer(player);
            return;
        }

        Level world = proximityLink.getWorld();
        if (world == null) {
            new ClosePCPacket(null).sendToPlayer(player);
            return;
        }
        BlockEntity be = world.getBlockEntity(proximityLink.getPos());
        if (!(be instanceof PCBlockEntity pcBlockEntity)) {
            PCLinkManager.INSTANCE.removeLink(player.getUUID());
            new ClosePCPacket(null).sendToPlayer(player);
            return;
        }

        MinecraftServer server = player.getServer();
        PCStore globalPC = getGlobalPC(server);
        PCStore personalPC = Cobblemon.INSTANCE.getStorage().getPC(player);

        if (openGlobal) {
            // Fallback sync only if player wasn't registered yet; normally already pre-synced on join
            if (!globalPC.getObservingUUIDs().contains(player.getUUID())) {
                if (enforceGlobalWallpaper(globalPC)) {
                    markDirty(server);
                }
                globalPC.addObserver(player);
            }

            ProximityPCLink newLink = new ProximityPCLink(
                    globalPC,
                    player.getUUID(),
                    pcBlockEntity,
                    proximityLink.getMaxDistance()
            );
            PCLinkManager.INSTANCE.addLink(newLink);

            int clampedBox = clampBox(requestedBox, globalPC);
            new OpenPCPacket(globalPC, clampedBox, Boolean.TRUE).sendToPlayer(player);
        } else {
            if (personalPC == null) {
                PCLinkManager.INSTANCE.removeLink(player.getUUID());
                new ClosePCPacket(null).sendToPlayer(player);
                return;
            }

            ProximityPCLink newLink = new ProximityPCLink(
                    personalPC,
                    player.getUUID(),
                    pcBlockEntity,
                    proximityLink.getMaxDistance()
            );
            PCLinkManager.INSTANCE.addLink(newLink);

            int clampedBox = clampBox(requestedBox, personalPC);
            new OpenPCPacket(personalPC, clampedBox, Boolean.TRUE).sendToPlayer(player);
        }
    }

    public static void onPlayerDisconnect(MinecraftServer server, ServerPlayer player) {
        if (player == null) {
            return;
        }
        PCLinkManager.INSTANCE.removeLink(player.getUUID());
        if (server != null) {
            try {
                getGlobalPC(server).removeObserver(player.getUUID());
            } catch (Exception e) {
                SharedDexMod.LOGGER.debug("Skipping Global PC observer cleanup on disconnect", e);
            }
        }
    }

    public static int getActiveViewerCount(MinecraftServer server) {
        if (server == null) {
            return 0;
        }
        int count = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PCLink link = PCLinkManager.INSTANCE.getLink(player.getUUID());
            if (link != null && isGlobalPC(link.getPc())) {
                count++;
            }
        }
        return count;
    }

    public static boolean enforceGlobalWallpaper(PCStore globalPC) {
        if (globalPC == null) {
            return false;
        }
        boolean changed = false;
        for (PCBox box : globalPC.getBoxes()) {
            if (!GLOBAL_PC_WALLPAPER.equals(box.getWallpaper())) {
                box.setWallpaper(GLOBAL_PC_WALLPAPER);
                changed = true;
            }
        }
        return changed;
    }

    public static void broadcastBoxSortToOtherObservers(MinecraftServer server, PCStore pc, ServerPlayer exclude, int boxNumber) {
        if (!isGlobalPC(pc) || boxNumber < 0 || boxNumber >= pc.getBoxes().size()) {
            return;
        }
        PCBox box = pc.getBoxes().get(boxNumber);
        sendToOtherObservers(pc, exclude, new SetPCBoxPacket(box));
        markDirty(server);
    }

    public static void broadcastBoxRenameToOtherObservers(MinecraftServer server, PCStore pc, ServerPlayer exclude, int boxNumber) {
        if (!isGlobalPC(pc) || boxNumber < 0 || boxNumber >= pc.getBoxes().size()) {
            return;
        }
        PCBox box = pc.getBoxes().get(boxNumber);
        sendToOtherObservers(pc, exclude, new RenamePCBoxPacket(pc.getUuid(), boxNumber, box.getName()));
        markDirty(server);
    }

    private static void sendToOtherObservers(PCStore pc, ServerPlayer exclude, NetworkPacket<?> packet) {
        UUID excludeId = exclude != null ? exclude.getUUID() : null;
        for (ServerPlayer observer : pc.getObservingPlayers()) {
            if (observer != null && !observer.getUUID().equals(excludeId)) {
                CobblemonNetwork.INSTANCE.sendPacket(observer, packet);
            }
        }
    }

    private static int clampBox(int requestedBox, PCStore pc) {
        int boxCount = pc.getBoxes().size();
        if (boxCount <= 0) {
            return 0;
        }
        if (requestedBox < 0) {
            return 0;
        }
        if (requestedBox >= boxCount) {
            return boxCount - 1;
        }
        return requestedBox;
    }
}
