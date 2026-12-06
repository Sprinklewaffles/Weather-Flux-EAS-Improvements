package com.cave.acp.caveui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ComingSoonScreen extends Screen {

    private final Screen parent;

    private static final int BOX_W = 420;
    private static final int BOX_H = 160;
    private static final int OK_W = 70;
    private static final int OK_H = 20;

    private int boxX, boxY;
    private int okX, okY;

    public ComingSoonScreen(Screen parent) {
        super(Component.literal("Coming Soon"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {

        // Dark translucent background (no blur).
        graphics.fill(0, 0, width, height, 0x99000000);

        Font font = this.font;

        boxX = (width - BOX_W) / 2;
        boxY = (height - BOX_H) / 2;

        CaveWindow.draw(graphics, font, boxX, boxY, BOX_W, BOX_H, "Coming Soon");
        CaveWindow.drawCloseButton(graphics, font, boxX, boxY, BOX_W);

        int ty = boxY + CaveWindow.TITLE_H + 24;

        graphics.drawString(
                font,
                "This item is likely coming soon.",
                boxX + 15,
                ty,
                CaveWindow.TEXT,
                false
        );

        okX = width / 2 - OK_W / 2;
        okY = boxY + BOX_H - 35;

        CaveWindow.drawButton(
                graphics, font, mouseX, mouseY,
                okX, okY, OK_W, OK_H, "Close"
        );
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