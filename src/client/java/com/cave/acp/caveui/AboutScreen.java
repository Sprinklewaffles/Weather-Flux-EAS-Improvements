package com.cave.acp.caveui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class AboutScreen extends Screen {

    private final Screen parent;

    private static final int BOX_W = 420;
    private static final int BOX_H = 220;
    private static final int OK_W = 70;
    private static final int OK_H = 20;

    private int boxX, boxY;
    private int okX, okY;

    public AboutScreen(Screen parent) {
        super(Component.literal("About CAVE"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        Font font = this.font;

        boxX = (width - BOX_W) / 2;
        boxY = (height - BOX_H) / 2;

        CaveWindow.draw(graphics, font, boxX, boxY, BOX_W, BOX_H, "About CAVE");
        CaveWindow.drawCloseButton(graphics, font, boxX, boxY, BOX_W);

        int ty = boxY + CaveWindow.TITLE_H + 22;

        graphics.drawString(font,
                "CAVE (Common AWIPS Visualization Environment)",
                boxX + 15, ty, CaveWindow.TEXT, false);
        ty += 16;

        graphics.drawString(font,
                "This Minecraft interface is inspired by NOAA's",
                boxX + 15, ty, CaveWindow.TEXT, false);
        ty += 12;

        graphics.drawString(font,
                "AWIPS CAVE workstation used by meteorologists",
                boxX + 15, ty, CaveWindow.TEXT, false);
        ty += 12;

        graphics.drawString(font,
                "to analyze radar, satellite imagery, model data,",
                boxX + 15, ty, CaveWindow.TEXT, false);
        ty += 12;

        graphics.drawString(font,
                "surface observations, and issue weather warnings.",
                boxX + 15, ty, CaveWindow.TEXT, false);
        ty += 20;

        graphics.drawString(font, "AWIPS CAVE Plugin", boxX + 15, ty, 0xFF003366, false);
        ty += 12;

        graphics.drawString(font, "Version 0.0.1", boxX + 15, ty, 0xFF003366, false);

        okX = width / 2 - OK_W / 2;
        okY = boxY + BOX_H - 35;

        CaveWindow.drawButton(graphics, font, mouseX, mouseY,
                okX, okY, OK_W, OK_H, "Close");
    }

    private void renderBackground(GuiGraphics graphics) {
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (CaveWindow.hitClose(mouseX, mouseY, boxX, boxY, BOX_W)
                || CaveWindow.hit(mouseX, mouseY, okX, okY, OK_W, OK_H)) {
            minecraft.setScreen(parent);
            return true;
        }
        return super.mouseClicked(event, doubled);
    }
}