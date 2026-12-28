package com.kayzai.shareddex.client;

import com.kayzai.shareddex.network.SwitchPCTabPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class SharedDexClientState {
    private static final long SWITCH_COOLDOWN_MS = 100L;

    private static boolean globalPcEnabled = false;
    private static int lastPersonalBox = 0;
    private static int lastGlobalBox = 0;
    private static long lastSwitchMs = 0L;

    private SharedDexClientState() {
    }

    public static boolean isGlobalPcEnabled() {
        return globalPcEnabled;
    }

    public static void setGlobalPcEnabled(boolean enabled) {
        globalPcEnabled = enabled;
    }

    public static void reset() {
        globalPcEnabled = false;
        lastPersonalBox = 0;
        lastGlobalBox = 0;
        lastSwitchMs = 0L;
    }

    public static void recordCurrentBox(boolean isGlobalPc, int box) {
        if (box < 0) {
            return;
        }
        if (isGlobalPc) {
            lastGlobalBox = box;
        } else {
            lastPersonalBox = box;
        }
    }

    public static boolean requestTabSwitch(boolean openGlobal, int currentBox) {
        if (!globalPcEnabled) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - lastSwitchMs < SWITCH_COOLDOWN_MS) {
            return false;
        }
        lastSwitchMs = now;

        // Save the box we are leaving
        recordCurrentBox(!openGlobal, currentBox);

        int targetBox = openGlobal ? lastGlobalBox : lastPersonalBox;
        ClientPlayNetworking.send(new SwitchPCTabPayload(openGlobal, targetBox));
        return true;
    }
}
