package com.kayzai.shareddex.client.gui;

import com.cobblemon.mod.common.CobblemonSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;

public final class PCTabButton extends AbstractButton {
    private static final int COLOR_BORDER = 0xFF1A1D22;
    private static final int COLOR_ACTIVE_BG = 0xFF3A4049;
    private static final int COLOR_INACTIVE_BG = 0xFF23272D;
    private static final int COLOR_INACTIVE_HOVER_BG = 0xFF2F353E;
    private static final int COLOR_INNER_HIGHLIGHT = 0xFF565F6B;
    private static final int COLOR_ACCENT_PERSONAL = 0xFF52D1DC;
    private static final int COLOR_ACCENT_GLOBAL = 0xFFF2C94C;
    private static final int COLOR_TEXT_ACTIVE = 0xFFFFFFFF;
    private static final int COLOR_TEXT_INACTIVE = 0xFFB0B8C4;

    private final boolean globalTab;
    private final boolean activeTab;
    private final Runnable onPressAction;

    public PCTabButton(
            int x,
            int y,
            int width,
            int height,
            Component label,
            Component tooltip,
            boolean globalTab,
            boolean activeTab,
            Runnable onPressAction
    ) {
        super(x, y, width, height, label);
        this.globalTab = globalTab;
        this.activeTab = activeTab;
        this.onPressAction = onPressAction;
        if (tooltip != null) {
            this.setTooltip(Tooltip.create(tooltip));
        }
    }

    @Override
    public void onPress() {
        if (activeTab) {
            return;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(CobblemonSounds.PC_CLICK, 1.0F));
        onPressAction.run();
    }

    @Override
    protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int x0 = this.getX();
        int y0 = this.activeTab ? this.getY() : this.getY() + 2;
        int x1 = x0 + this.width;
        int y1 = this.getY() + this.height;

        int bgColor;
        if (this.activeTab) {
            bgColor = COLOR_ACTIVE_BG;
        } else if (this.isHovered()) {
            bgColor = COLOR_INACTIVE_HOVER_BG;
        } else {
            bgColor = COLOR_INACTIVE_BG;
        }

        // Outer border (rounded-corner cutout look matching Cobblemon's PC bezel)
        guiGraphics.fill(x0 + 1, y0, x1 - 1, y1, COLOR_BORDER);
        guiGraphics.fill(x0, y0 + 1, x1, y1, COLOR_BORDER);

        // Main tab fill
        guiGraphics.fill(x0 + 1, y0 + 1, x1 - 1, this.activeTab ? y1 : y1 - 1, bgColor);

        // Top accent bar on active tab, subtle metallic rim on inactive tab
        if (this.activeTab) {
            int accent = this.globalTab ? COLOR_ACCENT_GLOBAL : COLOR_ACCENT_PERSONAL;
            guiGraphics.fill(x0 + 2, y0 + 1, x1 - 2, y0 + 3, accent);
        } else {
            int rim = this.isHovered() ? 0xFF6A7482 : COLOR_INNER_HIGHLIGHT;
            guiGraphics.fill(x0 + 2, y0 + 1, x1 - 2, y0 + 2, rim);
        }

        // Centered text
        Font font = Minecraft.getInstance().font;
        int textColor = (this.activeTab || this.isHovered()) ? COLOR_TEXT_ACTIVE : COLOR_TEXT_INACTIVE;
        int textY = y0 + (y1 - y0 - font.lineHeight) / 2 + (this.activeTab ? 1 : 0);
        guiGraphics.drawCenteredString(font, this.getMessage(), x0 + this.width / 2, textY, textColor);
    }

    @Override
    public void playDownSound(SoundManager handler) {
        // Sound is played explicitly in onPress using Cobblemon's PC_CLICK sound
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        this.defaultButtonNarrationText(narrationElementOutput);
    }
}
