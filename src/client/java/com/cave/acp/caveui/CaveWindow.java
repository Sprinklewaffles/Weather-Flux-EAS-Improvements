package com.cave.acp.caveui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

final class CaveWindow {
    static final int BG = 0xFFF0F0F0;
    static final int TITLE = 0xFF1A538B;
    static final int BORDER = 0xFF999999;
    static final int BUTTON_HOVER = 0xFFB8D4F0;
    static final int TEXT = 0xFF000000;
    static final int TITLE_H = 14;

    private CaveWindow() {
    }

    static void draw(GuiGraphics g, Font font, int x, int y, int w, int h, String title) {
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);
        g.fill(x, y, x + w, y + h, BG);

        g.fill(x, y, x + w, y + 1, BORDER);
        g.fill(x, y, x + 1, y + h, BORDER);
        g.fill(x + w - 1, y, x + w, y + h, BORDER);
        g.fill(x, y + h - 1, x + w, y + h, BORDER);

        g.fill(x + 1, y + 1, x + w - 1, y + TITLE_H, TITLE);
        g.drawString(font, title, x + 5, y + (TITLE_H - font.lineHeight) / 2, 0xFFFFFFFF, false);
    }

    static void drawCloseButton(GuiGraphics g, Font font, int x, int y, int w) {
        int cbX = closeX(x, w);
        int cbY = closeY(y);
        g.fill(cbX, cbY, cbX + 10, cbY + 10, 0xFFCC2020);
        g.drawString(font, "\u00D7", cbX + 2, cbY + 1, 0xFFFFFFFF, false);
    }

    static void drawButton(GuiGraphics g, Font font, int mouseX, int mouseY, int x, int y, int w, int h, String label) {
        boolean hover = hit(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, hover ? BUTTON_HOVER : BG);
        g.fill(x, y, x + w, y + 1, BORDER);
        g.fill(x, y, x + 1, y + h, BORDER);
        g.fill(x + w - 1, y, x + w, y + h, BORDER);
        g.fill(x, y + h - 1, x + w, y + h, BORDER);
        g.drawCenteredString(font, label, x + w / 2, y + (h - font.lineHeight) / 2, TEXT);
    }

    static int closeX(int x, int w) {
        return x + w - 13;
    }

    static int closeY(int y) {
        return y + 2;
    }

    static boolean hitClose(double mouseX, double mouseY, int x, int y, int w) {
        return hit(mouseX, mouseY, closeX(x, w), closeY(y), 10, 10);
    }

    static boolean hit(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }
}
