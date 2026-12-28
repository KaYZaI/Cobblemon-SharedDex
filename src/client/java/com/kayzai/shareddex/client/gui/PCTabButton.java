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
    private static final int COLOR_SHADOW = 0x66000000;
    private static final int COLOR_BORDER = 0xFF16191E;
    private static final int COLOR_ACTIVE_BG = 0xFF3E4550;
    private static final int COLOR_ACTIVE_BOTTOM_SHADE = 0xFF2D333C;
    private static final int COLOR_INACTIVE_BG = 0xFF242931;
    private static final int COLOR_INACTIVE_HOVER_BG = 0xFF313844;
    private static final int COLOR_INACTIVE_RIM = 0xFF434C59;
    private static final int COLOR_INACTIVE_HOVER_RIM = 0xFF6B7789;
    private static final int COLOR_INACTIVE_BOTTOM_SHADE = 0xFF1B1F26;
    private static final int COLOR_ACCENT_PERSONAL = 0xFF34AEB0;
    private static final int COLOR_ACCENT_GLOBAL = 0xFFD2A840;
    private static final int COLOR_TEXT_ACTIVE = 0xFFFFFFFF;
    private static final int COLOR_TEXT_INACTIVE = 0xFFB8C0CC;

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
        int y0 = this.getY();
        int x1 = x0 + this.width;
        int y1 = y0 + this.height;

        // Soft drop shadow underneath the floating button
        guiGraphics.fill(x0 + 2, y1, x1 - 2, y1 + 2, COLOR_SHADOW);
        guiGraphics.fill(x0 + 1, y1, x1 - 1, y1 + 1, COLOR_SHADOW);

        // Complete 4-sided outer frame with 1px chamfered corners
        guiGraphics.fill(x0 + 1, y0, x1 - 1, y1, COLOR_BORDER);
        guiGraphics.fill(x0, y0 + 1, x1, y1 - 1, COLOR_BORDER);

        if (this.activeTab) {
            int accent = this.globalTab ? COLOR_ACCENT_GLOBAL : COLOR_ACCENT_PERSONAL;

            // Colored inner outline all around the active floating button
            guiGraphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, accent);

            // Inner metallic body
            guiGraphics.fill(x0 + 2, y0 + 2, x1 - 2, y1 - 2, COLOR_ACTIVE_BG);

            // Subtle bottom inner bevel inside the body
            guiGraphics.fill(x0 + 2, y1 - 3, x1 - 2, y1 - 2, COLOR_ACTIVE_BOTTOM_SHADE);
        } else {
            int bg = this.isHovered() ? COLOR_INACTIVE_HOVER_BG : COLOR_INACTIVE_BG;
            int rim = this.isHovered() ? COLOR_INACTIVE_HOVER_RIM : COLOR_INACTIVE_RIM;

            // Subtle 4-sided inner bevel on inactive floating button
            guiGraphics.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, rim);
            guiGraphics.fill(x0 + 2, y0 + 2, x1 - 2, y1 - 2, bg);
            guiGraphics.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, COLOR_INACTIVE_BOTTOM_SHADE);
        }

        // Centered label
        Font font = Minecraft.getInstance().font;
        int textColor = (this.activeTab || this.isHovered()) ? COLOR_TEXT_ACTIVE : COLOR_TEXT_INACTIVE;
        int textY = y0 + (this.height - font.lineHeight) / 2 + 1;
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
