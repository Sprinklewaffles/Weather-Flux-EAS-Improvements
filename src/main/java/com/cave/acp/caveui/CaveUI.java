package com.cave.acp.caveui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import com.weatherflux.client.radar.RadarMode;
import com.weatherflux.config.WeatherConfig;

public class CaveUI extends Screen {
    // Static for WarnGen to access during scroll
    public static double lastMouseX = 0;
    public static double lastMouseY = 0;

    private RadarMode radarMode = RadarMode.REFLECTIVITY;
    private boolean radarWarnings = true;
    private final CaveRadarRenderer radarRenderer = new CaveRadarRenderer();

    private static final float MENU_SCALE    = 0.6f;
    private static final float TOOLBAR_SCALE = 0.8f;

    private static final int BAR_BG      = 0xFFECECEC;
    private static final int HOVER_GRAY  = 0xFFCDCDCD;
    private static final int HOVER_BLUE  = 0xFFB8D4F0;
    private static final int HOVER_TXT   = 0xFF000000;
    private static final int TEXT_NORMAL = 0xFF000000;
    private static final int TEXT_GRAY   = 0xFF888888;
    private static final int BAR_BORDER  = 0xFF999999;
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
            { "Reflectivity", "Velocity", "Wind Speed", "Cloud Coverage" },
            { "Political", "County", "States", "Highways", "Cities", "Rivers", "Topography" }
    };

    private int openMenu = -1;
    private final WarnGen warnGen = new WarnGen();

    private double mapZoom   = 1.0;
    private double mapPanX = 0;
    private double mapPanY = 0;

    public CaveUI() {
        super(Component.literal("Cave UI"));
    }

    private int menuBarH()       { return this.font.lineHeight + 4; }
    private int menuBarHScreen() { return (int)(menuBarH() * MENU_SCALE); }
    private int toolbarH()       { return this.font.lineHeight + 8; }
    private int toolbarHScreen() { return (int)(toolbarH() * TOOLBAR_SCALE); }
    private int mapAreaY()       { return menuBarHScreen() + toolbarHScreen(); }
    private int fh()             { return this.font.lineHeight; }

    // Convert screen → world coords (workspace only)
    private double toWorldX(double sx) {
        // world panning + zoom around radar center
        return (sx - this.width / 2.0) / mapZoom + mapPanX;
    }
    private double toWorldY(double sy) {
        double syWorkspace = sy - mapAreaY();
        return (syWorkspace - (this.height - mapAreaY()) / 2.0) / mapZoom + mapPanY;
    }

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

    @Override
    protected void init() {
        super.init();
        warnGen.init(this.width, this.height, mapAreaY());
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        super.render(g, mouseX, mouseY, partialTick);
        renderMenuBar(g, mouseX, mouseY);
        renderToolbar(g, mouseX, mouseY);
        renderDropdown(g, mouseX, mouseY);

        int mapY = mapAreaY();
        int mapH = this.height - mapY;
        int mapW = this.width;

        // Clip radar + overlays to workspace (hard clip)
        g.enableScissor(0, mapY, mapW, this.height);

        // Workspace origin at top of radar area; radar is the workspace
        g.pose().pushPose();

        // Radar zoom handled inside renderer via world mapping
        radarRenderer.setZoom((float)mapZoom);
        radarRenderer.setPan(mapPanX, mapPanY);
        radarRenderer.render(g, 0, mapY, mapW, mapH, radarMode, radarWarnings);

        // 1. Get the player's world position so WarnGen stays anchored to the radar
        double px = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getX() : 0.0;
        double pz = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getZ() : 0.0;

// 2. Calculate the exact true scale used by the radar renderer
        float exactRadY = mapH / 2.0f;
        int worldRange = Math.round(WeatherConfig.radarDefaultRange() * (float)mapZoom);
        double trueRadarScale = exactRadY / (double) worldRange;

// 3. Pass the combined pan (player pos + map pan) and true scale to WarnGen
        warnGen.setRadarTransform(px + mapPanX, pz + mapPanY, trueRadarScale, mapW, mapH, mapY);

        // WarnGen overlays in same radar/world space
        warnGen.renderMapElements(g, this.font);

        g.pose().popPose();
        g.disableScissor();

        // UI elements: fixed screen space
        warnGen.renderUIElements(g, this.font, mouseX, mouseY, this.width, this.height);
    }

    private void renderMenuBar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toMenuSX(mouseX), my = toMenuSY(mouseY);
        int bh = menuBarH(), sw = (int)(this.width / MENU_SCALE) + 1;

        g.pose().pushPose();
        g.pose().scale(MENU_SCALE, MENU_SCALE, 1f);
        g.fill(0, 0, sw, bh, BAR_BG);
        g.fill(0, bh-1, sw, bh, BAR_BORDER);
        for (int i = 0; i < MENU_LABELS.length; i++) {
            int lx = menuX(i), lw = menuW(i);
            boolean isOpen  = openMenu == i;
            boolean hovered = my >= 0 && my < bh && mx >= lx && mx < lx + lw;
            if (isOpen || hovered) g.fill(lx, 0, lx+lw, bh, HOVER_GRAY);
            g.drawString(this.font, MENU_LABELS[i], lx+MENU_PADDING, 2, TEXT_NORMAL, false);
        }
        g.pose().popPose();
    }

    private void renderDropdown(GuiGraphics g, int mouseX, int mouseY) {
        if (openMenu < 0) return;
        double mx = toMenuSX(mouseX), my = toMenuSY(mouseY);
        int bh = menuBarH();

        g.pose().pushPose();
        g.pose().scale(MENU_SCALE, MENU_SCALE, 1f);
        int lx = menuX(openMenu), dw = dropW(openMenu), dih = dropItemH();
        int dy = bh, dh = MENU_ITEMS[openMenu].length * dih + 4;

        g.fill(lx+2,dy+2,lx+dw+2,dy+dh+2,0x88000000);
        g.fill(lx,dy,lx+dw,dy+dh,BAR_BG);
        g.fill(lx,dy,lx+dw,dy+1,BAR_BORDER); g.fill(lx,dy,lx+1,dy+dh,BAR_BORDER);
        g.fill(lx+dw-1,dy,lx+dw,dy+dh,BAR_BORDER); g.fill(lx,dy+dh-1,lx+dw,dy+dh,BAR_BORDER);

        for (int j = 0; j < MENU_ITEMS[openMenu].length; j++) {
            String item = MENU_ITEMS[openMenu][j];
            int iy = dy + 2 + j * dih;
            if (item.equals("-")) { g.fill(lx+4,iy+dih/2,lx+dw-4,iy+dih/2+1,BAR_BORDER); continue; }
            boolean hov = mx>=lx && mx<lx+dw && my>=iy && my<iy+dih;
            if (hov) g.fill(lx+1,iy,lx+dw-1,iy+dih,HOVER_BLUE);
            g.drawString(this.font, item, lx+6, iy+1, TEXT_NORMAL, false);
        }
        g.pose().popPose();
    }

    private void renderToolbar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toToolbarSX(mouseX), my = toToolbarSY(mouseY);
        int th  = toolbarH();
        int tbY = (int)(menuBarHScreen() / TOOLBAR_SCALE);
        int sw  = (int)(this.width / TOOLBAR_SCALE) + 1;
        int ty  = tbY + (th - fh()) / 2;

        g.pose().pushPose();
        g.pose().scale(TOOLBAR_SCALE, TOOLBAR_SCALE, 1f);
        g.fill(0, tbY, sw, tbY+th, BAR_BG);
        g.fill(0, tbY+th-1, sw, tbY+th, BAR_BORDER);

        int tx = 4;
        tx = drawToolbarBtn(g,"WORLD \u25BE",tx,tbY,th,ty,mx,my); tx+=4;
        divider(g,tx,tbY,th); tx+=6;
        g.drawString(this.font,"Log 1050-150",tx,ty,TEXT_GRAY,false);
        tx+=this.font.width("Log 1050-150")+8;
        divider(g,tx,tbY,th); tx+=6;
        tx=drawToolbarBtn(g,"Valid time seq \u25BE",tx,tbY,th,ty,mx,my); tx+=4;
        divider(g,tx,tbY,th); tx+=6;
        tx=drawToolbarBtn(g,"\u00B7 Clear",tx,tbY,th,ty,mx,my); tx+=6;

        int[] btnTx = new int[4];
        String[] navLabels = { "\u25C0\u25C0", "\u25C0", "\u25B6", "\u25B6\u25B6" };
        int[] btnW = new int[4];
        for (int i = 0; i < 4; i++) {
            btnTx[i] = tx;
            btnW[i]  = this.font.width(navLabels[i]) + 4;
            tx = drawToolbarBtn(g, navLabels[i], tx, tbY, th, ty, mx, my);
            tx += 2;
        }
        tx += 4;
        divider(g,tx,tbY,th); tx+=6;

        warnGen.setFrameNavBounds(
                (int)(btnTx[0]*TOOLBAR_SCALE),(int)((tbY+2)*TOOLBAR_SCALE),(int)(btnW[0]*TOOLBAR_SCALE),(int)((th-4)*TOOLBAR_SCALE),
                (int)(btnTx[1]*TOOLBAR_SCALE),(int)((tbY+2)*TOOLBAR_SCALE),(int)(btnW[1]*TOOLBAR_SCALE),(int)((th-4)*TOOLBAR_SCALE),
                (int)(btnTx[2]*TOOLBAR_SCALE),(int)((tbY+2)*TOOLBAR_SCALE),(int)(btnW[2]*TOOLBAR_SCALE),(int)((th-4)*TOOLBAR_SCALE),
                (int)(btnTx[3]*TOOLBAR_SCALE),(int)((tbY+2)*TOOLBAR_SCALE),(int)(btnW[3]*TOOLBAR_SCALE),(int)((th-4)*TOOLBAR_SCALE)
        );

        String framesLabel = "Frames: " + warnGen.getCurrentFrame() + "/" + warnGen.getTotalFrames();
        tx = drawToolbarBtn(g, framesLabel, tx, tbY, th, ty, mx, my); tx+=8;
        tx = drawToolbarBtn(g,"Mag: " + String.format("%.1f", mapZoom),tx,tbY,th,ty,mx,my); tx+=8;
        divider(g,tx,tbY,th); tx+=6;

        tx = warnGen.renderToolbarButton(g,this.font,tx,tbY,th,mx,my,TOOLBAR_SCALE);
        divider(g,tx,tbY,th); tx+=6;
        tx = drawToolbarBtn(g,"\u226B Nsharp",tx,tbY,th,ty,mx,my); tx+=6;
        divider(g,tx,tbY,th); tx+=6;
        drawToolbarBtn(g,"+ Browser",tx,tbY,th,ty,mx,my);

        g.pose().popPose();
    }

    private int drawToolbarBtn(GuiGraphics g, String label, int x, int tbY, int th, int ty, double mx, double my) {
        int w = this.font.width(label) + 4;
        if (mx>=x && mx<x+w && my>=tbY && my<tbY+th) g.fill(x,tbY+1,x+w,tbY+th-1,HOVER_BLUE);
        g.drawString(this.font, label, x+2, ty, HOVER_TXT, false);
        return x + w;
    }

    private void divider(GuiGraphics g, int tx, int tbY, int th) {
        g.fill(tx, tbY+2, tx+1, tbY+th-2, BAR_BORDER);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (openMenu >= 0 && toMenuSY(mouseY) < menuBarH()) {
            double mx = toMenuSX(mouseX);
            for (int i = 0; i < MENU_LABELS.length; i++)
                if (mx>=menuX(i) && mx<menuX(i)+menuW(i)) { openMenu=i; return; }
        }
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double worldX = warnGen.screenToWorldX(mouseX);
        double worldY = warnGen.screenToWorldY(mouseY);

        // WarnGen interactive elements (dot, polygon, vertices) have priority over panning
        if (warnGen.mouseClicked(this.font, mouseX, mouseY, worldX, worldY, button, this.width, this.height))
            return true;

        double mmx = toMenuSX(mouseX), mmy = toMenuSY(mouseY);
        int bh = menuBarH();

        if (mmy < bh) {
            for (int i = 0; i < MENU_LABELS.length; i++) {
                if (mmx>=menuX(i) && mmx<menuX(i)+menuW(i)) {
                    openMenu = openMenu==i ? -1 : i; return true;
                }
            }
        }

        if (openMenu >= 0) {
            int lx=menuX(openMenu), dw=dropW(openMenu), dih=dropItemH();
            int dy=bh, dh=MENU_ITEMS[openMenu].length*dih+4;
            if (mmx>=lx && mmx<lx+dw && mmy>=dy && mmy<dy+dh) {
                int index=(int)((mmy-dy-2)/dih);
                if (index>=0 && index<MENU_ITEMS[openMenu].length) {
                    String item=MENU_ITEMS[openMenu][index];
                    if (!item.equals("-")) handleMenuItem(item);
                }
                openMenu=-1; return true;
            }
            openMenu=-1; return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void handleMenuItem(String item) {
        assert minecraft != null;

        if (openMenu==0) {
            if (item.equals("Exit"))       { minecraft.setScreen(new ConfirmExitScreen(this)); return; }
            if (item.equals("About CAVE")) { minecraft.setScreen(new AboutScreen(this));       return; }
        }

        if (openMenu == 6) { // Radar menu
            switch (item) {
                case "Reflectivity" -> radarMode = RadarMode.REFLECTIVITY;
                case "Velocity"     -> radarMode = RadarMode.VELOCITY;
                case "Wind Speed"   -> radarMode = RadarMode.WIND_SPEED;
                case "Cloud Coverage" -> radarMode = RadarMode.CLOUD_COVERAGE;
            }
            return;
        }

        if (openMenu==4 && item.equals("WarnGen")) {
            warnGen.toggleOpen();
            return;
        }

        if (openMenu==1) {
            minecraft.setScreen(item.equals("Exit") ? new ConfirmExitScreen(this) : new ComingSoonScreen(this));
            return;
        }

        minecraft.setScreen(new ComingSoonScreen(this));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        double worldX = warnGen.screenToWorldX(mouseX);
        double worldY = warnGen.screenToWorldY(mouseY);

        // Panel drag uses screen coords
        if (warnGen.mouseDraggedPanel(mouseX, mouseY, this.width, this.height)) return true;

        // Map element drag uses world coords (conditionally return if WarnGen handles it)
        if (warnGen.mouseDragged(this.font, mouseX, mouseY, this.width, this.height)) {
            return true;
        }

        // If WarnGen didn't consume the drag, pan the map!
        int mapY = mapAreaY();
        if (mouseY >= mapY) {
            int mapH = this.height - mapY;
            float exactRadY = mapH / 2.0f;
            int worldRange = Math.round(WeatherConfig.radarDefaultRange() * (float)mapZoom);
            double trueRadarScale = exactRadY / (double) worldRange;

            // Move the pan state (subtracting because moving mouse right pulls view left)
            mapPanX -= deltaX / trueRadarScale;
            mapPanY -= deltaY / trueRadarScale;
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // Zoom around cursor within radar workspace
        int mapY = mapAreaY();
        int mapH = this.height - mapY;
        int mapW = this.width;

        if (mouseY < mapY || mouseY > this.height) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        // WarnGen panel scroll has priority (only if mouse is over panel)
        if (warnGen.mouseScrolled(scrollY)) return true;

        // Try flipped: scroll up (positive) = zoom OUT, scroll down (negative) = zoom IN
        double factor = scrollY > 0 ? (1.0 / 1.4) : 1.4;

        double cx = mapW / 2.0;
        double cy = mapH / 2.0;
        double sx = mouseX;
        double sy = mouseY - mapY;

        // Current world coords under cursor
        double wx = (sx - cx) / mapZoom;
        double wy = (sy - cy) / mapZoom;

        mapZoom = Math.clamp(mapZoom * factor, 0.1, 10.0);

        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 263) { warnGen.prevFrame(); return true; }
        if (keyCode == 262) { warnGen.nextFrame(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}