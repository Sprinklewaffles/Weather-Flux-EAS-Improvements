package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;

public class WarningTextScreen {

    private final WarningTextGenerator generator;
    private final Font font;
    private String warningText;
    private int scrollOffset = 0;
    private boolean open = true;
    private int screenWidth;
    private int screenHeight;

    private WarningIssuanceHelper issuanceHelper;

    private boolean showingConfirmation = false;
    private int confirmPanelX, confirmPanelY, confirmPanelW, confirmPanelH;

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

    public WarningTextScreen(WarningTextGenerator generator, Font font, int screenWidth, int screenHeight) {
        this.generator = generator;
        this.font = font;
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        this.issuanceHelper = new WarningIssuanceHelper(generator.getWarnGen());

        String baseText = generator.generateWarningText();
        this.warningText = generator.insertPlayerName(baseText, issuanceHelper.getPlayerName());
    }

    public void render(GuiGraphics g, int mouseX, int mouseY) {
        g.pose().pushMatrix();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE);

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

        int contentLeft = ox + CONTENT_X;
        int contentTop = oy + TITLE_H;
        int contentRight = ox + panelW - 10;
        int contentBottom = oy + panelH - 20;

        g.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
        g.pose().pushMatrix();
        g.pose().translate(0, -scrollOffset);

        int ty = contentTop + 2;
        String[] lines = warningText.split("\n");

        for (String line : lines) {
            if (ty + fh(this.font) > contentTop && ty < contentBottom) {
                g.drawString(this.font, line, contentLeft + 2, ty, TEXT_NORMAL, false);
            }
            ty += fh(this.font);
        }

        g.pose().popMatrix();
        g.disableScissor();

        int btnY = oy + panelH - 16;
        flatBtn(g, this.font, ox + CONTENT_X, btnY, this.font.width("Copy Text") + 8, 12, "Copy Text", "copy_text");
        flatBtn(g, this.font, ox + panelW - this.font.width("Issue") - 12, btnY, this.font.width("Issue") + 8, 12, "Issue", "issue_text");

        if (showingConfirmation) {
            renderConfirmationDialog(g);
        }

        g.pose().popMatrix();

