package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AboutScreen extends Screen {

    private final Screen parent;
    private int okX, okY, okW = 70, okH = 20;

    public AboutScreen(Screen parent) {
        super(Component.literal("About CAVE"));
        this.parent = parent;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {

        if (mouseX >= okX &&
                mouseX < okX + okW &&
                mouseY >= okY &&
                mouseY < okY + okH) {

            minecraft.setScreen(parent);
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);

        super.render(graphics, mouseX, mouseY, partialTick);

        int boxW = 420;
        int boxH = 220;

        int x = (width - boxW) / 2;
        int y = (height - boxH) / 2;

        // Shadow
        graphics.fill(x + 3, y + 3, x + boxW + 3, y + boxH + 3, 0x80000000);

        // Window
        graphics.fill(x, y, x + boxW, y + boxH, 0xFFECECEC);

        // Border
        graphics.fill(x, y, x + boxW, y + 1, 0xFF777777);
        graphics.fill(x, y, x + 1, y + boxH, 0xFF777777);
        graphics.fill(x + boxW - 1, y, x + boxW, y + boxH, 0xFF777777);
        graphics.fill(x, y + boxH - 1, x + boxW, y + boxH, 0xFF777777);


        okX = width / 2 - okW / 2;
        okY = y + boxH - 35;

        boolean hover =
                mouseX >= okX &&
                        mouseX < okX + okW &&
                        mouseY >= okY &&
                        mouseY < okY + okH;

// Background
        graphics.fill(
                okX,
                okY,
                okX + okW,
                okY + okH,
                hover ? 0xFFB8D4F0 : 0xFFECECEC
        );

// Border
        graphics.fill(okX, okY, okX + okW, okY + 1, 0xFF777777);
        graphics.fill(okX, okY, okX + 1, okY + okH, 0xFF777777);
        graphics.fill(okX + okW - 1, okY, okX + okW, okY + okH, 0xFF555555);
        graphics.fill(okX, okY + okH - 1, okX + okW, okY + okH, 0xFF555555);

// Text
        graphics.drawCenteredString(
                font,
                "Close",
                okX + okW / 2,
                okY + (okH - font.lineHeight) / 2,
                0xFF7C7C7C
        );

        graphics.drawCenteredString(font,
                "About CAVE",
                width / 2,
                y + 12,
                0xFF7C7C7C);

        int ty = y + 40;

        graphics.drawString(font, "CAVE (Common AWIPS Visualization Environment)", x + 15, ty, 0xFF000000, false);
        ty += 16;

        graphics.drawString(font, "This Minecraft interface is inspired by NOAA's", x + 15, ty, 0xFF000000, false);
        ty += 12;

        graphics.drawString(font, "AWIPS CAVE workstation used by meteorologists", x + 15, ty, 0xFF000000, false);
        ty += 12;

        graphics.drawString(font, "to analyze radar, satellite imagery, model data,", x + 15, ty, 0xFF000000, false);
        ty += 12;

        graphics.drawString(font, "surface observations, and issue weather warnings.", x + 15, ty, 0xFF000000, false);
        ty += 20;

        graphics.drawString(font, "AWIPS CAVE Plugin", x + 15, ty, 0xFF003366, false);
        ty += 12;

        graphics.drawString(font, "Version 0.0.1", x + 15, ty, 0xFF003366, false);
    }


    @Override
    public boolean isPauseScreen() {
        return false;
    }
}