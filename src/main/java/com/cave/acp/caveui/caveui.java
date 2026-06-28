package com.cave.acp.caveui;

// change removed WarnGenBtn import
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class caveui extends Screen {

    // change new state for menu tracking
    private int openMenu = -1;

    // change added menu labels
    private static final String[] MENU_LABELS = {
            "CAVE", "File", "View", "Options", "Tools", "Models", "Radar", "Maps"
    };

    // change added scaling constants
    private static final float MENU_SCALE    = 0.6f;
    private static final float TOOLBAR_SCALE = 0.8f;

    // change added color constants
    private static final int BAR_BG        = 0xFFECECEC;
    private static final int HOVER_GRAY    = 0xFFCDCDCD;
    private static final int HOVER_BLUE    = 0xFFB8D4F0;
    private static final int HOVER_TXT     = 0xFF000000;
    private static final int TEXT_NORMAL   = 0xFF000000;
    private static final int TEXT_GRAY     = 0xFF888888;
    private static final int BAR_BORDER    = 0xFF999999;

    // change added layout constants
    private static final int MENU_PADDING   = 4;
    private static final int DROPDOWN_ITEMS = 10;

    // change added WarnGen button screen bounds
    private int wgScreenX, wgScreenY, wgScreenW, wgScreenH;

    public caveui() {
        super(Component.literal("Cave UI"));
    }

    // change added helper methods for menu/toolbar sizing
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
    private int dropW()       { return (int)(this.width * 0.12f / MENU_SCALE); }

    private int toolbarH()       { return this.font.lineHeight + 8; }
    private int toolbarHScreen() { return (int)(toolbarH() * TOOLBAR_SCALE); }

    // change added coordinate scaling helpers
    private double toMenuSX(double sx)    { return sx / MENU_SCALE; }
    private double toMenuSY(double sy)    { return sy / MENU_SCALE; }
    private double toToolbarSX(double sx) { return sx / TOOLBAR_SCALE; }
    private double toToolbarSY(double sy) { return sy / TOOLBAR_SCALE; }

    @Override
    protected void init() {
        super.init();
        // change removed WarnGenBtn widget creation
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // change replaced background + text with full custom UI rendering
        graphics.fill(0, 0, this.width, this.height, 0xFF000000);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderMenuBar(graphics, mouseX, mouseY);
        renderToolbar(graphics, mouseX, mouseY);
    }

    // change added full menu bar rendering system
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

            if (isOpen) {
                int dw = dropW(), dih = dropItemH();
                int dy = bh, dh = DROPDOWN_ITEMS * dih + 4;

                g.fill(lx + 2, dy + 2, lx + dw + 2, dy + dh + 2, 0x88000000);
                g.fill(lx, dy, lx + dw, dy + dh, BAR_BG);

                for (int j = 0; j < DROPDOWN_ITEMS; j++) {
                    int iy = dy + 2 + j * dih;
                    boolean ih = mx >= lx && mx < lx + dw && my >= iy && my < iy + dih;
                    if (ih) g.fill(lx + 1, iy, lx + dw - 1, iy + dih, HOVER_GRAY);
                    g.drawString(this.font, "----------", lx + 4, iy + 1, TEXT_NORMAL, false);
                }
            }
        }

        g.pose().popPose();
    }

    // change added toolbar rendering system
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

        int tx = 4;

        // change new toolbar buttons + layout system
        tx = drawToolbarBtn(g, "WORLD \u25BE", tx, tbY, th, ty, mx, my);

        // change WarnGen drawing logic (replaces old button widget)
        int wgW = this.font.width("WarnGen") + 8;
        int wgH = th - 4;
        int wgY = tbY + 2;

        g.fill(tx, wgY, tx + wgW, wgY + wgH, 0xFFFFFF00);
        g.drawString(this.font, "WarnGen", tx + 4, wgY + (wgH - this.font.lineHeight) / 2, 0xFF000000, false);

        // change store clickable bounds
        wgScreenX = (int)(tx * TOOLBAR_SCALE);
        wgScreenY = (int)(wgY * TOOLBAR_SCALE);
        wgScreenW = (int)(wgW * TOOLBAR_SCALE);
        wgScreenH = (int)(wgH * TOOLBAR_SCALE);

        g.pose().popPose();
    }

    // change helper method for toolbar buttons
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

    // change added menu hover logic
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

    // change replaced click handler to support menus + WarnGen hitbox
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

        // change WarnGen click handling
        if (mouseX >= wgScreenX && mouseX < wgScreenX + wgScreenW
                && mouseY >= wgScreenY && mouseY < wgScreenY + wgScreenH) {
            System.out.println("WarnGen clicked");
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}