package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class caveui extends Screen {

    private int openMenu = -1;

    private static final String[] MENU_LABELS = {
            "CAVE", "File", "View", "Options", "Tools", "Models", "Radar", "Maps"
    };

    private static final float MENU_SCALE    = 0.6f;
    private static final float TOOLBAR_SCALE = 0.8f;

    private static final int BAR_BG        = 0xFFECECEC;
    private static final int HOVER_GRAY    = 0xFFCDCDCD;
    private static final int HOVER_BLUE    = 0xFFB8D4F0;
    private static final int HOVER_TXT     = 0xFF000000;
    private static final int TEXT_NORMAL   = 0xFF000000;
    private static final int TEXT_GRAY     = 0xFF888888;
    private static final int BAR_BORDER    = 0xFF999999;

    private static final int MENU_PADDING   = 4;

    private static final String[][] MENU_ITEMS = {

            // CAVE
            {
                    "About CAVE",
                    "-",
                    "Exit"
            },

            // File
            {
                    "New Display",
                    "Open Bundle...",
                    "Save Bundle",
                    "Save Bundle As...",
                    "-",
                    "Print...",
                    "-",
                    "Exit"
            },

            // View
            {
                    "Bundle Explorer",
                    "Procedure Explorer",
                    "Resource Manager",
                    "Color Bar Editor",
                    "Timeline",
                    "Legend",
                    "Status Bar"
            },

            // Options
            {
                    "Preferences...",
                    "Localization",
                    "Performance"
            },

            // Tools
            {
                    "WarnGen",
                    "NSharp",
                    "Product Browser",
                    "Text Workstation",
                    "Graph Editor"
            },

            // Models
            {
                    "GFS",
                    "NAM",
                    "HRRR",
                    "RAP",
                    "ECMWF",
                    "HRDPS"
            },

            // Radar
            {
                    "LOCAL"
            },

            // Maps
            {
                    "Political",
                    "County",
                    "States",
                    "Highways",
                    "Cities",
                    "Rivers",
                    "Topography"
            }
    };

    private int wgScreenX, wgScreenY, wgScreenW, wgScreenH;

    public caveui() {
        super(Component.literal("Cave UI"));
    }

    private int menuBarH()       { return this.font.lineHeight + 4; }
    private int menuBarHScreen() { return (int)(menuBarH() * MENU_SCALE); }

    private int menuX(int index) {
        int x = 2;
        for (int i = 0; i < index; i++)
            x += this.font.width(MENU_LABELS[i]) + MENU_PADDING * 2 + 2;
        return x;
    }
    private int menuW(int i)  { return this.font.width(MENU_LABELS[i]) + MENU_PADDING * 2; }
    private int dropItemH()   { return this.font.lineHeight + 3; }
    private int dropW(int menu) {
        int widest = 80;

        for (String item : MENU_ITEMS[menu]) {
            if (!item.equals("-")) {
                widest = Math.max(widest, this.font.width(item) + 16);
            }
        }

        return widest;
    }

    private int toolbarH()       { return this.font.lineHeight + 8; }
    private int toolbarHScreen() { return (int)(toolbarH() * TOOLBAR_SCALE); }

    private double toMenuSX(double sx)    { return sx / MENU_SCALE; }
    private double toMenuSY(double sy)    { return sy / MENU_SCALE; }
    private double toToolbarSX(double sx) { return sx / TOOLBAR_SCALE; }
    private double toToolbarSY(double sy) { return sy / TOOLBAR_SCALE; }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFF000000);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderMenuBar(graphics, mouseX, mouseY);
        renderToolbar(graphics, mouseX, mouseY);
        renderDropdown(graphics, mouseX, mouseY);
    }

    private void renderMenuBar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toMenuSX(mouseX);
        double my = toMenuSY(mouseY);
        int bh = menuBarH();
        int sw = (int)(this.width / MENU_SCALE) + 1;

        g.pose().pushPose();
        g.pose().scale(MENU_SCALE, MENU_SCALE, 1f);

        g.fill(0, 0, sw, bh, BAR_BG);
        g.fill(0, bh - 1, sw, bh, BAR_BORDER);

        for (int i = 0; i < MENU_LABELS.length; i++) {
            int lx = menuX(i), lw = menuW(i);
            boolean isOpen  = openMenu == i;
            boolean hovered = my >= 0 && my < bh && mx >= lx && mx < lx + lw;

            if (isOpen || hovered) g.fill(lx, 0, lx + lw, bh, HOVER_GRAY);
            g.drawString(this.font, MENU_LABELS[i], lx + MENU_PADDING, 2, TEXT_NORMAL, false);
        }

        g.pose().popPose();
    }

    private void renderDropdown(GuiGraphics g, int mouseX, int mouseY) {
        if (openMenu < 0)
            return;

        double mx = toMenuSX(mouseX);
        double my = toMenuSY(mouseY);

        int bh = menuBarH();

        g.pose().pushPose();
        g.pose().scale(MENU_SCALE, MENU_SCALE, 1f);

        int lx = menuX(openMenu);
        int dw = dropW(openMenu);
        int dih = dropItemH();
        int dy = bh;
        int dh = MENU_ITEMS[openMenu].length * dih + 4;

        // Shadow
        g.fill(lx + 2, dy + 2, lx + dw + 2, dy + dh + 2, 0x88000000);

        // Background
        g.fill(lx, dy, lx + dw, dy + dh, BAR_BG);

        // Border
        g.fill(lx, dy, lx + dw, dy + 1, BAR_BORDER);
        g.fill(lx, dy, lx + 1, dy + dh, BAR_BORDER);
        g.fill(lx + dw - 1, dy, lx + dw, dy + dh, BAR_BORDER);
        g.fill(lx, dy + dh - 1, lx + dw, dy + dh, BAR_BORDER);

        for (int j = 0; j < MENU_ITEMS[openMenu].length; j++) {

            String item = MENU_ITEMS[openMenu][j];
            int iy = dy + 2 + j * dih;

            if (item.equals("-")) {
                g.fill(
                        lx + 4,
                        iy + dih / 2,
                        lx + dw - 4,
                        iy + dih / 2 + 1,
                        BAR_BORDER
                );
                continue;
            }

            boolean hover =
                    mx >= lx &&
                            mx < lx + dw &&
                            my >= iy &&
                            my < iy + dih;

            if (hover) {
                g.fill(lx + 1, iy, lx + dw - 1, iy + dih, HOVER_BLUE);
            }

            g.drawString(
                    this.font,
                    item,
                    lx + 6,
                    iy + 1,
                    TEXT_NORMAL,
                    false
            );
        }

        g.pose().popPose();
    }

    private void renderToolbar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toToolbarSX(mouseX);
        double my = toToolbarSY(mouseY);

        int th  = toolbarH();
        int tbY = (int)(menuBarHScreen() / TOOLBAR_SCALE);
        int sw  = (int)(this.width / TOOLBAR_SCALE) + 1;
        int ty  = tbY + (th - this.font.lineHeight) / 2;

        g.pose().pushPose();
        g.pose().scale(TOOLBAR_SCALE, TOOLBAR_SCALE, 1f);

        g.fill(0, tbY, sw, tbY + th, BAR_BG);
        g.fill(0, tbY + th - 1, sw, tbY + th, BAR_BORDER);

        int tx = 4;

        // WORLD dropdown
        tx = drawToolbarBtn(g, "WORLD \u25BE", tx, tbY, th, ty, mx, my); tx += 4;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // Log 1050-150 — grayed out, unclickable
        g.drawString(this.font, "Log 1050-150", tx, ty, TEXT_GRAY, false);
        tx += this.font.width("Log 1050-150") + 8;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // Valid time seq
        tx = drawToolbarBtn(g, "Valid time seq \u25BE", tx, tbY, th, ty, mx, my); tx += 4;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // Clear
        tx = drawToolbarBtn(g, "\u00B7 Clear", tx, tbY, th, ty, mx, my); tx += 6;

        // Playback controls
        tx = drawToolbarBtn(g, "\u25C0\u25C0", tx, tbY, th, ty, mx, my); tx += 2;
        tx = drawToolbarBtn(g, "\u25C0",       tx, tbY, th, ty, mx, my); tx += 2;
        tx = drawToolbarBtn(g, "\u25B6",       tx, tbY, th, ty, mx, my); tx += 2;
        tx = drawToolbarBtn(g, "\u25B6\u25B6", tx, tbY, th, ty, mx, my); tx += 6;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // Frames + Mag — clickable
        tx = drawToolbarBtn(g, "Frames: 12", tx, tbY, th, ty, mx, my); tx += 8;
        tx = drawToolbarBtn(g, "Mag: 1.0",   tx, tbY, th, ty, mx, my); tx += 8;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // WarnGen — always yellow, cyan border on hover
        int wgW = this.font.width("WarnGen") + 8;
        int wgH = th - 4;
        int wgY = tbY + 2;
        boolean wgHov = mx >= tx && mx < tx + wgW && my >= wgY && my < wgY + wgH;

        g.fill(tx, wgY, tx + wgW, wgY + wgH, 0xFFFFFF00);
        g.drawString(this.font, "WarnGen", tx + 4, wgY + (wgH - this.font.lineHeight) / 2, 0xFF000000, false);

        if (wgHov) {
            // Subtle cyan outline around the button
            g.fill(tx - 2, wgY - 2, tx + wgW + 2, wgY - 1,          0xFF00CCCC);
            g.fill(tx - 2, wgY + wgH + 1, tx + wgW + 2, wgY + wgH + 2, 0xFF00CCCC);
            g.fill(tx - 2, wgY - 2, tx - 1, wgY + wgH + 2,          0xFF00CCCC);
            g.fill(tx + wgW + 1, wgY - 2, tx + wgW + 2, wgY + wgH + 2, 0xFF00CCCC);
        }

        // Store screen coords for click detection
        wgScreenX = (int)(tx * TOOLBAR_SCALE);
        wgScreenY = (int)(wgY * TOOLBAR_SCALE);
        wgScreenW = (int)(wgW * TOOLBAR_SCALE);
        wgScreenH = (int)(wgH * TOOLBAR_SCALE);

        tx += wgW + 6;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // Nsharp
        tx = drawToolbarBtn(g, "\u226B Nsharp", tx, tbY, th, ty, mx, my); tx += 6;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // Browser
        drawToolbarBtn(g, "+ Browser", tx, tbY, th, ty, mx, my);

        g.pose().popPose();
    }

    private int drawToolbarBtn(GuiGraphics g, String label, int x, int tbY, int th, int ty,
                               double mx, double my) {
        int w = this.font.width(label) + 4;
        boolean hov = mx >= x && mx < x + w && my >= tbY && my < tbY + th;
        if (hov) {
            g.fill(x, tbY + 1, x + w, tbY + th - 1, HOVER_BLUE);
        }
        g.drawString(this.font, label, x + 2, ty, HOVER_TXT, false);
        return x + w;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (openMenu >= 0 && toMenuSY(mouseY) < menuBarH()) {
            double mx = toMenuSX(mouseX);
            for (int i = 0; i < MENU_LABELS.length; i++) {
                if (mx >= menuX(i) && mx < menuX(i) + menuW(i)) { openMenu = i; return; }
            }
        }
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mmx = toMenuSX(mouseX), mmy = toMenuSY(mouseY);
        int bh = menuBarH();

        if (mmy < bh) {
            for (int i = 0; i < MENU_LABELS.length; i++) {
                if (mmx >= menuX(i) && mmx < menuX(i) + menuW(i)) {
                    openMenu = (openMenu == i) ? -1 : i;
                    return true;
                }
            }
        }

        if (openMenu >= 0) {
            int lx = menuX(openMenu);
            int dw = dropW(openMenu);
            int dih = dropItemH();
            int dy = bh;
            int dh = MENU_ITEMS[openMenu].length * dih + 4;

            // Click inside the dropdown
            if (mmx >= lx && mmx < lx + dw && mmy >= dy && mmy < dy + dh) {

                int index = (int)((mmy - dy - 2) / dih);

                if (index >= 0 && index < MENU_ITEMS[openMenu].length) {

                    String item = MENU_ITEMS[openMenu][index];

                    if (!item.equals("-")) {
                        assert minecraft != null;

                        // CAVE
                        if (openMenu == 0) {
                            // CAVE -> Exit
                            if (item.equals("Exit")) {
                                minecraft.setScreen(new ConfirmExitScreen(this));
                                return true;
                            }
                            // CAVE -> About CAVE
                            if (item.equals("About CAVE")) {
                                minecraft.setScreen(new AboutScreen(this));
                                return true;
                            }
                        // File
                        } else if (openMenu == 1)  {
                            // File -> Exit
                            if (item.equals("Exit")) {
                                minecraft.setScreen(new ConfirmExitScreen(this));
                            } else {
                                minecraft.setScreen(new ComingSoonScreen(this));
                            }
                            return true;
                        } else {
                            minecraft.setScreen(new ComingSoonScreen(this));
                            return true;
                        }
                    }
                }

                openMenu = -1;
                return true;
            }

            // Click on another menu title
            if (mmy < bh) {
                for (int i = 0; i < MENU_LABELS.length; i++) {
                    if (mmx >= menuX(i) && mmx < menuX(i) + menuW(i)) {
                        openMenu = i;
                        return true;
                    }
                }
            }

            // Click anywhere else: close menu and consume the click
            openMenu = -1;
            return true;
        }

        // WarnGen click
        if (mouseX >= wgScreenX && mouseX < wgScreenX + wgScreenW
                && mouseY >= wgScreenY && mouseY < wgScreenY + wgScreenH) {
            assert minecraft != null;
            minecraft.setScreen(new ComingSoonScreen(this));
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}