        if (mouseX >= cbX * PANEL_SCALE + panelX && mouseX < (cbX + 10) * PANEL_SCALE + panelX &&
                mouseY >= cbY * PANEL_SCALE + panelY && mouseY < (cbY + 10) * PANEL_SCALE + panelY) {
            this.open = false;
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

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double panelLX = (mouseX - panelX) / PANEL_SCALE;
        double panelLY = (mouseY - panelY) / PANEL_SCALE;

        if (showingConfirmation) {
            double confirmLX = (mouseX / PANEL_SCALE) - confirmPanelX;
            double confirmLY = (mouseY / PANEL_SCALE) - confirmPanelY;

            System.out.println("[Confirmation Dialog] Click at confirmLX: " + confirmLX + ", confirmLY: " + confirmLY);
            System.out.println("[Button Check] Y range: " + (confirmPanelH - 20) + "-" + (confirmPanelH - 8) + ", X range: 135-195");

            if (confirmLX >= 0 && confirmLX < confirmPanelW && confirmLY >= 0 && confirmLY < confirmPanelH) {
                int btnY = confirmPanelH - 20;
                int btnW = 60;
                int btnH = 12;
                int btnSpacing = 10;
                int totalBtnW = (btnW * 2) + btnSpacing;
                int startX = (confirmPanelW - totalBtnW) / 2;

                if (confirmLX >= startX && confirmLX < startX + btnW && confirmLY >= btnY && confirmLY < btnY + btnH) {
                    System.out.println("[Confirmation Dialog] ISSUE BUTTON CLICKED!");
                    issueWarning();
                    return true;
                }
                if (confirmLX >= startX + btnW + btnSpacing && confirmLX < startX + btnW + btnSpacing + btnW &&
                        confirmLY >= btnY && confirmLY < btnY + btnH) {
                    System.out.println("[Confirmation Dialog] CANCEL BUTTON CLICKED!");
                    showingConfirmation = false;
                    return true;
                }
                return true;
            }
        }

        if (panelLX < 0 || panelLX >= panelW || panelLY < 0 || panelLY >= panelH) {
            return false;
        }

        int ox = (int)(panelX / PANEL_SCALE);
        int oy = (int)(panelY / PANEL_SCALE);
        int cbX = ox + panelW - 13;
        int cbY = oy + 2;

        if (mouseX >= cbX * PANEL_SCALE && mouseX < (cbX + 10) * PANEL_SCALE &&
                mouseY >= cbY * PANEL_SCALE && mouseY < (cbY + 10) * PANEL_SCALE) {
            this.open = false;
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
            System.out.println("[Issue Button] Clicked!");
            showConfirmationDialog();
            return true;
        }

        return false;
    }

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
            panelX = Math.max(0, Math.min((int)(screenWidth - panelW * PANEL_SCALE), panelX));
            panelY = Math.max(0, Math.min((int)(screenHeight - panelH * PANEL_SCALE), panelY));
            return true;
        }

        return false;
    }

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

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingPanel = false;
        resizingPanel = false;
        return false;
    }

    public boolean isOpen() {
        return open;
    }

    public void close() {
        this.open = false;
    }

    private void copyToClipboard() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc != null && mc.keyboardHandler != null) {
            mc.keyboardHandler.setClipboard(warningText);
        }
    }

    private void showConfirmationDialog() {
        showingConfirmation = true;
        confirmPanelW = 400;
        confirmPanelH = 200;

        confirmPanelX = (int) (((screenWidth / PANEL_SCALE) - confirmPanelW) / 2);
        confirmPanelY = (int) (((screenHeight / PANEL_SCALE) - confirmPanelH) / 2);
    }

    private void renderConfirmationDialog(GuiGraphics g) {
        System.out.println("[renderConfirmationDialog] Drawing at " + confirmPanelX + ", " + confirmPanelY);

        int ox = confirmPanelX;
        int oy = confirmPanelY;

        g.fill(ox + 2, oy + 2, ox + confirmPanelW + 2, oy + confirmPanelH + 2, 0x55000000);
        g.fill(ox, oy, ox + confirmPanelW, oy + confirmPanelH, PANEL_BG);
        g.fill(ox, oy, ox + confirmPanelW, oy + 1, PANEL_BDR);
        g.fill(ox, oy, ox + 1, oy + confirmPanelH, PANEL_BDR);
        g.fill(ox + confirmPanelW - 1, oy, ox + confirmPanelW, oy + confirmPanelH, PANEL_BDR);
        g.fill(ox, oy + confirmPanelH - 1, ox + confirmPanelW, oy + confirmPanelH, PANEL_BDR);

        g.fill(ox + 1, oy + 1, ox + confirmPanelW - 1, oy + TITLE_H, PANEL_TITLE);
        g.drawString(font, "Confirm Warning Issuance", ox + 5, oy + (TITLE_H - fh(font)) / 2, WHITE, false);

        int textY = oy + TITLE_H + 10;
        g.drawString(font, "Issue warning to all players?", ox + 10, textY, TEXT_NORMAL, false);
        g.drawString(font, "Issued by: " + issuanceHelper.getPlayerName(), ox + 10, textY + fh(font) + 5, TEXT_GRAY, false);

        int btnY = oy + confirmPanelH - 20;
        int btnW = 60;
        int btnH = 12;
        int btnSpacing = 10;
        int totalBtnW = (btnW * 2) + btnSpacing;
        int startX = ox + (confirmPanelW - totalBtnW) / 2;

        flatBtn(g, font, startX, btnY, btnW, btnH, "Issue", "confirm_issue");
        flatBtn(g, font, startX + btnW + btnSpacing, btnY, btnW, btnH, "Cancel", "cancel_issue");
    }

    private void issueWarning() {
        boolean success = issuanceHelper.issueWarning(warningText);
        if (success) {
            showingConfirmation = false;
            this.open = false;
            generator.getWarnGen().resetAndClose();
            System.out.println("[WarnGen] Issuance complete - window closing");
        } else {
            System.out.println("[WarnGen] Issuance failed");
        }
    }

    public void setOpen(boolean open) {
        this.open = open;
    }
}
