package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ConfirmExitScreen extends Screen {

    private final Screen parent;

    private int yesX, yesY;
    private int noX, noY;

    private static final int BTN_W = 70;
    private static final int BTN_H = 20;

    public ConfirmExitScreen(Screen parent) {
        super(Component.literal("Exit"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

        renderBackground(graphics, mouseX, mouseY, partialTick);

        super.render(graphics, mouseX, mouseY, partialTick);

        int boxW = 340;
        int boxH = 140;

        int x = (width - boxW) / 2;
        int y = (height - boxH) / 2;

        // Shadow
        graphics.fill(x + 3, y + 3, x + boxW + 3, y + boxH + 3, 0x80000000);

        // Window
        graphics.fill(x, y, x + boxW, y + boxH, 0xFFECECEC);

        // Border
        graphics.fill(x, y, x + boxW, y + 1, 0xFF777777);
        graphics.fill(x, y, x + 1, y + boxH, 0xFF777777);
        graphics.fill(x + boxW - 1, y, x + boxW, y + boxH, 0xFF555555);
        graphics.fill(x, y + boxH - 1, x + boxW, y + boxH, 0xFF555555);

        graphics.drawCenteredString(font,
                "Exit CAVE",
                width / 2,
                y + 12,
                0xFF7C7C7C);
        graphics.drawString(font,
                "Are you sure you want to exit CAVE?",
                (width / 2) - font.width("Are you sure you want to exit CAVE?") / 2,
                y + 55,
                0xFF000000,
                false);

        yesX = width / 2 - 80;
        noX = width / 2 + 10;
        yesY = noY = y + 95;

        drawButton(graphics, mouseX, mouseY, yesX, yesY, "Yes");
        drawButton(graphics, mouseX, mouseY, noX, noY, "No");
    }

    private void drawButton(GuiGraphics g, int mouseX, int mouseY,
                            int x, int y, String text) {

        boolean hover =
                mouseX >= x &&
                        mouseX < x + BTN_W &&
                        mouseY >= y &&
                        mouseY < y + BTN_H;

        g.fill(x, y, x + BTN_W, y + BTN_H,
                hover ? 0xFFB8D4F0 : 0xFFECECEC);

        g.fill(x, y, x + BTN_W, y + 1, 0xFF777777);
        g.fill(x, y, x + 1, y + BTN_H, 0xFF777777);
        g.fill(x + BTN_W - 1, y, x + BTN_W, y + BTN_H, 0xFF555555);
        g.fill(x, y + BTN_H - 1, x + BTN_W, y + BTN_H, 0xFF555555);

        g.drawCenteredString(font,
                text,
                x + BTN_W / 2,
                y + (BTN_H - font.lineHeight) / 2,
                0xFF7C7C7C);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {

        if (mouseX >= yesX && mouseX < yesX + BTN_W &&
                mouseY >= yesY && mouseY < yesY + BTN_H) {

            minecraft.setScreen(null);
            return true;
        }

        if (mouseX >= noX && mouseX < noX + BTN_W &&
                mouseY >= noY && mouseY < noY + BTN_H) {

            minecraft.setScreen(parent);
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}