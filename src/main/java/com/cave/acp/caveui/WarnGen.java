package com.cave.acp.caveui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class WarnGen {
    private static final float PANEL_SCALE = 0.75f;

    private static final int TEXT_NORMAL = 0xFF000000;
    private static final int TEXT_GRAY = 0xFF888888;

    private static final int PANEL_BG = 0xFFF0F0F0;
    private static final int PANEL_TITLE = 0xFF1A538B;
    private static final int PANEL_SEP = 0xFFCCCCCC;
    private static final int PANEL_BDR = 0xFF999999;
    private static final int LIST_SEL = 0xFF3B78D4;

    private static final int PANEL_W = 280;
    private static final int TITLE_H = 14;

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

    private static final int TRACK_X = 99;
    private static final int EDIT_X = 185;
    private static final int CONTENT_X = 4;

    private boolean open = false;
    private boolean dotPlaced = false;
    private int panelX = 10;
    private int panelY = 50;
    private boolean draggingPanel = false;
    private int dragOffX, dragOffY;

    private int trackType = 0;
    private int editType = 2;
    private boolean warnedAreaVisible = true;
    private int selectedBasis = 0;
    private int selectedProduct = 1;

    private int plResetBtnY;
    private int plTrackY0, plTrackY1;
    private int plEditY0, plEditY1, plEditY2;
    private int plWarnedCheckY;
    private final int[] plProductY = new int[PRODUCT_TYPES.length];
    private int plBasisStartY;
    private int plCreateBtnY, plCloseBtnBottomY;

    private int dotX, dotY;
    private boolean draggingDot = false;

    private int toolbarButtonX, toolbarButtonY, toolbarButtonW, toolbarButtonH;

    public void init(int screenWidth, int screenHeight, int topOffset) {
        dotX = screenWidth / 2;
        dotY = (screenHeight + topOffset) / 2;
        panelY = topOffset + 4;
    }

    public boolean hasStatus() {
        return dotPlaced || open;
    }

    public void toggleOpen() {
        open = !open;
        if (!dotPlaced) dotPlaced = true;
    }

    public int renderToolbarButton(GuiGraphics g, Font font, int x, int y, int height, double mouseX, double mouseY,
                                   float toolbarScale) {
        int w = font.width("WarnGen") + 8;
        int h = height - 4;
        int buttonY = y + 2;
        boolean hovered = mouseX >= x && mouseX < x + w && mouseY >= buttonY && mouseY < buttonY + h;

        g.fill(x, buttonY, x + w, buttonY + h, 0xFFFFFF00);
        g.drawString(font, "WarnGen", x + 4, buttonY + (h - fh(font)) / 2, 0xFF000000, false);
        if (hovered) {
            g.fill(x - 2, buttonY - 2, x + w + 2, buttonY - 1, 0xFF00CCCC);
            g.fill(x - 2, buttonY + h + 1, x + w + 2, buttonY + h + 2, 0xFF00CCCC);
            g.fill(x - 2, buttonY - 2, x - 1, buttonY + h + 2, 0xFF00CCCC);
            g.fill(x + w + 1, buttonY - 2, x + w + 2, buttonY + h + 2, 0xFF00CCCC);
        }

        toolbarButtonX = (int)(x * toolbarScale);
        toolbarButtonY = (int)(buttonY * toolbarScale);
        toolbarButtonW = (int)(w * toolbarScale);
        toolbarButtonH = (int)(h * toolbarScale);
        return x + w + 6;
    }

    public void render(GuiGraphics g, Font font, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        if (dotPlaced) renderDot(g, font);
        if (open) renderPanel(g, font, mouseX, mouseY);
        if (hasStatus()) renderBottomStatus(g, font, screenWidth, screenHeight);
    }

    public boolean mouseClicked(Font font, double mouseX, double mouseY, int screenWidth, int screenHeight) {
        if (open) {
            if (hitPanel(mouseX, mouseY, 0, 0, PANEL_W - 26, TITLE_H)) {
                draggingPanel = true;
                dragOffX = (int)(mouseX - panelX);
                dragOffY = (int)(mouseY - panelY);
                return true;
            }
            if (hitPanel(mouseX, mouseY, PANEL_W - 13, 2, 10, 10)) {
                open = false;
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X, plResetBtnY, 40, 12)) {
                System.out.println("Reset clicked");
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X + TRACK_X, plTrackY0 - 5, 100, fh(font) + 4)) {
                trackType = 0;
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X + TRACK_X, plTrackY1 - 5, 100, fh(font) + 4)) {
                trackType = 1;
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X + EDIT_X, plEditY0 - 5, 80, fh(font) + 4)) {
                editType = 0;
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X + EDIT_X, plEditY1 - 5, 80, fh(font) + 4)) {
                editType = 1;
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X + EDIT_X, plEditY2 - 5, 80, fh(font) + 4)) {
                editType = 2;
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X, plWarnedCheckY, 120, fh(font) + 2)) {
                warnedAreaVisible = !warnedAreaVisible;
                return true;
            }
            for (int i = 0; i < PRODUCT_TYPES.length; i++) {
                if (hitPanel(mouseX, mouseY, CONTENT_X, plProductY[i] - 5, PANEL_W - 8, fh(font) + 4)) {
                    selectedProduct = i;
                    return true;
                }
            }
            int basisItemH = fh(font) + 2;
            for (int i = 0; i < BASIS_ITEMS.length; i++) {
                if (hitPanel(mouseX, mouseY, CONTENT_X, plBasisStartY + i * basisItemH, PANEL_W - 8, basisItemH)) {
                    selectedBasis = i;
                    return true;
                }
            }
            if (hitPanel(mouseX, mouseY, PANEL_W - font.width("Close") - 12, plCloseBtnBottomY,
                    font.width("Close") + 8, 12)) {
                open = false;
                return true;
            }
            if (hitPanel(mouseX, mouseY, CONTENT_X, plCreateBtnY, font.width("Create Text") + 8, 12)) {
                System.out.println("Create Text clicked");
                return true;
            }
            if (hitPanel(mouseX, mouseY, 0, 0, PANEL_W, currentPanelH(font))) return true;
        }

        if (dotPlaced) {
            int r = 8;
            if (Math.abs(mouseX - dotX) <= r && Math.abs(mouseY - dotY) <= r) {
                draggingDot = true;
                return true;
            }
        }

        if (mouseX >= toolbarButtonX && mouseX < toolbarButtonX + toolbarButtonW
                && mouseY >= toolbarButtonY && mouseY < toolbarButtonY + toolbarButtonH) {
            toggleOpen();
            return true;
        }

        return false;
    }

    public boolean mouseDragged(Font font, double mouseX, double mouseY, int screenWidth, int screenHeight) {
        if (draggingPanel) {
            panelX = (int)(mouseX - dragOffX);
            panelY = (int)(mouseY - dragOffY);
            panelX = Math.clamp(panelX, 0, (int)(screenWidth - PANEL_W * PANEL_SCALE));
            panelY = Math.clamp(panelY, 0, (int)(screenHeight - currentPanelH(font) * PANEL_SCALE));
            return true;
        }
        if (draggingDot) {
            dotX = (int)mouseX;
            dotY = (int)mouseY;
            return true;
        }
        return false;
    }

    public void mouseReleased() {
        draggingPanel = false;
        draggingDot = false;
    }

    private void renderDot(GuiGraphics g, Font font) {
        int r = 3;
        g.fill(dotX - r, dotY - r, dotX + r, dotY + r, 0xFFFFFFFF);
        g.fill(dotX - r, dotY - r, dotX - r + 1, dotY - r + 1, 0x00000000);
        g.fill(dotX + r - 1, dotY - r, dotX + r, dotY - r + 1, 0x00000000);
        g.fill(dotX - r, dotY + r - 1, dotX - r + 1, dotY + r, 0x00000000);
        g.fill(dotX + r - 1, dotY + r - 1, dotX + r, dotY + r, 0x00000000);

        if (open) {
            int rr = 7;
            g.fill(dotX - rr, dotY - rr, dotX + rr, dotY - rr + 1, 0xFFFFFFFF);
            g.fill(dotX - rr, dotY + rr - 1, dotX + rr, dotY + rr, 0xFFFFFFFF);
            g.fill(dotX - rr, dotY - rr, dotX - rr + 1, dotY + rr, 0xFFFFFFFF);
            g.fill(dotX + rr - 1, dotY - rr, dotX + rr, dotY + rr, 0xFFFFFFFF);
        }

        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);
        int lx = (int)((dotX + 10) / PANEL_SCALE);
        int ly = (int)((dotY - fh(font) / 2f) / PANEL_SCALE);
        g.drawString(font, "Drag me to storm", lx, ly, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    private void renderPanel(GuiGraphics g, Font font, int mouseX, int mouseY) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);

        int ox = (int)(panelX / PANEL_SCALE);
        int oy = (int)(panelY / PANEL_SCALE);

        g.fill(ox + 3, oy + 3, ox + PANEL_W + 3, oy + 3, 0x55000000);
        g.fill(ox + 2, oy + 2, ox + PANEL_W + 2, oy + currentPanelH(font) + 2, 0x55000000);

        g.fill(ox, oy, ox + PANEL_W, oy + currentPanelH(font), PANEL_BG);

        g.fill(ox, oy, ox + PANEL_W, oy + 1, PANEL_BDR);
        g.fill(ox, oy, ox + 1, oy + currentPanelH(font), PANEL_BDR);
        g.fill(ox + PANEL_W - 1, oy, ox + PANEL_W, oy + currentPanelH(font), PANEL_BDR);
        g.fill(ox, oy + currentPanelH(font) - 1, ox + PANEL_W, oy + currentPanelH(font), PANEL_BDR);

        g.fill(ox + 1, oy + 1, ox + PANEL_W - 1, oy + TITLE_H, PANEL_TITLE);
        g.drawString(font, "WarnGen", ox + 5, oy + (TITLE_H - fh(font)) / 2, 0xFFFFFFFF, false);

        int cbX = ox + PANEL_W - 13, cbY = oy + 2;
        g.fill(cbX, cbY, cbX + 10, cbY + 10, 0xFFCC2020);
        g.drawString(font, "\u00D7", cbX + 2, cbY + 1, 0xFFFFFFFF, false);

        int mbX = cbX - 12, mbY = oy + 2;
        g.fill(mbX, mbY, mbX + 10, mbY + 10, 0xFF888888);
        g.drawString(font, "_", mbX + 3, mbY + 1, 0xFFFFFFFF, false);

        int cx = ox + CONTENT_X;
        int cy = oy + TITLE_H + 3;

        g.drawString(font, "Reset Tracking", cx, cy, TEXT_NORMAL, false);
        g.drawString(font, "Track type", cx + TRACK_X, cy, TEXT_NORMAL, false);
        g.drawString(font, "Edit", cx + EDIT_X, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;

        plResetBtnY = cy - oy;
        flatBtn(g, font, cx, cy, 40, 12, "Reset");

        plTrackY0 = cy + 4 - oy;
        drawRadio(g, font, cx + TRACK_X + 4, cy + 4, trackType == 0, "Single Storm");
        cy += fh(font) + 2;
        plTrackY1 = cy + 4 - oy;
        drawRadio(g, font, cx + TRACK_X + 4, cy + 4, trackType == 1, "Line of Storms");

        int editBaseY = oy + TITLE_H + 3 + fh(font) + 2;
        plEditY0 = editBaseY + 4 - oy;
        drawRadio(g, font, cx + EDIT_X + 4, editBaseY + 4, editType == 0, "Box");
        plEditY1 = editBaseY + fh(font) + 2 + 4 - oy;
        drawRadio(g, font, cx + EDIT_X + 4, editBaseY + fh(font) + 2 + 4, editType == 1, "Track");
        plEditY2 = editBaseY + (fh(font) + 2) * 2 + 4 - oy;
        drawRadio(g, font, cx + EDIT_X + 4, editBaseY + (fh(font) + 2) * 2 + 4, editType == 2, "Box and Track");

        cy += fh(font) + 14;

        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP);
        cy += 4;

        g.drawString(font, "Instructions:", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        g.drawString(font, "Move Centroid to Storm in any Frame", cx, cy, TEXT_GRAY, false);
        cy += fh(font) + 4;

        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP);
        cy += 4;

        g.drawString(font, "Redraw Box on Screen from:", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        flatBtn(g, font, cx, cy, 35, 11, "Track");
        flatBtn(g, font, cx + 39, cy, font.width("Warned/Hatched Area") + 8, 11, "Warned/Hatched Area");
        flatBtn(g, font, cx + 39 + font.width("Warned/Hatched Area") + 12, cy,
                font.width("Preset Threat Area") + 8, 11, "Preset Threat Area");
        cy += 14;
        plWarnedCheckY = cy - oy;
        drawCheckbox(g, font, cx + 2, cy, warnedAreaVisible, "Warned Area Visible");
        cy += fh(font) + 4;

        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP);
        cy += 4;

        g.drawString(font, "Product type", cx, cy, TEXT_NORMAL, false);
        flatBtn(g, font, cx + PANEL_W - 70, cy - 1, 66, 11, "UPDATE LIST");
        cy += fh(font) + 2;

        for (int i = 0; i < PRODUCT_TYPES.length; i++) {
            plProductY[i] = cy + 4 - oy;
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, PRODUCT_TYPES[i]);
            cy += fh(font) + 1;
        }
        cy += 3;

        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP);
        cy += 4;

        g.drawString(font, "Time Range", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        flatBtn(g, font, cx, cy, 43, 11, "30 min \u25BE");
        g.drawString(font, "", cx + 42, cy + 1, TEXT_GRAY, false);
        cy += 14;

        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP);
        cy += 4;

        g.drawString(font, "***** BASIS FOR WARNING *****", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;

        int listH = BASIS_ITEMS.length * (fh(font) + 2) + 2;
        g.fill(cx, cy, ox + PANEL_W - 4, cy + listH, 0xFFFFFFFF);
        g.fill(cx, cy, ox + PANEL_W - 4, cy + 1, PANEL_BDR);
        g.fill(cx, cy, cx + 1, cy + listH, PANEL_BDR);
        g.fill(ox + PANEL_W - 5, cy, ox + PANEL_W - 4, cy + listH, PANEL_BDR);
        g.fill(cx, cy + listH - 1, ox + PANEL_W - 4, cy + listH, PANEL_BDR);

        plBasisStartY = cy + 1 - oy;
        for (int i = 0; i < BASIS_ITEMS.length; i++) {
            int iy = cy + 1 + i * (fh(font) + 2);
            if (i == selectedBasis) {
                g.fill(cx + 1, iy, ox + PANEL_W - 5, iy + fh(font) + 2, LIST_SEL);
                g.drawString(font, BASIS_ITEMS[i], cx + 3, iy + 1, 0xFFFFFFFF, false);
            } else {
                g.drawString(font, BASIS_ITEMS[i], cx + 3, iy + 1, TEXT_NORMAL, false);
            }
        }
        cy += listH + 4;

        g.fill(ox + 2, cy, ox + PANEL_W - 2, cy + 1, PANEL_SEP);
        cy += 4;

        plCreateBtnY = cy - oy;
        plCloseBtnBottomY = cy - oy;
        flatBtn(g, font, cx, cy, font.width("Create Text") + 8, 12, "Create Text");
        flatBtn(g, font, ox + PANEL_W - font.width("Close") - 12, cy, font.width("Close") + 8, 12, "Close");

        g.pose().popPose();
    }

    private void renderBottomStatus(GuiGraphics g, Font font, int screenWidth, int screenHeight) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);
        String status = "Interactive Warngen (Editable)";
        int sx = (int)((screenWidth - 4) / PANEL_SCALE) - font.width(status);
        int sy = (int)((screenHeight - fh(font) - 2) / PANEL_SCALE);
        g.drawString(font, status, sx, sy, 0xFFFFFFFF, false);
        g.pose().popPose();
    }

    private int currentPanelH(Font font) {
        int fh = font.lineHeight;
        return TITLE_H + 3
                + (fh + 2) * 3 + 4
                + 4 + fh + 1 + fh + 4 + 4
                + 4 + fh + 2 + 14 + fh + 4 + 4
                + fh + 2 + (fh + 1) * PRODUCT_TYPES.length + 3 + 4
                + 4 + fh + 2 + 14 + 4
                + 4 + fh + 2 + BASIS_ITEMS.length * (fh + 2) + 6
                + 4 + 12 + 6;
    }

    private void flatBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label) {
        g.fill(x, y, x + w, y + h, PANEL_BG);
        g.fill(x, y, x + w, y + 1, PANEL_BDR);
        g.fill(x, y, x + 1, y + h, PANEL_BDR);
        g.fill(x + w - 1, y, x + w, y + h, PANEL_BDR);
        g.fill(x, y + h - 1, x + w, y + h, PANEL_BDR);
        g.drawString(font, label, x + 3, y + (h - fh(font)) / 2, TEXT_NORMAL, false);
    }

    private void drawRadio(GuiGraphics g, Font font, int cx, int cy, boolean selected, String label) {
        g.fill(cx - 3, cy - 3, cx + 3, cy + 3, PANEL_BDR);
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFFFFFFF);
        if (selected) g.fill(cx - 1, cy - 1, cx + 1, cy + 1, 0xFF000000);
        g.drawString(font, label, cx + 5, cy - fh(font) / 2, TEXT_NORMAL, false);
    }

    private void drawCheckbox(GuiGraphics g, Font font, int x, int y, boolean checked, String label) {
        g.fill(x, y, x + 8, y + 8, PANEL_BDR);
        g.fill(x + 1, y + 1, x + 7, y + 7, 0xFFFFFFFF);
        if (checked) g.drawString(font, "\u2713", x + 1, y, 0xFF000000, false);
        g.drawString(font, label, x + 11, y, TEXT_NORMAL, false);
    }

    private double toPanelLX(double sx) {
        return (sx - panelX) / PANEL_SCALE;
    }

    private double toPanelLY(double sy) {
        return (sy - panelY) / PANEL_SCALE;
    }

    private boolean hitPanel(double sx, double sy, int lx, int ly, int lw, int lh) {
        double px = toPanelLX(sx), py = toPanelLY(sy);
        return px >= lx && px < lx + lw && py >= ly && py < ly + lh;
    }

    private int fh(Font font) {
        return font.lineHeight;
    }
}
