package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class caveui extends Screen {
    private static final float MENU_SCALE = 0.6f;
    private static final float TOOLBAR_SCALE = 0.8f;

    private static final int BAR_BG = 0xFFECECEC;
    private static final int HOVER_GRAY = 0xFFCDCDCD;
    private static final int HOVER_BLUE = 0xFFB8D4F0;
    private static final int HOVER_TXT = 0xFF000000;
    private static final int TEXT_NORMAL = 0xFF000000;
    private static final int TEXT_GRAY = 0xFF888888;
    private static final int BAR_BORDER = 0xFF999999;
    private static final int MENU_PADDING = 4;

    private static final String[] MENU_LABELS = {
            "CAVE", "File", "View", "Options", "Tools", "Models", "Radar", "Maps"
    };

    private static final String[][] MENU_ITEMS = {
            { "About CAVE", "-", "Exit" },
            { "New Display", "Open Bundle...", "Save Bundle", "Save Bundle As...", "-", "Print...", "-", "Exit" },
            { "Bundle Explorer", "Procedure Explorer", "Resource Manager", "Color Bar Editor", "Timeline", "Legend", "Status Bar" },
            { "Preferences...", "Localization", "Performance" },
            { "WarnGen", "NSharp", "Product Browser", "Text Workstation", "Graph Editor" },
            { "GFS", "NAM", "HRRR", "RAP", "ECMWF", "HRDPS" },
            { "LOCAL" },
            { "Political", "County", "States", "Highways", "Cities", "Rivers", "Topography" }
    };

    private int openMenu = -1;
    private final WarnGen warnGen = new WarnGen();

    public caveui() {
        super(Component.literal("Cave UI"));
    }

    private int menuBarH() {
        return this.font.lineHeight + 4;
    }

    private int menuBarHScreen() {
        return (int)(menuBarH() * MENU_SCALE);
    }

    private int toolbarH() {
        return this.font.lineHeight + 8;
    }

    private int toolbarHScreen() {
        return (int)(toolbarH() * TOOLBAR_SCALE);
    }

    private int fh() {
        return this.font.lineHeight;
    }

    private int menuX(int index) {
        int x = 2;
        for (int i = 0; i < index; i++) {
            x += this.font.width(MENU_LABELS[i]) + MENU_PADDING * 2 + 2;
        }
        return x;
    }

    private int menuW(int index) {
        return this.font.width(MENU_LABELS[index]) + MENU_PADDING * 2;
    }

    private int dropItemH() {
        return this.font.lineHeight + 3;
    }

    private int dropW(int menu) {
        int w = 80;
        for (String item : MENU_ITEMS[menu]) {
            if (!item.equals("-")) {
                w = Math.max(w, this.font.width(item) + 16);
            }
        }
        return w;
    }

    private double toMenuSX(double sx) {
        return sx / MENU_SCALE;
    }

    private double toMenuSY(double sy) {
        return sy / MENU_SCALE;
    }

    private double toToolbarSX(double sx) {
        return sx / TOOLBAR_SCALE;
    }

    private double toToolbarSY(double sy) {
        return sy / TOOLBAR_SCALE;
    }

    @Override
    protected void init() {
        super.init();
        warnGen.init(this.width, this.height, menuBarHScreen() + toolbarHScreen());
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        super.render(g, mouseX, mouseY, partialTick);
        renderMenuBar(g, mouseX, mouseY);
        renderToolbar(g, mouseX, mouseY);
        renderDropdown(g, mouseX, mouseY);
        warnGen.render(g, this.font, mouseX, mouseY, this.width, this.height);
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
            int lx = menuX(i);
            int lw = menuW(i);
            boolean isOpen = openMenu == i;
            boolean hovered = my >= 0 && my < bh && mx >= lx && mx < lx + lw;
            if (isOpen || hovered) {
                g.fill(lx, 0, lx + lw, bh, HOVER_GRAY);
            }
            g.drawString(this.font, MENU_LABELS[i], lx + MENU_PADDING, 2, TEXT_NORMAL, false);
        }
        g.pose().popPose();
    }

    private void renderDropdown(GuiGraphics g, int mouseX, int mouseY) {
        if (openMenu < 0) return;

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

        g.fill(lx + 2, dy + 2, lx + dw + 2, dy + dh + 2, 0x88000000);
        g.fill(lx, dy, lx + dw, dy + dh, BAR_BG);
        g.fill(lx, dy, lx + dw, dy + 1, BAR_BORDER);
        g.fill(lx, dy, lx + 1, dy + dh, BAR_BORDER);
        g.fill(lx + dw - 1, dy, lx + dw, dy + dh, BAR_BORDER);
        g.fill(lx, dy + dh - 1, lx + dw, dy + dh, BAR_BORDER);

        for (int j = 0; j < MENU_ITEMS[openMenu].length; j++) {
            String item = MENU_ITEMS[openMenu][j];
            int iy = dy + 2 + j * dih;
            if (item.equals("-")) {
                g.fill(lx + 4, iy + dih / 2, lx + dw - 4, iy + dih / 2 + 1, BAR_BORDER);
                continue;
            }

            boolean hovered = mx >= lx && mx < lx + dw && my >= iy && my < iy + dih;
            if (hovered) {
                g.fill(lx + 1, iy, lx + dw - 1, iy + dih, HOVER_BLUE);
            }
            g.drawString(this.font, item, lx + 6, iy + 1, TEXT_NORMAL, false);
        }
        g.pose().popPose();
    }

    private void renderToolbar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toToolbarSX(mouseX);
        double my = toToolbarSY(mouseY);
        int th = toolbarH();
        int tbY = (int)(menuBarHScreen() / TOOLBAR_SCALE);
        int sw = (int)(this.width / TOOLBAR_SCALE) + 1;
        int ty = tbY + (th - fh()) / 2;

        g.pose().pushPose();
        g.pose().scale(TOOLBAR_SCALE, TOOLBAR_SCALE, 1f);
        g.fill(0, tbY, sw, tbY + th, BAR_BG);
        g.fill(0, tbY + th - 1, sw, tbY + th, BAR_BORDER);

        int tx = 4;
        tx = drawToolbarBtn(g, "WORLD v", tx, tbY, th, ty, mx, my);
        tx += 4;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER);
        tx += 5;
        g.drawString(this.font, "Log 1050-150", tx, ty, TEXT_GRAY, false);
        tx += this.font.width("Log 1050-150") + 8;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER);
        tx += 5;
        tx = drawToolbarBtn(g, "Valid time seq v", tx, tbY, th, ty, mx, my);
        tx += 4;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER);
        tx += 5;
        tx = drawToolbarBtn(g, ". Clear", tx, tbY, th, ty, mx, my);
        tx += 6;
        tx = drawToolbarBtn(g, "<<", tx, tbY, th, ty, mx, my);
        tx += 2;
        tx = drawToolbarBtn(g, "<", tx, tbY, th, ty, mx, my);
        tx += 2;
        tx = drawToolbarBtn(g, ">", tx, tbY, th, ty, mx, my);
        tx += 2;
        tx = drawToolbarBtn(g, ">>", tx, tbY, th, ty, mx, my);
        tx += 6;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER);
        tx += 5;
        tx = drawToolbarBtn(g, "Frames: 12", tx, tbY, th, ty, mx, my);
        tx += 8;
        tx = drawToolbarBtn(g, "Mag: 1.0", tx, tbY, th, ty, mx, my);
        tx += 8;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER);
        tx += 5;

        tx = warnGen.renderToolbarButton(g, this.font, tx, tbY, th, mx, my, TOOLBAR_SCALE);

        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER);
        tx += 5;
        tx = drawToolbarBtn(g, ">> Nsharp", tx, tbY, th, ty, mx, my);
        tx += 6;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER);
        tx += 5;
        drawToolbarBtn(g, "+ Browser", tx, tbY, th, ty, mx, my);
        g.pose().popPose();
    }

    private int drawToolbarBtn(GuiGraphics g, String label, int x, int tbY, int th, int ty, double mx, double my) {
        int w = this.font.width(label) + 4;
        if (mx >= x && mx < x + w && my >= tbY && my < tbY + th) {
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
                if (mx >= menuX(i) && mx < menuX(i) + menuW(i)) {
                    openMenu = i;
                    return;
                }
            }
        }
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (warnGen.mouseClicked(this.font, mouseX, mouseY, this.width, this.height)) {
            return true;
        }

        double mmx = toMenuSX(mouseX);
        double mmy = toMenuSY(mouseY);
        int bh = menuBarH();

        if (mmy < bh) {
            for (int i = 0; i < MENU_LABELS.length; i++) {
                if (mmx >= menuX(i) && mmx < menuX(i) + menuW(i)) {
                    openMenu = openMenu == i ? -1 : i;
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
            if (mmx >= lx && mmx < lx + dw && mmy >= dy && mmy < dy + dh) {
                int index = (int)((mmy - dy - 2) / dih);
                if (index >= 0 && index < MENU_ITEMS[openMenu].length) {
                    String item = MENU_ITEMS[openMenu][index];
                    if (!item.equals("-")) {
                        handleMenuItem(item);
                    }
                }
                openMenu = -1;
                return true;
            }
            openMenu = -1;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void handleMenuItem(String item) {
        assert minecraft != null;
        if (openMenu == 0) {
            if (item.equals("Exit")) {
                minecraft.setScreen(new ConfirmExitScreen(this));
            } else if (item.equals("About CAVE")) {
                minecraft.setScreen(new AboutScreen(this));
            }
            return;
        }

        if (openMenu == 1) {
            if (item.equals("Exit")) {
                minecraft.setScreen(new ConfirmExitScreen(this));
            } else {
                minecraft.setScreen(new ComingSoonScreen(this));
            }
            return;
        }

        if (openMenu == 4 && item.equals("WarnGen")) {
            warnGen.toggleOpen();
            return;
        }

        minecraft.setScreen(new ComingSoonScreen(this));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (warnGen.mouseDragged(this.font, mouseX, mouseY, this.width, this.height)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        warnGen.mouseReleased();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
