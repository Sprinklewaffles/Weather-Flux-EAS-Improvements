package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ConfirmExitScreen extends Screen {

    private final Screen parent;

    private static final int BOX_W = 340;
    private static final int BOX_H = 140;
    private int yesX, yesY;
    private int noX, noY;
    private int boxX, boxY;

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

        boxX = (width - BOX_W) / 2;
        boxY = (height - BOX_H) / 2;

        CaveWindow.draw(graphics, font, boxX, boxY, BOX_W, BOX_H, "Exit CAVE");
        CaveWindow.drawCloseButton(graphics, font, boxX, boxY, BOX_W);
        graphics.drawString(font,
                "Are you sure you want to exit CAVE?",
                (width / 2) - font.width("Are you sure you want to exit CAVE?") / 2,
                boxY + CaveWindow.TITLE_H + 35,
                CaveWindow.TEXT,
                false);

        yesX = width / 2 - 80;
        noX = width / 2 + 10;
        yesY = noY = boxY + BOX_H - 45;

        drawButton(graphics, mouseX, mouseY, yesX, yesY, "Yes");
        drawButton(graphics, mouseX, mouseY, noX, noY, "No");
    }

    private void drawButton(GuiGraphics g, int mouseX, int mouseY,
                            int x, int y, String text) {
        CaveWindow.drawButton(g, font, mouseX, mouseY, x, y, BTN_W, BTN_H, text);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();

        if (CaveWindow.hit(mouseX, mouseY, yesX, yesY, BTN_W, BTN_H)) {

            minecraft.setScreen(null);
            return true;
        }

        if (CaveWindow.hitClose(mouseX, mouseY, boxX, boxY, BOX_W)
                || CaveWindow.hit(mouseX, mouseY, noX, noY, BTN_W, BTN_H)) {

            minecraft.setScreen(parent);
            return true;
        }

        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
