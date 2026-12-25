package com.cave.acp.caveui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import org.lwjgl.glfw.GLFW;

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
    private static final int SELECTION_BG = 0xFF2B6CB0;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int BLACK = 0xFF000000;
    private static final int TITLE_H = 14;
    private static final int CONTENT_X = 4;
    private static final int RESIZE_MARGIN = 8;

    private int panelW = 600;
    private int panelH = 420;
    private int panelX = 50;
    private int panelY = 50;

    private boolean draggingPanel = false;
    private int dragOffX, dragOffY;
    private boolean resizingPanel = false;
    private int resizeMode = 0;

    private final boolean customSpsEditable;
    private final boolean customMesoEditable;
    private String mesoTemplate = "";
    private String customMesoInput = "";
    private String customBodyInput = "STRONG TO GUSTY WINDS AND BRIEF HEAVY RAINFALL ARE MOVING ACROSS THE AREA.";
    private String customHazardInput = "GUSTY WINDS UP TO 45 MPH AND SMALL HAIL.";
    private String customSourceInput = "";
    private String customImpactInput = "GUSTY WINDS COULD KNOCK DOWN TREE LIMBS AND BLOW AROUND UNSECURED OBJECTS.";

    private int activeInputField = 0;
    private int cursorPos = 0;
    private int selectionAnchor = 0;
    private boolean selectingText = false;
    private final int[] fieldScrollX = new int[4];

    public WarningTextScreen(WarningTextGenerator generator, Font font, int screenWidth, int screenHeight) {
        this.generator = generator;
        this.font = font;
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
        this.issuanceHelper = new WarningIssuanceHelper(generator.getWarnGen());

        clampPanelBounds();
        this.panelX = Math.max(0, (int) ((screenWidth - panelW * PANEL_SCALE) / 2.0f));
        this.panelY = Math.max(0, (int) ((screenHeight - panelH * PANEL_SCALE) / 2.0f));

        WarnGen wg = generator.getWarnGen();
        boolean canCustomSps = com.cave.acp.BroadcasterAwipsClientNetwork.hasWfoLevel(
                com.cave.acp.BroadcasterAwipsData.WFO_LEVEL_CUSTOM_SPS
        );
        this.customSpsEditable = (!wg.isSpcWatchMode()
                && wg.getActiveWfoProduct() == 2
                && wg.selectedSpsMode == 1
                && canCustomSps);

        this.customMesoEditable = wg.isSpcWatchMode()
                && wg.selectedProduct == 6
                && WarnGen.MESO_DISC_TYPES[wg.selectedMesoscaleDiscussionType].equals("Watch discussion");

        if (this.customMesoEditable) {
            this.mesoTemplate = generator.insertPlayerName(generator.generateWarningText(), issuanceHelper.getPlayerName());
            rebuildCustomSpsText();
        } else if (this.customSpsEditable) {
            this.cursorPos = customBodyInput.length();
            this.selectionAnchor = this.cursorPos;
            rebuildCustomSpsText();
        } else {
            String baseText = generator.generateWarningText();
            this.warningText = generator.insertPlayerName(baseText, issuanceHelper.getPlayerName());
        }
    }

    private void rebuildCustomSpsText() {
        if (customMesoEditable) {
            String message = customMesoInput.isBlank() ? "TYPE YOUR ALERT HERE" : customMesoInput.trim();
            this.warningText = mesoTemplate.replace("DISCUSSION...TYPE YOUR ALERT HERE",
                    generator.wrapParagraph("DISCUSSION..." + message, 66));
            return;
        }
        this.warningText = generator.buildCustomSpsBulletin(
                customBodyInput,
                customHazardInput,
                customSourceInput,
                customImpactInput
        );
    }

    private int getCustomEditorHeight() {
        if (customMesoEditable) return 32;
        return customSpsEditable ? 104 : 0;
    }

    private void clampPanelBounds() {
        int maxW = Math.max(240, (int) ((screenWidth - 12) / PANEL_SCALE));
        int maxH = Math.max(160, (int) ((screenHeight - 12) / PANEL_SCALE));

        panelW = clamp(panelW, 240, maxW);
        panelH = clamp(panelH, 160, maxH);

        int maxScreenX = Math.max(0, (int) (screenWidth - panelW * PANEL_SCALE));
        int maxScreenY = Math.max(0, (int) (screenHeight - panelH * PANEL_SCALE));
        panelX = clamp(panelX, 0, maxScreenX);
        panelY = clamp(panelY, 0, maxScreenY);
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
        String title = customSpsEditable ? "Warning Text - Custom Special Weather Statement"
                : customMesoEditable ? "Warning Text - Watch Discussion" : "Warning Text";
        g.drawString(this.font, title, ox + 5, oy + (TITLE_H - fh(this.font)) / 2, WHITE, false);

        int cbX = ox + panelW - 13;
        int cbY = oy + 2;
        g.fill(cbX, cbY, cbX + 10, cbY + 10, 0xFFCC2020);
        g.drawString(this.font, "\u00D7", cbX + 2, cbY + 1, WHITE, false);

        int contentLeft = ox + CONTENT_X;
        int contentRight = ox + panelW - 10;

        if (customSpsEditable) {
            renderCustomSpsFields(g, ox, oy + TITLE_H + 3, panelW - 8);
        } else if (customMesoEditable) {
            drawInputField(g, 0, ox + 4, oy + TITLE_H + 3, panelW - 16, 13, "DISCUSSION... (required):", customMesoInput, true);
        }

        int contentTop = oy + TITLE_H + getCustomEditorHeight();
        int contentBottom = oy + panelH - 20;
        int wrapW = Math.max(40, (contentRight - contentLeft) - 4);

        g.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
        g.pose().pushMatrix();
        g.pose().translate(0, -scrollOffset);

        int ty = contentTop + 2;
        int lineH = fh(this.font);
        for (String rawLine : warningText.split("\n", -1)) {
            if (rawLine.isEmpty()) {
                ty += lineH;
                continue;
            }
            for (var wrapped : this.font.split(net.minecraft.network.chat.Component.literal(rawLine), wrapW)) {
                if (ty + lineH > contentTop + scrollOffset && ty < contentBottom + scrollOffset) {
                    g.drawString(this.font, wrapped, contentLeft + 2, ty, TEXT_NORMAL, false);
                }
                ty += lineH;
            }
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
    }

    private void renderCustomSpsFields(GuiGraphics g, int ox, int startY, int totalW) {
        int fieldW = totalW - 8;
        int fx = ox + 4;
        int y = startY;

        drawInputField(g, 0, fx, y, fieldW, 13, "STATEMENT:", customBodyInput, activeInputField == 0);
        y += 24;
        drawInputField(g, 1, fx, y, fieldW, 13, "HAZARD... (required):", customHazardInput, activeInputField == 1);
        y += 24;
        drawInputField(g, 2, fx, y, fieldW, 13, "SOURCE... (optional):", customSourceInput, activeInputField == 2);
        y += 24;
        drawInputField(g, 3, fx, y, fieldW, 13, "IMPACT... (required):", customImpactInput, activeInputField == 3);
        y += 24;

        g.fill(ox + 2, y + 1, ox + panelW - 2, y + 2, PANEL_SEP);
    }

    private void drawInputField(GuiGraphics g, int fieldIdx, int x, int y, int w, int boxH, String label, String value, boolean focused) {
        g.drawString(this.font, label, x, y, PANEL_TITLE, false);
        int bx = x;
        int by = y + fh(this.font) + 1;
        int bdr = focused ? 0xFF1A538B : PANEL_BDR;
        g.fill(bx, by, bx + w, by + boxH, bdr);
        g.fill(bx + 1, by + 1, bx + w - 1, by + boxH - 1, WHITE);

        int innerLeft = bx + 3;
        int innerRight = bx + w - 3;
        int maxTextW = Math.max(10, innerRight - innerLeft);
        int textY = by + (boxH - fh(this.font)) / 2;

        int len = value.length();
        int cur = focused ? clamp(cursorPos, 0, len) : len;
        int anchor = focused ? clamp(selectionAnchor, 0, len) : cur;
        int selStart = Math.min(cur, anchor);
        int selEnd = Math.max(cur, anchor);

        int scrollX = fieldScrollX[fieldIdx];
        int totalTextW = this.font.width(value);
        int cursorPixelX = this.font.width(value.substring(0, cur));

        if (cursorPixelX - scrollX > maxTextW - 2) {
            scrollX = cursorPixelX - maxTextW + 2;
        } else if (cursorPixelX - scrollX < 0) {
            scrollX = cursorPixelX;
        }
        if (totalTextW <= maxTextW) {
            scrollX = 0;
        } else {
            scrollX = clamp(scrollX, 0, Math.max(0, totalTextW - maxTextW + 4));
        }
        fieldScrollX[fieldIdx] = scrollX;

        g.enableScissor(bx + 1, by + 1, bx + w - 1, by + boxH - 1);

        int drawStartX = innerLeft - scrollX;

        if (focused && selStart != selEnd) {
            String beforeSel = value.substring(0, selStart);
            String selected = value.substring(selStart, selEnd);
            String afterSel = value.substring(selEnd);

            int selX1 = drawStartX + this.font.width(beforeSel);
            int selX2 = selX1 + this.font.width(selected);

            g.fill(selX1, by + 2, selX2, by + boxH - 2, SELECTION_BG);
            g.drawString(this.font, beforeSel, drawStartX, textY, TEXT_NORMAL, false);
            g.drawString(this.font, selected, selX1, textY, WHITE, false);
            g.drawString(this.font, afterSel, selX2, textY, TEXT_NORMAL, false);
        } else {
            g.drawString(this.font, value, drawStartX, textY, TEXT_NORMAL, false);
        }

        if (focused && (System.currentTimeMillis() / 500L) % 2 == 0) {
            int caretX = drawStartX + cursorPixelX;
            g.fill(caretX, by + 2, caretX + 1, by + boxH - 2, TEXT_NORMAL);
        }

        g.disableScissor();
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

    private int getInputFieldWidth() {
        return (panelW - 8) - 8;
    }

    private int getCharIndexAtPanelX(int fieldIdx, double panelLX) {
        String val = getFieldValue(fieldIdx);
        int boxLeft = 4;
        int innerLeft = boxLeft + 3;
        double relX = (panelLX - innerLeft) + fieldScrollX[fieldIdx];
        if (relX <= 0) return 0;

        for (int i = 0; i < val.length(); i++) {
            int wBefore = this.font.width(val.substring(0, i));
            int charW = this.font.width(val.substring(i, i + 1));
            if (relX < wBefore + (charW / 2.0)) {
                return i;
            }
        }
        return val.length();
    }

    private void focusField(int fieldIdx, int newCursorPos, boolean keepAnchor) {
        this.activeInputField = fieldIdx;
        int len = getFieldValue(fieldIdx).length();
        this.cursorPos = clamp(newCursorPos, 0, len);
        if (!keepAnchor) {
            this.selectionAnchor = this.cursorPos;
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double panelLX = (mouseX - panelX) / PANEL_SCALE;
        double panelLY = (mouseY - panelY) / PANEL_SCALE;

        if (showingConfirmation) {
            double confirmLX = (mouseX / PANEL_SCALE) - confirmPanelX;
            double confirmLY = (mouseY / PANEL_SCALE) - confirmPanelY;

            if (confirmLX >= 0 && confirmLX < confirmPanelW && confirmLY >= 0 && confirmLY < confirmPanelH) {
                int btnY = confirmPanelH - 20;
                int btnW = 60;
                int btnH = 12;
                int btnSpacing = 10;
                int totalBtnW = (btnW * 2) + btnSpacing;
                int startX = (confirmPanelW - totalBtnW) / 2;

                if (confirmLX >= startX && confirmLX < startX + btnW && confirmLY >= btnY && confirmLY < btnY + btnH) {
                    issueWarning();
                    return true;
                }
                if (confirmLX >= startX + btnW + btnSpacing && confirmLX < startX + btnW + btnSpacing + btnW &&
                        confirmLY >= btnY && confirmLY < btnY + btnH) {
                    showingConfirmation = false;
                    return true;
                }
                return true;
            }
        }

        if (panelLX < 0 || panelLX >= panelW || panelLY < 0 || panelLY >= panelH) {
            return false;
        }

        if (panelLX >= panelW - 13 && panelLX < panelW - 3 && panelLY >= 2 && panelLY < 12) {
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

        if ((customSpsEditable || customMesoEditable) && panelLY >= TITLE_H + 3 && panelLY < TITLE_H + getCustomEditorHeight()) {
            double relY = panelLY - (TITLE_H + 3);
            int idx = (int)(relY / 24.0);
            if (idx >= 0 && idx <= (customMesoEditable ? 0 : 3) && button == 0) {
                int clickedIdx = getCharIndexAtPanelX(idx, panelLX);
                focusField(idx, clickedIdx, false);
                selectingText = true;
                return true;
            }
        }

        if (panelLX >= 3 && panelLX < 3 + this.font.width("Copy Text") + 8 &&
                panelLY >= panelH - 16 && panelLY < panelH - 4) {
            copyToClipboard();
            return true;
        }

        if (panelLX >= panelW - this.font.width("Issue") - 12 && panelLX < panelW - 4 &&
                panelLY >= panelH - 16 && panelLY < panelH - 4) {
            showConfirmationDialog();
            return true;
        }

        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!open || !(customSpsEditable || customMesoEditable) || showingConfirmation) return false;

        boolean ctrl = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        String curVal = getActiveFieldValue();
        int len = curVal.length();
        cursorPos = clamp(cursorPos, 0, len);
        selectionAnchor = clamp(selectionAnchor, 0, len);

        if (keyCode == GLFW.GLFW_KEY_TAB && customSpsEditable) {
            int nextField = shift ? (activeInputField + 3) % 4 : (activeInputField + 1) % 4;
            focusField(nextField, getFieldValue(nextField).length(), false);
            selectionAnchor = 0;
            return true;
        }

        /**
         * Ctrl + A
         */
        if (ctrl && keyCode == GLFW.GLFW_KEY_A) {
            selectionAnchor = 0;
            cursorPos = len;
            return true;
        }

        /**
         * Ctrl + C
         */
        if (ctrl && keyCode == GLFW.GLFW_KEY_C) {
            if (cursorPos != selectionAnchor) {
                int s = Math.min(cursorPos, selectionAnchor);
                int e = Math.max(cursorPos, selectionAnchor);
                setClipboardText(curVal.substring(s, e));
            }
            return true;
        }

        /**
         * Ctrl + X
         */
        if (ctrl && keyCode == GLFW.GLFW_KEY_X) {
            if (cursorPos != selectionAnchor) {
                int s = Math.min(cursorPos, selectionAnchor);
                int e = Math.max(cursorPos, selectionAnchor);
                setClipboardText(curVal.substring(s, e));
                replaceSelection("");
            }
            return true;
        }

        /**
         * Ctrl + V
         */
        if (ctrl && keyCode == GLFW.GLFW_KEY_V) {
            String clip = getClipboardText();
            if (clip != null && !clip.isEmpty()) {
                String sanitized = clip.replace("\r", "").replace("\n", " ");
                replaceSelection(sanitized);
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_LEFT) {
            if (!shift && cursorPos != selectionAnchor) {
                cursorPos = Math.min(cursorPos, selectionAnchor);
                selectionAnchor = cursorPos;
            } else {
                cursorPos = Math.max(0, cursorPos - 1);
                if (!shift) selectionAnchor = cursorPos;
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            if (!shift && cursorPos != selectionAnchor) {
                cursorPos = Math.max(cursorPos, selectionAnchor);
                selectionAnchor = cursorPos;
            } else {
                cursorPos = Math.min(len, cursorPos + 1);
                if (!shift) selectionAnchor = cursorPos;
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_HOME) {
            cursorPos = 0;
            if (!shift) selectionAnchor = cursorPos;
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_END) {
            cursorPos = len;
            if (!shift) selectionAnchor = cursorPos;
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (cursorPos != selectionAnchor) {
                replaceSelection("");
            } else if (cursorPos > 0) {
                String updated = curVal.substring(0, cursorPos - 1) + curVal.substring(cursorPos);
                cursorPos--;
                selectionAnchor = cursorPos;
                setActiveFieldValue(updated);
                rebuildCustomSpsText();
            }
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_DELETE) {
            if (cursorPos != selectionAnchor) {
                replaceSelection("");
            } else if (cursorPos < len) {
                String updated = curVal.substring(0, cursorPos) + curVal.substring(cursorPos + 1);
                selectionAnchor = cursorPos;
                setActiveFieldValue(updated);
                rebuildCustomSpsText();
            }
            return true;
        }

        return false;
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (!open || !(customSpsEditable || customMesoEditable) || showingConfirmation) return false;
        if (codePoint >= 32 && codePoint != 127) {
            replaceSelection(String.valueOf(codePoint));
            return true;
        }
        return false;
    }

    private void replaceSelection(String replacement) {
        String curVal = getActiveFieldValue();
        int len = curVal.length();
        int s = Math.min(clamp(cursorPos, 0, len), clamp(selectionAnchor, 0, len));
        int e = Math.max(clamp(cursorPos, 0, len), clamp(selectionAnchor, 0, len));

        String updated = curVal.substring(0, s) + replacement + curVal.substring(e);
        setActiveFieldValue(updated);
        cursorPos = s + replacement.length();
        selectionAnchor = cursorPos;
        rebuildCustomSpsText();
    }

    private String getFieldValue(int fieldIdx) {
        return switch (fieldIdx) {
            case 0 -> customMesoEditable ? customMesoInput : customBodyInput;
            case 1 -> customHazardInput;
            case 2 -> customSourceInput;
            case 3 -> customImpactInput;
            default -> "";
        };
    }

    private String getActiveFieldValue() {
        return getFieldValue(activeInputField);
    }

    private void setActiveFieldValue(String val) {
        switch (activeInputField) {
            case 0 -> {
                if (customMesoEditable) customMesoInput = val;
                else customBodyInput = val;
            }
            case 1 -> customHazardInput = val;
            case 2 -> customSourceInput = val;
            case 3 -> customImpactInput = val;
        }
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (selectingText && (customSpsEditable || customMesoEditable) && button == 0) {
            double panelLX = (mouseX - panelX) / PANEL_SCALE;
            int idx = getCharIndexAtPanelX(activeInputField, panelLX);
            cursorPos = idx;
            return true;
        }

        if (resizingPanel) {
            double panelLX = (mouseX - panelX) / PANEL_SCALE;
            double panelLY = (mouseY - panelY) / PANEL_SCALE;
            clampPanelBounds();

            if (resizeMode == 1 || resizeMode == 3) {
                panelW = (int) Math.max(300, panelLX);
            }
            if (resizeMode == 2 || resizeMode == 3) {
                panelH = (int) Math.max(240, panelLY);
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
        double panelLX = (mouseX - panelX) / PANEL_SCALE;
        double panelLY = (mouseY - panelY) / PANEL_SCALE;

        int contentLeft = CONTENT_X;
        int contentRight = panelW - 10;
        int contentTop = TITLE_H + getCustomEditorHeight();
        int contentBottom = panelH - 20;

        if (panelLX < contentLeft || panelLX > contentRight || panelLY < contentTop || panelLY > contentBottom) {
            return false;
        }

        int wrapW = Math.max(40, (contentRight - contentLeft) - 4);
        int wrappedLines = 0;
        for (String rawLine : warningText.split("\n", -1)) {
            if (rawLine.isEmpty()) {
                wrappedLines++;
            } else {
                wrappedLines += this.font.split(net.minecraft.network.chat.Component.literal(rawLine), wrapW).size();
            }
        }

        int viewH = contentBottom - contentTop;
        int totalTextH = wrappedLines * this.font.lineHeight + 4;
        int maxScroll = Math.max(0, totalTextH - viewH);

        scrollOffset -= (int) (scrollY * 15);
        scrollOffset = clamp(scrollOffset, 0, maxScroll);
        return true;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingPanel = false;
        resizingPanel = false;
        selectingText = false;
        return false;
    }

    public boolean isOpen() {
        return open;
    }

    public void close() {
        this.open = false;
    }

    private void copyToClipboard() {
        setClipboardText(warningText);
    }

    private void setClipboardText(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.keyboardHandler != null) {
            mc.keyboardHandler.setClipboard(text);
        }
    }

    private String getClipboardText() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.keyboardHandler != null) {
            return mc.keyboardHandler.getClipboard();
        }
        return "";
    }

    private static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }

    private void showConfirmationDialog() {
        showingConfirmation = true;
        confirmPanelW = 400;
        confirmPanelH = 200;

        confirmPanelX = (int) (((screenWidth / PANEL_SCALE) - confirmPanelW) / 2);
        confirmPanelY = (int) (((screenHeight / PANEL_SCALE) - confirmPanelH) / 2);
    }

    private void renderConfirmationDialog(GuiGraphics g) {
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
        WarnGen wg = generator.getWarnGen();
        if (!wg.isSpcWatchMode()) {
            int requiredLevel = (wg.getActiveWfoProduct() == 2 && wg.selectedSpsMode == 1)
                    ? com.cave.acp.BroadcasterAwipsData.WFO_LEVEL_CUSTOM_SPS
                    : com.cave.acp.BroadcasterAwipsData.WFO_LEVEL_WARN;
            if (!com.cave.acp.BroadcasterAwipsClientNetwork.hasWfoLevel(requiredLevel)) {
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && mc.player != null) {
                    mc.player.displayClientMessage(
                            net.minecraft.network.chat.Component.literal(
                                    "§c[AWIPS] You need WFO Level " + requiredLevel + " permission to issue this product."
                            ),
                            false
                    );
                }
                showingConfirmation = false;
                return;
            }
        }

        if (customMesoEditable && customMesoInput.isBlank()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null) {
                mc.player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§c[AWIPS] Type your discussion before issuing."),
                        false
                );
            }
            showingConfirmation = false;
            return;
        }

        boolean success = issuanceHelper.issueWarning(warningText);
        if (success) {
            showingConfirmation = false;
            this.open = false;
            generator.getWarnGen().resetAndClose();
        }
    }

    public void setOpen(boolean open) {
        this.open = open;
    }
}