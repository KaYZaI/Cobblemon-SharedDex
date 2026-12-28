package com.kayzai.shareddex.client.mixin;

import com.cobblemon.mod.common.api.storage.StorePosition;
import com.cobblemon.mod.common.api.storage.pc.PCPosition;
import com.cobblemon.mod.common.client.gui.pc.GrabbedStorageSlot;
import com.cobblemon.mod.common.client.gui.pc.PCGUI;
import com.cobblemon.mod.common.client.gui.pc.StorageWidget;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.kayzai.shareddex.client.SharedDexClientState;
import com.kayzai.shareddex.client.gui.PCTabButton;
import com.kayzai.shareddex.pc.GlobalPCManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PCGUI.class)
public abstract class PCGUIMixin extends Screen {
    private static final int GLOBAL_ACCENT_COLOR = 0xFFF2C94C;

    protected PCGUIMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void shareddex$addGlobalPCTabs(CallbackInfo ci) {
        if (!SharedDexClientState.isGlobalPcEnabled()) {
            return;
        }
        PCGUI pcGui = (PCGUI) (Object) this;
        StorageWidget storage = pcGui.getStorage();
        // Do not display PC tabs when PCGUI is opened for a Pasture Block
        if (storage == null || storage.getPastureWidget() != null) {
            return;
        }

        boolean viewingGlobal = GlobalPCManager.isGlobalPC(pcGui.getPc().getUuid());
        SharedDexClientState.recordCurrentBox(viewingGlobal, storage.getBox());

        int guiLeft = (this.width - PCGUI.BASE_WIDTH) / 2;
        int guiTop = (this.height - PCGUI.BASE_HEIGHT) / 2;
        int tabY = Math.max(2, guiTop - 13);

        PCTabButton personalTab = new PCTabButton(
                guiLeft + 86,
                tabY,
                84,
                17,
                Component.translatable("cobblemon_shareddex.ui.tab.personal"),
                Component.translatable("cobblemon_shareddex.ui.tab.personal.tooltip"),
                false,
                !viewingGlobal,
                () -> SharedDexClientState.requestTabSwitch(false, storage.getBox())
        );

        PCTabButton globalTab = new PCTabButton(
                guiLeft + 174,
                tabY,
                84,
                17,
                Component.translatable("cobblemon_shareddex.ui.tab.global"),
                Component.translatable("cobblemon_shareddex.ui.tab.global.tooltip"),
                true,
                viewingGlobal,
                () -> SharedDexClientState.requestTabSwitch(true, storage.getBox())
        );

        this.addRenderableWidget(personalTab);
        this.addRenderableWidget(globalTab);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void shareddex$renderGlobalIndicator(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!SharedDexClientState.isGlobalPcEnabled()) {
            return;
        }
        PCGUI pcGui = (PCGUI) (Object) this;
        StorageWidget storage = pcGui.getStorage();
        if (storage == null || storage.getPastureWidget() != null) {
            return;
        }
        if (!GlobalPCManager.isGlobalPC(pcGui.getPc().getUuid())) {
            return;
        }

        int guiLeft = (this.width - PCGUI.BASE_WIDTH) / 2;
        int guiTop = (this.height - PCGUI.BASE_HEIGHT) / 2;
        // Subtle golden accent stripe along the top inner rim of the PC screen to clearly distinguish Global PC
        guiGraphics.fill(guiLeft + 82, guiTop + 4, guiLeft + 262, guiTop + 6, GLOBAL_ACCENT_COLOR);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void shareddex$tickGlobalPcSyncGuard(CallbackInfo ci) {
        PCGUI pcGui = (PCGUI) (Object) this;
        StorageWidget storage = pcGui.getStorage();
        if (storage == null || storage.getPastureWidget() != null) {
            return;
        }

        boolean viewingGlobal = GlobalPCManager.isGlobalPC(pcGui.getPc().getUuid());
        SharedDexClientState.recordCurrentBox(viewingGlobal, storage.getBox());

        if (!viewingGlobal) {
            return;
        }

        // Real-time multiplayer safeguard: if another player moved or withdrew the Pokemon we currently
        // have grabbed or selected in the Global PC, clear the stale cursor/preview state immediately.
        StorePosition selectedPos = storage.getSelectedPosition();
        if (selectedPos instanceof PCPosition pcPos) {
            Pokemon livePokemon = pcGui.getPc().get(pcPos);

            GrabbedStorageSlot grabbed = storage.getGrabbedSlot();
            if (grabbed != null) {
                if (livePokemon == null || !livePokemon.getUuid().equals(grabbed.getPokemon().getUuid())) {
                    storage.resetSelected();
                    return;
                }
            }

            Pokemon preview = pcGui.getPreviewPokemon$common();
            if (preview != null && !Boolean.TRUE.equals(pcGui.isPreviewInParty())) {
                if (livePokemon == null) {
                    storage.resetSelected();
                } else if (!livePokemon.getUuid().equals(preview.getUuid())) {
                    pcGui.setPreviewPokemon(livePokemon, false);
                }
            }
        }
    }
}
