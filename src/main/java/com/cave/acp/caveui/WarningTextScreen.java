package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class WarningTextScreen extends Screen {

    private final WarningTextGenerator generator;
    private final Screen parentScreen;
    private String warningText;
    private int scrollOffset = 0;

    private static final float PANEL_SCALE = 0.75f;
    private static final int TEXT_NORMAL = 0xFF000000;
    private static final int TEXT_GRAY = 0xFF888888;
    private static final int PANEL_BG = 0xFFF0F0F0;
    private static final int PANEL_TITLE = 0xFF1A538B;
    private static final int PANEL_SEP = 0xFFCCCCCC;
    private static final int PANEL_BDR = 0xFF999999;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int TITLE_H = 14;
    private static final int CONTENT_X = 4;
    private static final int RESIZE_MARGIN = 8;

    private int panelW = 600;
    private int panelH = 400;
    private int panelX = 50;
    private int panelY = 50;

    private boolean draggingPanel = false;
    private int dragOffX, dragOffY;
    private boolean resizingPanel = false;
    private int resizeMode = 0;

    private int btnCopyX, btnCopyY, btnCopyW, btnCopyH;
    private int btnIssueX, btnIssueY, btnIssueW, btnIssueH;

    public WarningTextScreen(WarningTextGenerator generator, Screen parentScreen) {
        super(Component.literal("Warning Text"));
        this.generator = generator;
        this.parentScreen = parentScreen;
        this.warningText = generator.generateWarningText();
    }

    @Override
    protected void init() {
        super.init();
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);

        int ox = (int)(panelX / PANEL_SCALE);
        int oy = (int)(panelY / PANEL_SCALE);

        g.fill(ox + 2, oy + 2, ox + panelW + 2, oy + panelH + 2, 0x55000000);
        g.fill(ox, oy, ox + panelW, oy + panelH, PANEL_BG);
        g.fill(ox, oy, ox + panelW, oy + 1, PANEL_BDR);
        g.fill(ox, oy, ox + 1, oy + panelH, PANEL_BDR);
        g.fill(ox + panelW - 1, oy, ox + panelW, oy + panelH, PANEL_BDR);
        g.fill(ox, oy + panelH - 1, ox + panelW, oy + panelH, PANEL_BDR);

        g.fill(ox + 1, oy + 1, ox + panelW - 1, oy + TITLE_H, PANEL_TITLE);
        g.drawString(this.font, "Warning Text", ox + 5, oy + (TITLE_H - fh(this.font)) / 2, WHITE, false);

        int cbX = ox + panelW - 13;
        int cbY = oy + 2;
        g.fill(cbX, cbY, cbX + 10, cbY + 10, 0xFFCC2020);
        g.drawString(this.font, "\u00D7", cbX + 2, cbY + 1, WHITE, false);

        int contentLeft = (int)(panelX + CONTENT_X * PANEL_SCALE);
        int contentTop = (int)(panelY + TITLE_H * PANEL_SCALE);
        int contentW = (int)(panelW * PANEL_SCALE - 20);
        int contentH = (int)((panelH - TITLE_H - 30) * PANEL_SCALE);
        int contentRight = contentLeft + contentW;
        int contentBottom = contentTop + contentH;

        g.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
        g.pose().pushPose();
        g.pose().translate(0, -scrollOffset, 0);

        int ty = (int)(contentTop / PANEL_SCALE) + 2;
        String[] lines = warningText.split("\n");

        for (String line : lines) {
            if (ty * PANEL_SCALE + fh(this.font) > contentTop && ty * PANEL_SCALE < contentBottom / PANEL_SCALE) {
                g.drawString(this.font, line, (int)(contentLeft / PANEL_SCALE) + 2, ty, TEXT_NORMAL, false);
            }
            ty += fh(this.font);
        }

        g.pose().popPose();
        g.disableScissor();

        int btnY = oy + panelH - 16;
        flatBtn(g, this.font, ox + CONTENT_X, btnY, this.font.width("Copy Text") + 8, 12, "Copy Text", "copy_text");
        flatBtn(g, this.font, ox + panelW - this.font.width("Issue") - 12, btnY, this.font.width("Issue") + 8, 12, "Issue", "issue_text");

        g.pose().popPose();

        if (mouseX >= cbX * PANEL_SCALE + panelX && mouseX < (cbX + 10) * PANEL_SCALE + panelX &&
                mouseY >= cbY * PANEL_SCALE + panelY && mouseY < (cbY + 10) * PANEL_SCALE + panelY) {
            this.onClose();
        }
    }

    private void flatBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label, String id) {
        g.fill(x, y, x + w, y + h, PANEL_BG);
        g.fill(x, y, x + w, y + 1, PANEL_BDR);
        g.fill(x, y, x + 1, y + h, PANEL_BDR);
        g.fill(x + w - 1, y, x + w, y + h, PANEL_BDR);
        g.fill(x, y + h - 1, x + w, y + h, PANEL_BDR);
        g.drawString(font, label, x + 3, y + (h - fh(font)) / 2, TEXT_NORMAL, false);
    }

    private int fh(Font font) {
        return font.lineHeight;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double panelLX = (mouseX - panelX) / PANEL_SCALE;
        double panelLY = (mouseY - panelY) / PANEL_SCALE;

        if (panelLX < 0 || panelLX >= panelW || panelLY < 0 || panelLY >= panelH) {
            return false;
        }

        int ox = (int)(panelX / PANEL_SCALE);
        int oy = (int)(panelY / PANEL_SCALE);
        int cbX = ox + panelW - 13;
        int cbY = oy + 2;

        if (mouseX >= cbX * PANEL_SCALE && mouseX < (cbX + 10) * PANEL_SCALE &&
                mouseY >= cbY * PANEL_SCALE && mouseY < (cbY + 10) * PANEL_SCALE) {
            if (parentScreen != null) {
                this.minecraft.setScreen(parentScreen);
            }
            return true;
        }

        if (panelLX >= panelW - RESIZE_MARGIN && panelLY >= panelH - RESIZE_MARGIN && panelLX <= panelW && panelLY <= panelH) {
            resizingPanel = true;
            resizeMode = 3;
            return true;
        } else if (panelLX >= panelW - RESIZE_MARGIN && panelLX <= panelW && panelLY >= 0 && panelLY <= panelH) {
            resizingPanel = true;
            resizeMode = 1;
            return true;
        } else if (panelLY >= panelH - RESIZE_MARGIN && panelLY <= panelH && panelLX >= 0 && panelLX <= panelW) {
            resizingPanel = true;
            resizeMode = 2;
            return true;
        }

        if (panelLY >= 0 && panelLY <= TITLE_H && panelLX >= 0 && panelLX < panelW - 26) {
            draggingPanel = true;
            dragOffX = (int)(mouseX - panelX);
            dragOffY = (int)(mouseY - panelY);
            return true;
        }

        if (panelLX >= 3 && panelLX < 3 + this.font.width("Copy Text") + 8 &&
                panelLY >= panelH - 16 && panelLY < panelH - 4) {
            copyToClipboard();
            return true;
        }

        if (panelLX >= panelW - this.font.width("Issue") - 12 && panelLX < panelW - 4 &&
                panelLY >= panelH - 16 && panelLY < panelH - 4) {
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (resizingPanel) {
            double panelLX = (mouseX - panelX) / PANEL_SCALE;
            double panelLY = (mouseY - panelY) / PANEL_SCALE;

            if (resizeMode == 1 || resizeMode == 3) {
                panelW = (int) Math.max(300, panelLX);
            }
            if (resizeMode == 2 || resizeMode == 3) {
                panelH = (int) Math.max(200, panelLY);
            }
            return true;
        }

        if (draggingPanel) {
            panelX = (int)(mouseX - dragOffX);
            panelY = (int)(mouseY - dragOffY);
            panelX = Math.max(0, Math.min((int)(this.width - panelW * PANEL_SCALE), panelX));
            panelY = Math.max(0, Math.min((int)(this.height - panelH * PANEL_SCALE), panelY));
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int contentLeft = (int)(panelX + CONTENT_X * PANEL_SCALE);
        int contentTop = (int)(panelY + TITLE_H * PANEL_SCALE);
        int contentW = (int)(panelW * PANEL_SCALE - 20);
        int contentH = (int)((panelH - TITLE_H - 30) * PANEL_SCALE);
        int contentRight = contentLeft + contentW;
        int contentBottom = contentTop + contentH;

        if (mouseX < contentLeft || mouseX > contentRight || mouseY < contentTop || mouseY > contentBottom) {
            return false;
        }

        int maxScroll = Math.max(0, (warningText.split("\n").length * this.font.lineHeight) - contentH);
        scrollOffset -= (int)(scrollY * 15);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingPanel = false;
        resizingPanel = false;
        return false;
    }

    private void copyToClipboard() {
        if (this.minecraft != null && this.minecraft.keyboardHandler != null) {
            this.minecraft.keyboardHandler.setClipboard(warningText);
        }
    }

    @Override
    public void onClose() {
        if (parentScreen != null) {
            this.minecraft.setScreen(parentScreen);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}