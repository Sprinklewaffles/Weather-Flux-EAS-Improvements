package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class caveui extends Screen {

    // ── Menu bar ──────────────────────────────────────────
    private int openMenu = -1;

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

    // ── Scales ────────────────────────────────────────────
    private static final float MENU_SCALE    = 0.6f;
    private static final float TOOLBAR_SCALE = 0.8f;
    private static final float PANEL_SCALE   = 0.75f;

    // ── Shared colors ─────────────────────────────────────
    private static final int BAR_BG      = 0xFFECECEC;
    private static final int HOVER_GRAY  = 0xFFCDCDCD;
    private static final int HOVER_BLUE  = 0xFFB8D4F0;
    private static final int HOVER_TXT   = 0xFF000000;
    private static final int TEXT_NORMAL = 0xFF000000;
    private static final int TEXT_GRAY   = 0xFF888888;
    private static final int BAR_BORDER  = 0xFF999999;
    private static final int MENU_PADDING = 4;

    // ── Windows 8 flat panel colors ───────────────────────
    private static final int PANEL_BG    = 0xFFF0F0F0;
    private static final int PANEL_TITLE = 0xFF1A538B; // flat, no gradient
    private static final int PANEL_SEP   = 0xFFCCCCCC;
    private static final int PANEL_BDR   = 0xFF999999;
    private static final int LIST_SEL    = 0xFF3B78D4; // lighter blue selection

    // ── Panel dimensions (scaled units) ──────────────────
    private static final int PANEL_W = 280;
    private static final int TITLE_H = 14;

    // ── Basis items ───────────────────────────────────────
    private static final String[] BASIS_ITEMS = {
            "Doppler radar indicated",
            "Trained spotters reported",
            "Law Enforcement Reported",
            "Emergency Management Reported",
            "Broadcast Media Reported",
            "Public reported"
    };

    private static final String[] PRODUCT_TYPES = {
            "Tornado", "Severe Thunderstorm", "Severe Weather Statement",
            "Special Weather Statement", "Flash Flood Warning", "Other:"
    };

    // ── WarnGen state ─────────────────────────────────────
    private boolean warnGenOpen  = false;
    private boolean dotPlaced    = false;
    private int     panelX       = 10;
    private int     panelY       = 50;
    private boolean draggingPanel = false;
    private int     dragOffX, dragOffY;

    private int     trackType         = 0;
    private int     editType          = 2;
    private boolean warnedAreaVisible = true;
    private int     selectedBasis     = 0;
    private int     selectedProduct   = 1;

    // ── Stored layout Y positions (panel-local scaled coords) ──
    // Set during render, used for click detection
    private int plResetBtnY;
    private int plTrackY0, plTrackY1;
    private int plEditY0, plEditY1, plEditY2;
    private int plWarnedCheckY;
    private int[] plProductY = new int[6];
    private int plBasisStartY;
    private int plCreateBtnY, plCloseBtnBottomY;
    // Column X positions (panel-local scaled)
    private static final int TRACK_X   = 99;
    private static final int EDIT_X    = 185;
    private static final int CONTENT_X = 4;

    // ── Drag dot ──────────────────────────────────────────
    private int     dotX, dotY;
    private boolean draggingDot = false;

    // ── WarnGen toolbar button bounds (screen coords) ─────
    private int wgScreenX, wgScreenY, wgScreenW, wgScreenH;

    public caveui() {
        super(Component.literal("Cave UI"));
    }

    // ── Metric helpers ────────────────────────────────────
    private int menuBarH()       { return this.font.lineHeight + 4; }
    private int menuBarHScreen() { return (int)(menuBarH() * MENU_SCALE); }
    private int toolbarH()       { return this.font.lineHeight + 8; }
    private int toolbarHScreen() { return (int)(toolbarH() * TOOLBAR_SCALE); }
    private int fh()             { return this.font.lineHeight; }

    private int menuX(int index) {
        int x = 2;
        for (int i = 0; i < index; i++)
            x += this.font.width(MENU_LABELS[i]) + MENU_PADDING * 2 + 2;
        return x;
    }
    private int menuW(int i) { return this.font.width(MENU_LABELS[i]) + MENU_PADDING * 2; }
    private int dropItemH()  { return this.font.lineHeight + 3; }
    private int dropW(int menu) {
        int w = 80;
        for (String item : MENU_ITEMS[menu])
            if (!item.equals("-")) w = Math.max(w, this.font.width(item) + 16);
        return w;
    }

    private double toMenuSX(double sx)    { return sx / MENU_SCALE; }
    private double toMenuSY(double sy)    { return sy / MENU_SCALE; }
    private double toToolbarSX(double sx) { return sx / TOOLBAR_SCALE; }
    private double toToolbarSY(double sy) { return sy / TOOLBAR_SCALE; }

    // Panel-local scaled coords from screen coords
    private double toPanelLX(double sx) { return (sx - panelX) / PANEL_SCALE; }
    private double toPanelLY(double sy) { return (sy - panelY) / PANEL_SCALE; }

    // Check if screen point hits a panel-local scaled rect
    private boolean hitPanel(double sx, double sy, int lx, int ly, int lw, int lh) {
        double px = toPanelLX(sx), py = toPanelLY(sy);
        return px >= lx && px < lx + lw && py >= ly && py < ly + lh;
    }

    @Override
    protected void init() {
        super.init();
        dotX = this.width / 2;
        dotY = (this.height + menuBarHScreen() + toolbarHScreen()) / 2;
        panelY = menuBarHScreen() + toolbarHScreen() + 4;
    }

    // ═════════════════════════════════════════════════════
    //  RENDER
    // ═════════════════════════════════════════════════════
    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        super.render(g, mouseX, mouseY, partialTick);
        renderMenuBar(g, mouseX, mouseY);
        renderToolbar(g, mouseX, mouseY);
        renderDropdown(g, mouseX, mouseY);

        if (dotPlaced) renderDot(g);
        if (warnGenOpen) renderWarnGenPanel(g, mouseX, mouseY);
        if (dotPlaced || warnGenOpen) renderBottomStatus(g);
    }

    // ── Menu bar ──────────────────────────────────────────
    private void renderMenuBar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toMenuSX(mouseX), my = toMenuSY(mouseY);
        int bh = menuBarH(), sw = (int)(this.width / MENU_SCALE) + 1;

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

    // ── Dropdown ──────────────────────────────────────────
    private void renderDropdown(GuiGraphics g, int mouseX, int mouseY) {
        if (openMenu < 0) return;
        double mx = toMenuSX(mouseX), my = toMenuSY(mouseY);
        int bh = menuBarH();

        g.pose().pushPose();
        g.pose().scale(MENU_SCALE, MENU_SCALE, 1f);
        int lx = menuX(openMenu), dw = dropW(openMenu), dih = dropItemH();
        int dy = bh, dh = MENU_ITEMS[openMenu].length * dih + 4;

        g.fill(lx + 2, dy + 2, lx + dw + 2, dy + dh + 2, 0x88000000);
        g.fill(lx, dy, lx + dw, dy + dh, BAR_BG);
        g.fill(lx, dy, lx + dw, dy + 1, BAR_BORDER);
        g.fill(lx, dy, lx + 1, dy + dh, BAR_BORDER);
        g.fill(lx + dw - 1, dy, lx + dw, dy + dh, BAR_BORDER);
        g.fill(lx, dy + dh - 1, lx + dw, dy + dh, BAR_BORDER);

        for (int j = 0; j < MENU_ITEMS[openMenu].length; j++) {
            String item = MENU_ITEMS[openMenu][j];
            int iy = dy + 2 + j * dih;
            if (item.equals("-")) { g.fill(lx + 4, iy + dih / 2, lx + dw - 4, iy + dih / 2 + 1, BAR_BORDER); continue; }
            boolean hover = mx >= lx && mx < lx + dw && my >= iy && my < iy + dih;
            if (hover) g.fill(lx + 1, iy, lx + dw - 1, iy + dih, HOVER_BLUE);
            g.drawString(this.font, item, lx + 6, iy + 1, TEXT_NORMAL, false);
        }
        g.pose().popPose();
    }

    // ── Toolbar ───────────────────────────────────────────
    private void renderToolbar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toToolbarSX(mouseX), my = toToolbarSY(mouseY);
        int th = toolbarH(), tbY = (int)(menuBarHScreen() / TOOLBAR_SCALE);
        int sw = (int)(this.width / TOOLBAR_SCALE) + 1;
        int ty = tbY + (th - fh()) / 2;

        g.pose().pushPose();
        g.pose().scale(TOOLBAR_SCALE, TOOLBAR_SCALE, 1f);
        g.fill(0, tbY, sw, tbY + th, BAR_BG);
        g.fill(0, tbY + th - 1, sw, tbY + th, BAR_BORDER);

        int tx = 4;
        tx = drawToolbarBtn(g, "WORLD \u25BE", tx, tbY, th, ty, mx, my); tx += 4;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;
        g.drawString(this.font, "Log 1050-150", tx, ty, TEXT_GRAY, false);
        tx += this.font.width("Log 1050-150") + 8;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;
        tx = drawToolbarBtn(g, "Valid time seq \u25BE", tx, tbY, th, ty, mx, my); tx += 4;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;
        tx = drawToolbarBtn(g, "\u00B7 Clear", tx, tbY, th, ty, mx, my); tx += 6;
        tx = drawToolbarBtn(g, "\u25C0\u25C0", tx, tbY, th, ty, mx, my); tx += 2;
        tx = drawToolbarBtn(g, "\u25C0",       tx, tbY, th, ty, mx, my); tx += 2;
        tx = drawToolbarBtn(g, "\u25B6",       tx, tbY, th, ty, mx, my); tx += 2;
        tx = drawToolbarBtn(g, "\u25B6\u25B6", tx, tbY, th, ty, mx, my); tx += 6;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;
        tx = drawToolbarBtn(g, "Frames: 12", tx, tbY, th, ty, mx, my); tx += 8;
        tx = drawToolbarBtn(g, "Mag: 1.0",   tx, tbY, th, ty, mx, my); tx += 8;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;

        // WarnGen button
        int wgW = this.font.width("WarnGen") + 8, wgH = th - 4, wgY = tbY + 2;
        boolean wgHov = mx >= tx && mx < tx + wgW && my >= wgY && my < wgY + wgH;
        g.fill(tx, wgY, tx + wgW, wgY + wgH, 0xFFFFFF00);
        g.drawString(this.font, "WarnGen", tx + 4, wgY + (wgH - fh()) / 2, 0xFF000000, false);
        if (wgHov) {
            g.fill(tx - 2, wgY - 2, tx + wgW + 2, wgY - 1,             0xFF00CCCC);
            g.fill(tx - 2, wgY + wgH + 1, tx + wgW + 2, wgY + wgH + 2, 0xFF00CCCC);
            g.fill(tx - 2, wgY - 2, tx - 1, wgY + wgH + 2,             0xFF00CCCC);
            g.fill(tx + wgW + 1, wgY - 2, tx + wgW + 2, wgY + wgH + 2, 0xFF00CCCC);
        }
        wgScreenX = (int)(tx * TOOLBAR_SCALE); wgScreenY = (int)(wgY * TOOLBAR_SCALE);
        wgScreenW = (int)(wgW * TOOLBAR_SCALE); wgScreenH = (int)(wgH * TOOLBAR_SCALE);
        tx += wgW + 6;

        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;
        tx = drawToolbarBtn(g, "\u226B Nsharp", tx, tbY, th, ty, mx, my); tx += 6;
        g.fill(tx, tbY + 2, tx + 1, tbY + th - 2, BAR_BORDER); tx += 5;
        drawToolbarBtn(g, "+ Browser", tx, tbY, th, ty, mx, my);
        g.pose().popPose();
    }

    private int drawToolbarBtn(GuiGraphics g, String label, int x, int tbY, int th, int ty, double mx, double my) {
        int w = this.font.width(label) + 4;
        if (mx >= x && mx < x + w && my >= tbY && my < tbY + th) g.fill(x, tbY + 1, x + w, tbY + th - 1, HOVER_BLUE);
        g.drawString(this.font, label, x + 2, ty, HOVER_TXT, false);
        return x + w;
    }

    // ── Drag dot ──────────────────────────────────────────
    private void renderDot(GuiGraphics g) {
        // White filled circle
        int r = 3;
        g.fill(dotX - r, dotY - r, dotX + r, dotY + r, 0xFFFFFFFF);
        // Round corners slightly
        g.fill(dotX - r, dotY - r, dotX - r + 1, dotY - r + 1, 0x00000000);
        g.fill(dotX + r - 1, dotY - r, dotX + r, dotY - r + 1, 0x00000000);
        g.fill(dotX - r, dotY + r - 1, dotX - r + 1, dotY + r, 0x00000000);
        g.fill(dotX + r - 1, dotY + r - 1, dotX + r, dotY + r, 0x00000000);

        // White ring (only when panel is open)
        if (warnGenOpen) {
            int rr = 7;
            // Top/bottom bar of ring
            g.fill(dotX - rr, dotY - rr, dotX + rr, dotY - rr + 1, 0xFFFFFFFF);
            g.fill(dotX - rr, dotY + rr - 1, dotX + rr, dotY + rr, 0xFFFFFFFF);
            // Left/right bar of ring
            g.fill(dotX - rr, dotY - rr, dotX - rr + 1, dotY + rr, 0xFFFFFFFF);
            g.fill(dotX + rr - 1, dotY - rr, dotX + rr, dotY + rr, 0xFFFFFFFF);
        }

        // Label
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);
        int lx = (int)((dotX + 10) / PANEL_SCALE);
        int ly = (int)((dotY - fh() / 2f) / PANEL_SCALE);
        g.drawString(this.font, "Drag me to storm", lx, ly, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    // ── WarnGen floating panel ────────────────────────────
    private void renderWarnGenPanel(GuiGraphics g, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);

        // Panel origin in scaled space
        int ox = (int)(panelX / PANEL_SCALE);
        int oy = (int)(panelY / PANEL_SCALE);

        // Shadow
        g.fill(ox + 3, oy + 3, ox + PANEL_W + 3, oy + 3, 0x55000000); // placeholder — filled below
        g.fill(ox + 2, oy + 2, ox + PANEL_W + 2, oy + currentPanelH() + 2, 0x55000000);

        // Background
        g.fill(ox, oy, ox + PANEL_W, oy + currentPanelH(), PANEL_BG);

        // Flat border (Windows 8 — single pixel, no bevel)
        g.fill(ox, oy, ox + PANEL_W, oy + 1, PANEL_BDR);
        g.fill(ox, oy, ox + 1, oy + currentPanelH(), PANEL_BDR);
        g.fill(ox + PANEL_W - 1, oy, ox + PANEL_W, oy + currentPanelH(), PANEL_BDR);
        g.fill(ox, oy + currentPanelH() - 1, ox + PANEL_W, oy + currentPanelH(), PANEL_BDR);

        // Title bar — flat solid color
        g.fill(ox + 1, oy + 1, ox + PANEL_W - 1, oy + TITLE_H, PANEL_TITLE);
        g.drawString(this.font, "WarnGen", ox + 5, oy + (TITLE_H - fh()) / 2, 0xFFFFFFFF, false);

        // Close [×]
        int cbX = ox + PANEL_W - 13, cbY = oy + 2;
        g.fill(cbX, cbY, cbX + 10, cbY + 10, 0xFFCC2020);
        g.drawString(this.font, "\u00D7", cbX + 2, cbY + 1, 0xFFFFFFFF, false);

        // Minimize [-]
        int mbX = cbX - 12, mbY = oy + 2;
        g.fill(mbX, mbY, mbX + 10, mbY + 10, 0xFF888888);
        g.drawString(this.font, "_", mbX + 3, mbY + 1, 0xFFFFFFFF, false);

        // ── Content ───────────────────────────────────────
        int cx = ox + CONTENT_X;
        int cy = oy + TITLE_H + 3;

        // Row headers
        g.drawString(this.font, "Reset Tracking", cx, cy, TEXT_NORMAL, false);
        g.drawString(this.font, "Track type",     cx + TRACK_X, cy, TEXT_NORMAL, false);
        g.drawString(this.font, "Edit",            cx + EDIT_X,  cy, TEXT_NORMAL, false);
        cy += fh() + 2;

        // Reset button (flat Win8)
        plResetBtnY = cy - oy;
        flatBtn(g, cx, cy, 40, 12, "Reset");

        // Track type radios
        plTrackY0 = cy + 4 - oy;
        drawRadio(g, cx + TRACK_X + 4, cy + 4, trackType == 0, "Single Storm");
        cy += fh() + 2;
        plTrackY1 = cy + 4 - oy;
        drawRadio(g, cx + TRACK_X + 4, cy + 4, trackType == 1, "Line of Storms");

        // Edit radios aligned to title row
        int editBaseY = oy + TITLE_H + 3 + fh() + 2;
        plEditY0 = editBaseY + 4 - oy;
        drawRadio(g, cx + EDIT_X + 4, editBaseY + 4, editType == 0, "Box");
        plEditY1 = editBaseY + fh() + 2 + 4 - oy;
        drawRadio(g, cx + EDIT_X + 4, editBaseY + fh() + 2 + 4, editType == 1, "Track");
        plEditY2 = editBaseY + (fh() + 2) * 2 + 4 - oy;
        drawRadio(g, cx + EDIT_X + 4, editBaseY + (fh() + 2) * 2 + 4, editType == 2, "Box and Track");

        cy += fh() + 14;

        // Separator
        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP); cy += 4;

        // Instructions
        g.drawString(this.font, "Instructions:", cx, cy, TEXT_NORMAL, false); cy += fh() + 1;
        g.drawString(this.font, "Move Centroid to Storm in any Frame", cx, cy, TEXT_GRAY, false); cy += fh() + 4;

        // Separator
        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP); cy += 4;

        // Redraw box
        g.drawString(this.font, "Redraw Box on Screen from:", cx, cy, TEXT_NORMAL, false); cy += fh() + 2;
        flatBtn(g, cx, cy, 35, 11, "Track");
        flatBtn(g, cx + 39, cy, this.font.width("Warned/Hatched Area") + 8, 11, "Warned/Hatched Area");
        flatBtn(g, cx + 39 + this.font.width("Warned/Hatched Area") + 12, cy, this.font.width("Preset Threat Area") + 8, 11, "Preset Threat Area");
        cy += 14;
        plWarnedCheckY = cy - oy;
        drawCheckbox(g, cx + 2, cy, warnedAreaVisible, "Warned Area Visible"); cy += fh() + 4;

        // Separator
        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP); cy += 4;

        // Product type
        g.drawString(this.font, "Product type", cx, cy, TEXT_NORMAL, false);
        flatBtn(g, cx + PANEL_W - 70, cy - 1, 66, 11, "UPDATE LIST");
        cy += fh() + 2;

        for (int i = 0; i < PRODUCT_TYPES.length; i++) {
            plProductY[i] = cy + 4 - oy;
            drawRadio(g, cx + 4, cy + 4, selectedProduct == i, PRODUCT_TYPES[i]);
            cy += fh() + 1;
        }
        cy += 3;

        // Separator
        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP); cy += 4;

        // Time Range
        g.drawString(this.font, "Time Range", cx, cy, TEXT_NORMAL, false); cy += fh() + 2;
        flatBtn(g, cx, cy, 43, 11, "30 min \u25BE");
        g.drawString(this.font, "", cx + 42, cy + 1, TEXT_GRAY, false); cy += 14;

        // Separator
        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP); cy += 4;

        // Basis header
        g.drawString(this.font, "***** BASIS FOR WARNING *****", cx, cy, TEXT_NORMAL, false); cy += fh() + 2;

        // Basis list box
        int listH = BASIS_ITEMS.length * (fh() + 2) + 2;
        g.fill(cx, cy, ox + PANEL_W - 4, cy + listH, 0xFFFFFFFF);
        g.fill(cx, cy, ox + PANEL_W - 4, cy + 1, PANEL_BDR);
        g.fill(cx, cy, cx + 1, cy + listH, PANEL_BDR);
        g.fill(ox + PANEL_W - 5, cy, ox + PANEL_W - 4, cy + listH, PANEL_BDR);
        g.fill(cx, cy + listH - 1, ox + PANEL_W - 4, cy + listH, PANEL_BDR);

        plBasisStartY = cy + 1 - oy;
        for (int i = 0; i < BASIS_ITEMS.length; i++) {
            int iy = cy + 1 + i * (fh() + 2);
            if (i == selectedBasis) {
                g.fill(cx + 1, iy, ox + PANEL_W - 5, iy + fh() + 2, LIST_SEL);
                g.drawString(this.font, BASIS_ITEMS[i], cx + 3, iy + 1, 0xFFFFFFFF, false);
            } else {
                g.drawString(this.font, BASIS_ITEMS[i], cx + 3, iy + 1, TEXT_NORMAL, false);
            }
        }
        cy += listH + 4;

        // Separator
        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP); cy += 4;

        // Bottom buttons
        plCreateBtnY = cy - oy;
        plCloseBtnBottomY = cy - oy;
        flatBtn(g, cx, cy, this.font.width("Create Text") + 8, 12, "Create Text");
        flatBtn(g, ox + PANEL_W - this.font.width("Close") - 12, cy, this.font.width("Close") + 8, 12, "Close");

        g.pose().popPose();
    }

    // Compute panel height dynamically
    private int currentPanelH() {
        int fh = this.font.lineHeight;
        // Approximate: title + content sections
        return TITLE_H + 3
                + (fh + 2) * 3 + 4  // Reset/Track/Edit section
                + 4 + fh + 1 + fh + 4 + 4  // Instructions
                + 4 + fh + 2 + 14 + fh + 4 + 4  // Redraw
                + fh + 2 + (fh + 1) * 6 + 3 + 4  // Product type
                + 4 + fh + 2 + 14 + 4  // Time range
                + 4 + fh + 2 + BASIS_ITEMS.length * (fh + 2) + 6  // Basis
                + 4 + 12 + 6;  // Bottom buttons
    }

    // ── Bottom status text ────────────────────────────────
    private void renderBottomStatus(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);
        String status = "Interactive Warngen (Editable)";
        int sx = (int)((this.width - 4) / PANEL_SCALE) - this.font.width(status);
        int sy = (int)((this.height - fh() - 2) / PANEL_SCALE);
        g.drawString(this.font, status, sx, sy, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    // ── Flat Windows 8 style button ───────────────────────
    private void flatBtn(GuiGraphics g, int x, int y, int w, int h, String label) {
        g.fill(x, y, x + w, y + h, PANEL_BG);
        g.fill(x, y, x + w, y + 1, PANEL_BDR);
        g.fill(x, y, x + 1, y + h, PANEL_BDR);
        g.fill(x + w - 1, y, x + w, y + h, PANEL_BDR);
        g.fill(x, y + h - 1, x + w, y + h, PANEL_BDR);
        g.drawString(this.font, label, x + 3, y + (h - fh()) / 2, TEXT_NORMAL, false);
    }

    // ── Radio button ──────────────────────────────────────
    private void drawRadio(GuiGraphics g, int cx, int cy, boolean selected, String label) {
        g.fill(cx - 3, cy - 3, cx + 3, cy + 3, PANEL_BDR);
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFFFFFFF);
        if (selected) g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFF000000);
        g.drawString(this.font, label, cx + 5, cy - fh() / 2, TEXT_NORMAL, false);
    }

    // ── Checkbox ──────────────────────────────────────────
    private void drawCheckbox(GuiGraphics g, int x, int y, boolean checked, String label) {
        g.fill(x, y, x + 8, y + 8, PANEL_BDR);
        g.fill(x + 1, y + 1, x + 7, y + 7, 0xFFFFFFFF);
        if (checked) g.drawString(this.font, "\u2713", x + 1, y, 0xFF000000, false);
        g.drawString(this.font, label, x + 11, y, TEXT_NORMAL, false);
    }

    // ═════════════════════════════════════════════════════
    //  INPUT
    // ═════════════════════════════════════════════════════
    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (openMenu >= 0 && toMenuSY(mouseY) < menuBarH()) {
            double mx = toMenuSX(mouseX);
            for (int i = 0; i < MENU_LABELS.length; i++)
                if (mx >= menuX(i) && mx < menuX(i) + menuW(i)) { openMenu = i; return; }
        }
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // ── Panel ─────────────────────────────────────────
        if (warnGenOpen) {
            // Title bar drag
            if (hitPanel(mouseX, mouseY, 0, 0, PANEL_W - 26, TITLE_H)) {
                draggingPanel = true;
                dragOffX = (int)(mouseX - panelX);
                dragOffY = (int)(mouseY - panelY);
                return true;
            }
            // Close [×]
            if (hitPanel(mouseX, mouseY, PANEL_W - 13, 2, 10, 10)) {
                warnGenOpen = false; return true;
            }
            // Reset button
            if (hitPanel(mouseX, mouseY, CONTENT_X, plResetBtnY, 40, 12)) {
                System.out.println("Reset clicked"); return true;
            }
            // Track type radios
            if (hitPanel(mouseX, mouseY, CONTENT_X + TRACK_X, plTrackY0 - 5, 100, fh() + 4)) { trackType = 0; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X + TRACK_X, plTrackY1 - 5, 100, fh() + 4)) { trackType = 1; return true; }
            // Edit radios
            if (hitPanel(mouseX, mouseY, CONTENT_X + EDIT_X, plEditY0 - 5, 80, fh() + 4)) { editType = 0; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X + EDIT_X, plEditY1 - 5, 80, fh() + 4)) { editType = 1; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X + EDIT_X, plEditY2 - 5, 80, fh() + 4)) { editType = 2; return true; }
            // Warned Area Visible checkbox
            if (hitPanel(mouseX, mouseY, CONTENT_X, plWarnedCheckY, 120, fh() + 2)) {
                warnedAreaVisible = !warnedAreaVisible; return true;
            }
            // Product type radios
            for (int i = 0; i < PRODUCT_TYPES.length; i++) {
                if (hitPanel(mouseX, mouseY, CONTENT_X, plProductY[i] - 5, PANEL_W - 8, fh() + 4)) {
                    selectedProduct = i; return true;
                }
            }
            // Basis list
            int basisItemH = fh() + 2;
            for (int i = 0; i < BASIS_ITEMS.length; i++) {
                if (hitPanel(mouseX, mouseY, CONTENT_X, plBasisStartY + i * basisItemH, PANEL_W - 8, basisItemH)) {
                    selectedBasis = i; return true;
                }
            }
            // Close button (bottom)
            if (hitPanel(mouseX, mouseY, PANEL_W - this.font.width("Close") - 12, plCloseBtnBottomY, this.font.width("Close") + 8, 12)) {
                warnGenOpen = false; return true;
            }
            // Create Text
            if (hitPanel(mouseX, mouseY, CONTENT_X, plCreateBtnY, this.font.width("Create Text") + 8, 12)) {
                System.out.println("Create Text clicked"); return true;
            }
            // Consume all other panel clicks
            if (hitPanel(mouseX, mouseY, 0, 0, PANEL_W, currentPanelH())) return true;
        }

        // ── Dot ───────────────────────────────────────────
        if (dotPlaced) {
            int r = 8;
            if (Math.abs(mouseX - dotX) <= r && Math.abs(mouseY - dotY) <= r) {
                draggingDot = true; return true;
            }
        }

        // ── Menu bar ──────────────────────────────────────
        double mmx = toMenuSX(mouseX), mmy = toMenuSY(mouseY);
        int bh = menuBarH();

        if (mmy < bh) {
            for (int i = 0; i < MENU_LABELS.length; i++) {
                if (mmx >= menuX(i) && mmx < menuX(i) + menuW(i)) {
                    openMenu = (openMenu == i) ? -1 : i; return true;
                }
            }
        }

        if (openMenu >= 0) {
            int lx = menuX(openMenu), dw = dropW(openMenu), dih = dropItemH();
            int dy = bh, dh = MENU_ITEMS[openMenu].length * dih + 4;
            if (mmx >= lx && mmx < lx + dw && mmy >= dy && mmy < dy + dh) {
                int index = (int)((mmy - dy - 2) / dih);
                if (index >= 0 && index < MENU_ITEMS[openMenu].length) {
                    String item = MENU_ITEMS[openMenu][index];
                    if (!item.equals("-")) {
                        assert minecraft != null;
                        if (openMenu == 0) {
                            if (item.equals("Exit"))       { minecraft.setScreen(new ConfirmExitScreen(this)); return true; }
                            if (item.equals("About CAVE")) { minecraft.setScreen(new AboutScreen(this));      return true; }
                        } else if (openMenu == 1) {
                            if (item.equals("Exit"))         minecraft.setScreen(new ConfirmExitScreen(this));
                            else                             minecraft.setScreen(new ComingSoonScreen(this));
                            return true;
                        } else if (openMenu == 4) {
                            if (item.equals("WarnGen"))    { warnGenOpen = !warnGenOpen; if (!dotPlaced) dotPlaced = true; return true; }
                            else                             minecraft.setScreen(new ComingSoonScreen(this));
                        } else {
                            minecraft.setScreen(new ComingSoonScreen(this)); return true;
                        }
                    }
                }
                openMenu = -1; return true;
            }
            openMenu = -1; return true;
        }

        // ── WarnGen toolbar button ─────────────────────────
        if (mouseX >= wgScreenX && mouseX < wgScreenX + wgScreenW
                && mouseY >= wgScreenY && mouseY < wgScreenY + wgScreenH) {
            warnGenOpen = !warnGenOpen;
            if (!dotPlaced) dotPlaced = true;
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingPanel) {
            panelX = (int)(mouseX - dragOffX);
            panelY = (int)(mouseY - dragOffY);
            panelX = Math.max(0, Math.min(panelX, (int)(this.width  - PANEL_W * PANEL_SCALE)));
            panelY = Math.max(0, Math.min(panelY, (int)(this.height - currentPanelH() * PANEL_SCALE)));
            return true;
        }
        if (draggingDot) {
            dotX = (int)mouseX;
            dotY = (int)mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingPanel = false;
        draggingDot   = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}