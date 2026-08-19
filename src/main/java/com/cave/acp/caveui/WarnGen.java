package com.cave.acp.caveui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;

public class WarnGen {

    private static final float  PANEL_SCALE   = 0.75f;
    private static final int    TEXT_NORMAL   = 0xFF000000;
    private static final int    TEXT_GRAY     = 0xFF888888;
    private static final int    PANEL_BG      = 0xFFF0F0F0;
    private static final int    PANEL_TITLE   = 0xFF1A538B;
    private static final int    PANEL_SEP     = 0xFFCCCCCC;
    private static final int    PANEL_BDR     = 0xFF999999;
    private static final int    LIST_SEL      = 0xFF3B78D4;
    private static final int    WHITE         = 0xFFFFFFFF;

    private static final int    PANEL_W   = 400;
    private static final int    PANEL_H   = 500;
    private static final int    TITLE_H   = 14;
    private static final int    CONTENT_X = 4;
    private static final int    SECTION_INDENT = 12;

    private static final double FRAME_INTERVAL_SECONDS = 30.0;
    private static final double POLY_HALF_W_START      = 150.0;
    private static final double POLY_HALF_W_END        = 225.0;
    private static final int    MAX_POLY_VERTS         = 32;
    private static final int    DOT_SPACING            = 8;
    private static final int    VERTEX_HIT_RADIUS      = 6;
    private static final int    LINE_HIT_RADIUS        = 4;

    private int currentFrame = 12;
    private int totalFrames  = 12;

    private boolean open          = false;
    private int     panelX        = 10;
    private int     panelY        = 50;
    private boolean draggingPanel = false;
    private int     dragOffX, dragOffY;
    private int     scrollOffset  = 0;
    private int     maxScroll     = 0;

    // Product type (0=Tornado, 1=Severe TS, 2=Special WS, 3=Flash Flood, 4=Other)
    private int selectedProduct = 1;
    private int selectedTrackType = 0;  // 0=Single Storm, 1=Line of Storms
    private int selectedEditMode = 2;   // 0=Box only, 1=Track only, 2=Box and Track
    private Set<Integer> selectedThreats = new HashSet<>();
    private boolean tornadoTag = false;
    private boolean severeHailObserved = false;
    private boolean severeWindObserved = false;
    private boolean additionalReports = false;
    private int selectedLocations = -1;
    private Set<Integer> selectedCTAs = new HashSet<>();
    private Set<Integer> selectedSpecialCTAs = new HashSet<>();
    private Set<Integer> selectedMiscCTAs = new HashSet<>();
    private boolean reportToLaw = false;

    // Dot/polygon tracking - ALWAYS IN WORLD COORDINATES
    private int     phase      = 0;
    private double  freeDotX, freeDotY;   // World coords
    private double  dotAX, dotAY;         // World coords
    private int     dotAFrame  = -1;
    private double  dotBX, dotBY;         // World coords
    private int     dotBFrame  = -1;
    private double  velX = 0, velY = 0;
    private double  dispVelX = 0, dispVelY = 0;
    private double  dispDotAX = 0, dispDotAY = 0;
    private int     dispDotAFrame = -1;
    private int     draggingDotIdx = -1;
    private int warningDurationMinutes = 1; // Used as the multiplier (1 to 5)
    private boolean durationDropdownOpen = false; // Tracks if the dropdown is expanded

    private boolean polyCreated     = false;
    private final double[] polyXs   = new double[MAX_POLY_VERTS];
    private final double[] polyYs   = new double[MAX_POLY_VERTS];
    private int     polyVertexCount = 0;
    private int     draggingVertex  = -1;
    private boolean warnedAreaVisible = true;

    private int tbBtnX, tbBtnY, tbBtnW, tbBtnH;
    private int btnFirstX, btnFirstY, btnFirstW, btnFirstH;
    private int btnPrevX,  btnPrevY,  btnPrevW,  btnPrevH;
    private int btnNextX,  btnNextY,  btnNextW,  btnNextH;
    private int btnLastX,  btnLastY,  btnLastW,  btnLastH;

    private int initW, initH, initTopOffset;

    // Radar transform (set each frame from CaveUI)
    private double radarPanX = 0, radarPanY = 0;
    private double radarZoom = 1.0;
    private int mapAreaY = 0, mapWidth = 0, mapHeight = 0;

    // Checkbox position tracking for click detection
    private java.util.Map<String, int[]> checkboxPositions = new java.util.HashMap<>();

    public void init(int screenWidth, int screenHeight, int topOffset) {
        initW = screenWidth; initH = screenHeight; initTopOffset = topOffset;
        freeDotX = 0;
        freeDotY = 0;
        panelY   = topOffset + 4;
        mapAreaY = topOffset;
    }

    public void setRadarTransform(double panX, double panY, double zoom, int mapW, int mapH, int mapY) {
        this.radarPanX = panX;
        this.radarPanY = panY;
        this.radarZoom = zoom;
        this.mapWidth = mapW;
        this.mapHeight = mapH;
        this.mapAreaY = mapY;
    }

    // Convert world coords to screen coords (applies pan/zoom)
    private double worldToScreenX(double wx) {
        return (mapWidth / 2.0) + (wx - radarPanX) * radarZoom;
    }

    private double worldToScreenY(double wy) {
        return mapAreaY + (mapHeight / 2.0) + (wy - radarPanY) * radarZoom;
    }

    public double screenToWorldX(double sx) {
        return radarPanX + (sx - mapWidth/2.0) / radarZoom;
    }

    public double screenToWorldY(double sy) {
        return radarPanY + ((sy - mapAreaY - mapHeight/2.0) / radarZoom);
    }

    public boolean hasStatus() { return phase > 0 || open; }
    public void toggleOpen()   { open = !open; }

    public int  getCurrentFrame() { return currentFrame; }
    public int  getTotalFrames()  { return totalFrames; }
    public void firstFrame()      { currentFrame = 1; }
    public void prevFrame()       { if (currentFrame > 1) currentFrame--; }
    public void nextFrame()       { if (currentFrame < totalFrames) currentFrame++; }
    public void lastFrame()       { currentFrame = totalFrames; }

    public void setFrameNavBounds(int fx, int fy, int fw, int fh, int px, int py, int pw, int ph,
                                  int nx, int ny, int nw, int nh, int lx, int ly, int lw, int lh) {
        btnFirstX=fx; btnFirstY=fy; btnFirstW=fw; btnFirstH=fh;
        btnPrevX=px;  btnPrevY=py;  btnPrevW=pw;  btnPrevH=ph;
        btnNextX=nx;  btnNextY=ny;  btnNextW=nw;  btnNextH=nh;
        btnLastX=lx;  btnLastY=ly;  btnLastW=lw;  btnLastH=lh;
    }

    public boolean mouseScrolled(double scrollY) {
        if (!open) return false;
        // Check if mouse is actually over panel (will be set during render)
        double mx = CaveUI.lastMouseX - panelX;
        double my = CaveUI.lastMouseY - panelY;
        if (mx < 0 || mx >= PANEL_W * PANEL_SCALE || my < 0 || my >= PANEL_H * PANEL_SCALE) {
            return false;  // Mouse not over panel, don't consume scroll
        }
        scrollOffset += (int)(scrollY * 15);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        return true;
    }

    private void resetState() {
        phase=0; dotAFrame=-1; dotBFrame=-1;
        velX=0; velY=0; dispVelX=0; dispVelY=0;
        dispDotAX=0; dispDotAY=0; dispDotAFrame=-1;
        polyCreated=false; polyVertexCount=0;
        draggingDotIdx=-1; draggingVertex=-1;
        freeDotX=0; freeDotY=0;
    }

    public void renderMapElements(GuiGraphics g, Font font) {
        if (open || phase >= 1) renderDot(g, font);
        if (phase == 2)         renderVector(g);
    }

    public void renderUIElements(GuiGraphics g, Font font, int mouseX, int mouseY, int sw, int sh) {
        CaveUI.lastMouseX = mouseX;
        CaveUI.lastMouseY = mouseY;
        if (open)        renderPanel(g, font, mouseX, mouseY, sw, sh);
        if (hasStatus()) renderBottomStatus(g, font, sw, sh);
    }

    private void renderDot(GuiGraphics g, Font font) {
        // World coords → screen coords (applies pan/zoom)
        double worldX = activeDotX();
        double worldY = activeDotY();
        double sx = worldToScreenX(worldX);
        double sy = worldToScreenY(worldY);

        int ix = (int)sx, iy = (int)sy;
        int r = 3;

        g.fill(ix-r, iy-r, ix+r, iy+r, WHITE);
        g.fill(ix-r, iy-r, ix-r+1, iy-r+1, 0); g.fill(ix+r-1, iy-r, ix+r, iy-r+1, 0);
        g.fill(ix-r, iy+r-1, ix-r+1, iy+r, 0); g.fill(ix+r-1, iy+r-1, ix+r, iy+r, 0);

        if (open) {
            int rr = 7;
            g.fill(ix-rr, iy-rr, ix+rr, iy-rr+1, WHITE); g.fill(ix-rr, iy+rr-1, ix+rr, iy+rr, WHITE);
            g.fill(ix-rr, iy-rr, ix-rr+1, iy+rr, WHITE); g.fill(ix+rr-1, iy-rr, ix+rr, iy+rr, WHITE);
        }

        if (phase < 2) {
            String lbl = phase == 0 ? "Drag me to storm" :
                    (currentFrame == dotAFrame ? "Drag me to storm again on another frame" : "Drag me to storm again");
            g.drawString(font, lbl, ix + 10, iy - fh(font)/2, WHITE, false);
        }
    }

    private void renderVector(GuiGraphics g) {
        if (dispVelX == 0 && dispVelY == 0) return;
        int framesUntilExpiry = warningDurationMinutes * 2;
        double dist = Math.sqrt(dispVelX*dispVelX + dispVelY*dispVelY);
        double nx = dispVelX/dist, ny = dispVelY/dist;
        double perpX = -ny, perpY = nx;
        int expFrame = dispDotAFrame + framesUntilExpiry;

        // Convert world coords to screen coords for vector line
        double sx1 = worldToScreenX(dpX(1));
        double sy1 = worldToScreenY(dpY(1));
        double sxExp = worldToScreenX(dpX(expFrame));
        double syExp = worldToScreenY(dpY(expFrame));
        drawLine(g, (int)sx1, (int)sy1, (int)sxExp, (int)syExp, WHITE);

        for (int f = 1; f <= expFrame; f++) {
            double hx = dpX(f), hy = dpY(f);
            if (Math.abs(hx) > 20000 || Math.abs(hy) > 20000) continue;
            double shx = worldToScreenX(hx);
            double shy = worldToScreenY(hy);
            drawLine(g, (int)(shx-perpX*5), (int)(shy-perpY*5), (int)(shx+perpX*5), (int)(shy+perpY*5), WHITE);
        }

        double stx = worldToScreenX(dpX(expFrame));
        double sty = worldToScreenY(dpY(expFrame));
        double bx = stx - nx*10, by2 = sty - ny*10;
        drawLine(g, (int)stx, (int)sty, (int)(bx+perpX*6), (int)(by2+perpY*6), WHITE);
        drawLine(g, (int)stx, (int)sty, (int)(bx-perpX*6), (int)(by2-perpY*6), WHITE);
        drawLine(g, (int)(bx+perpX*6), (int)(by2+perpY*6), (int)(bx-perpX*6), (int)(by2-perpY*6), WHITE);

        if (polyCreated) {
            if (warnedAreaVisible) renderPolygonDots(g);
            for (int i=0; i<polyVertexCount; i++) {
                int next=(i+1)%polyVertexCount;
                double sx_i = worldToScreenX(polyXs[i]);
                double sy_i = worldToScreenY(polyYs[i]);
                double sx_next = worldToScreenX(polyXs[next]);
                double sy_next = worldToScreenY(polyYs[next]);
                drawLine(g, (int)sx_i, (int)sy_i, (int)sx_next, (int)sy_next, WHITE);
            }
            for (int i=0; i<polyVertexCount; i++) {
                double sx = worldToScreenX(polyXs[i]);
                double sy = worldToScreenY(polyYs[i]);
                drawVertexTriangle(g, (int)sx, (int)sy);
            }
        }
    }

    private void renderPolygonDots(GuiGraphics g) {
        // Convert polygon vertices to screen space first
        int[] screenXs = new int[polyVertexCount];
        int[] screenYs = new int[polyVertexCount];
        for (int i = 0; i < polyVertexCount; i++) {
            screenXs[i] = (int)worldToScreenX(polyXs[i]);
            screenYs[i] = (int)worldToScreenY(polyYs[i]);
        }

        // Find bounds in screen space
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (int i = 0; i < polyVertexCount; i++) {
            minX = Math.min(minX, screenXs[i]); maxX = Math.max(maxX, screenXs[i]);
            minY = Math.min(minY, screenYs[i]); maxY = Math.max(maxY, screenYs[i]);
        }

        // Draw dots in screen space
        for (int y = minY; y <= maxY; y += DOT_SPACING) {
            for (int x = minX; x <= maxX; x += DOT_SPACING) {
                if (pointInPolygonScreen(x, y, screenXs, screenYs)) {
                    g.fill(x, y, x+1, y+1, WHITE);
                }
            }
        }
    }

    private boolean pointInPolygonScreen(int px, int py, int[] xs, int[] ys) {
        boolean inside = false;
        int j = polyVertexCount - 1;
        for (int i = 0; i < polyVertexCount; i++) {
            int xi = xs[i], yi = ys[i], xj = xs[j], yj = ys[j];
            if (((yi > py) != (yj > py)) && (px < (long)(xj - xi) * (py - yi) / (yj - yi) + xi)) {
                inside = !inside;
            }
            j = i;
        }
        return inside;
    }

    private void drawVertexTriangle(GuiGraphics g, int cx, int cy) {
        int s = 5;
        drawLine(g, cx-s, cy+s, cx+s, cy+s, WHITE);
        drawLine(g, cx+s, cy+s, cx,   cy-s, WHITE);
        drawLine(g, cx,   cy-s, cx-s, cy+s, WHITE);
    }

    public int renderToolbarButton(GuiGraphics g, Font font, int x, int y, int height,
                                   double mouseX, double mouseY, float toolbarScale) {
        int w = font.width("WarnGen") + 8, h = height - 4, by = y + 2;
        boolean hov = mouseX >= x && mouseX < x + w && mouseY >= by && mouseY < by + h;
        g.fill(x, by, x + w, by + h, 0xFFFFFF00);
        g.drawString(font, "WarnGen", x + 4, by + (h - fh(font)) / 2, 0xFF000000, false);
        if (hov) {
            g.fill(x-2, by-2, x+w+2, by-1,     0xFF00CCCC);
            g.fill(x-2, by+h+1, x+w+2, by+h+2, 0xFF00CCCC);
            g.fill(x-2, by-2, x-1, by+h+2,     0xFF00CCCC);
            g.fill(x+w+1, by-2, x+w+2, by+h+2, 0xFF00CCCC);
        }
        tbBtnX=(int)(x*toolbarScale); tbBtnY=(int)(by*toolbarScale);
        tbBtnW=(int)(w*toolbarScale); tbBtnH=(int)(h*toolbarScale);
        return x + w + 6;
    }

    private void renderPanel(GuiGraphics g, Font font, int mouseX, int mouseY, int sw, int sh) {
        // Clear checkbox positions from last frame
        checkboxPositions.clear();

        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);
        int ox=(int)(panelX/PANEL_SCALE), oy=(int)(panelY/PANEL_SCALE);

        g.fill(ox+2,oy+2,ox+PANEL_W+2,oy+PANEL_H+2,0x55000000);
        g.fill(ox,oy,ox+PANEL_W,oy+PANEL_H,PANEL_BG);
        g.fill(ox,oy,ox+PANEL_W,oy+1,PANEL_BDR); g.fill(ox,oy,ox+1,oy+PANEL_H,PANEL_BDR);
        g.fill(ox+PANEL_W-1,oy,ox+PANEL_W,oy+PANEL_H,PANEL_BDR); g.fill(ox,oy+PANEL_H-1,ox+PANEL_W,oy+PANEL_H,PANEL_BDR);
        g.fill(ox+1,oy+1,ox+PANEL_W-1,oy+TITLE_H,PANEL_TITLE);
        g.drawString(font,"WarnGen",ox+5,oy+(TITLE_H-fh(font))/2,WHITE,false);

        int cbX=ox+PANEL_W-13,cbY=oy+2;
        g.fill(cbX,cbY,cbX+10,cbY+10,0xFFCC2020); g.drawString(font,"\u00D7",cbX+2,cbY+1,WHITE,false);

        // Clip and render scrollable content - use SCREEN SPACE (unscaled) for scissor
        int contentLeft = (int)(panelX + CONTENT_X * PANEL_SCALE);
        int contentTop = (int)(panelY + TITLE_H * PANEL_SCALE);
        int contentW = (int)(PANEL_W * PANEL_SCALE - 20);
        int contentH = (int)((PANEL_H - TITLE_H - 20) * PANEL_SCALE);
        int contentRight = contentLeft + contentW;
        int contentBottom = contentTop + contentH;

        g.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
        g.pose().pushPose();
        g.pose().translate(0, -scrollOffset, 0);

        int cy = (int)(contentTop / PANEL_SCALE) + 4;

        // Top sections (in order per Image 1)
        cy = renderResetTrackingSection(g, font, ox, cy, PANEL_W);
        cy = renderTrackTypeSection(g, font, ox, cy, PANEL_W);
        cy = renderEditModeSection(g, font, ox, cy, PANEL_W);
        cy = renderInstructionsSection(g, font, ox, cy, PANEL_W);
        cy = renderRedrawBoxSection(g, font, ox, cy, PANEL_W);
        cy = renderWarnedAreaSection(g, font, ox, cy, PANEL_W);
        cy = renderPresetThreatSection(g, font, ox, cy, PANEL_W);

        // Product type
        cy = renderProductTypeSection(g, font, ox, cy, PANEL_W);

        // Time range
        cy = renderTimeRangeSection(g, font, ox, cy, PANEL_W);

        // Basis for warning
        cy = renderBasisForWarningSection(g, font, ox, cy, PANEL_W);

        // Content sections based on product type
        if (selectedProduct == 1) {
            cy = renderThreatSection(g, font, ox, cy, PANEL_W);
            cy = renderSelectBelowSection(g, font, ox, cy, PANEL_W);
            cy = renderLocationsSection(g, font, ox, cy, PANEL_W);
            cy = renderCTASection(g, font, ox, cy, PANEL_W);
        } else {
            cy = renderThreatSection(g, font, ox, cy, PANEL_W);
            cy = renderSelectBelowSection(g, font, ox, cy, PANEL_W);
            cy = renderLocationsSection(g, font, ox, cy, PANEL_W);
            cy = renderCTASection(g, font, ox, cy, PANEL_W);
        }

        maxScroll = Math.max(0, cy - contentBottom);

        g.pose().popPose();
        g.disableScissor();

        // Scrollbar
        if (maxScroll > 0) {
            int scrollBarH = Math.max(10, (int)((float)contentH / (cy - contentTop) * contentH));
            int scrollBarY = contentTop + (int)((float)scrollOffset / maxScroll * (contentH - scrollBarH));
            g.fill(ox+PANEL_W-8, scrollBarY, ox+PANEL_W-2, scrollBarY+scrollBarH, 0xFF888888);
        }

        // Bottom buttons (not scrolled)
        int btnY = oy + PANEL_H - 16;
        flatBtn(g, font, ox+CONTENT_X, btnY, font.width("Create Text")+8, 12, "Create Text");
        flatBtn(g, font, ox+PANEL_W-font.width("Close")-12, btnY, font.width("Close")+8, 12, "Close");

        g.pose().popPose();
    }

    private int renderResetTrackingSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        if (flatBtnClick(g, font, cx, cy, 60, 12, "Reset")) {
            resetState();
        }
        cy += 14;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private boolean flatBtnClick(GuiGraphics g, Font font, int x, int y, int w, int h, String label) {
        flatBtn(g, font, x, y, w, h, label);
        return false;  // Click handling happens in mouseClicked
    }

    private int renderTrackTypeSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Track type", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        drawRadio(g, font, cx + 4, cy + 4, selectedTrackType == 0, "Single Storm", "track_single");
        cy += fh(font) + 1;
        drawRadio(g, font, cx + 4, cy + 4, selectedTrackType == 1, "Line of Storms", "track_line");
        cy += fh(font) + 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderEditModeSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Edit", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        drawRadio(g, font, cx + 4, cy + 4, selectedEditMode == 0, "Box", "edit_box");
        cy += fh(font) + 1;
        drawRadio(g, font, cx + 4, cy + 4, selectedEditMode == 1, "Track", "edit_track");
        cy += fh(font) + 1;
        drawRadio(g, font, cx + 4, cy + 4, selectedEditMode == 2, "Box and Track", "edit_both");
        cy += fh(font) + 3;
        return cy;
    }

    private int renderInstructionsSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Instructions:", cx, cy, TEXT_NORMAL, false);
        cy += fh(font);
        g.drawString(font, "Move Centroid to Storm", cx, cy, TEXT_GRAY, false);
        cy += fh(font);
        g.drawString(font, "in any Frame", cx, cy, TEXT_GRAY, false);
        cy += fh(font) + 2;
        return cy;
    }

    private int renderRedrawBoxSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        flatBtn(g, font, cx, cy, 80, 12, "Redraw Box", "redraw_box");
        cy += 14;
        g.drawString(font, "On Screen From:", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        flatBtn(g, font, cx, cy, 100, 12, "Track", "track_btn");
        cy += 14;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private void flatBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label, String id) {
        g.fill(x,y,x+w,y+h,PANEL_BG);
        g.fill(x,y,x+w,y+1,PANEL_BDR);g.fill(x,y,x+1,y+h,PANEL_BDR);
        g.fill(x+w-1,y,x+w,y+h,PANEL_BDR);g.fill(x,y+h-1,x+w,y+h,PANEL_BDR);
        g.drawString(font,label,x+3,y+(h-fh(font))/2,TEXT_NORMAL,false);
        checkboxPositions.put(id, new int[]{x, y, w, h});
    }

    private int renderWarnedAreaSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Redraw Box on Screen from:", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        drawCheckbox(g, font, cx + 4, cy, warnedAreaVisible, "Warned/Hatched Area", "warned_area");
        cy += fh(font) + 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderPresetThreatSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Preset Threat Area", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderTimeRangeSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Time Range / Duration", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;

        // Dropdown main button label
        String currentLabel = warningDurationMinutes + " minute" + (warningDurationMinutes > 1 ? "s" : "") + " (" + warningDurationMinutes + "x)";

        // Draw dropdown header box
        flatBtn(g, font, cx, cy, 140, 14, currentLabel, "duration_dropdown_toggle");
        cy += 16;

        // If dropdown is open, render the options (1 to 5)
        if (durationDropdownOpen) {
            for (int m = 1; m <= 5; m++) {
                boolean isSelected = (warningDurationMinutes == m);
                int bg = isSelected ? 0xFF3B78D4 : PANEL_BG;
                int fg = isSelected ? WHITE : TEXT_NORMAL;

                g.fill(cx, cy, cx + 140, cy + 12, bg);
                g.drawString(font, m + " Minute" + (m > 1 ? "s" : "") + " (" + m + "x)", cx + 4, cy + 2, fg, false);
                checkboxPositions.put("duration_opt_" + m, new int[]{cx, cy, 140, 12});
                cy += 13;
            }
            cy += 2;
        }

        g.drawString(font, "22:24 Tue 18-Aug", cx, cy, TEXT_GRAY, false);
        cy += fh(font) + 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderBasisForWarningSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "BASIS FOR WARNING (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
        cy += fh(font) + 2;

        String[] basisOptions = {
                "Doppler radar indicated",
                "Trained spotters reported",
                "Law Enforcement Reported",
                "Emergency Management Reported",
                "Broadcast Media Reported",
                "Public reported"
        };

        for (int i = 0; i < basisOptions.length; i++) {
            boolean selected = (i == 0);  // First one selected by default
            int bgColor = selected ? 0xFF3B78D4 : PANEL_BG;
            int textColor = selected ? WHITE : TEXT_NORMAL;

            g.fill(cx, cy, cx + pw - CONTENT_X - 10, cy + fh(font) + 2, bgColor);
            g.drawString(font, basisOptions[i], cx + 4, cy, textColor, false);
            checkboxPositions.put("basis_" + i, new int[]{(int)cx, (int)cy, (int)(pw - CONTENT_X - 10), fh(font) + 2});
            cy += fh(font) + 2;
        }

        cy += 2;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderProductTypeSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Product type", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        String[] products = { "Tornado", "Severe Thunderstorm", "Special Weather Statement", "Flash Flood Warning", "Other:" };
        for (int i = 0; i < products.length; i++) {
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, products[i]);
            cy += fh(font) + 1;
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderThreatSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "THREAT (CHOOSE UP TO 1 EACH WIND/HAIL)", cx, cy, PANEL_TITLE, false);
        cy += fh(font) + 3;

        String[] winds = { "60 mph", "70 mph", "80 mph", "90 mph", "100 mph" };
        g.drawString(font, "Wind:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        for (int i = 0; i < winds.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedThreats.contains(i), winds[i], "wind_" + i);
            cy += fh(font) + 1;
        }

        cy += 2;
        String[] hail = { "Penny (1/2\")", "Nickel (7/8\")", "Quarter (1\")", "Half Dollar (1 1/4\")",
                "Ping Pong (1 1/2\")", "Golf Ball (1 3/4\")", "Two Inch", "Tennis Ball (2 1/2\")",
                "Baseball (2 3/4\")", "Three Inch", "Softball (3 3/4\")", "Grapefruit (4 1/2\")", "DVD Size (5\")" };
        g.drawString(font, "Hail:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        for (int i = 0; i < hail.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedThreats.contains(1000 + i), hail[i], "hail_" + i);
            cy += fh(font) + 1;
        }

        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderSelectBelowSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "SELECT FROM BELOW IF EITHER", cx, cy, PANEL_TITLE, false);
        cy += fh(font) + 3;

        g.drawString(font, "SEVERE HAIL OR WIND OBSERVED:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, severeHailObserved, "Select for observed hail", "hail_observed");
        cy += fh(font) + 1;
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, severeWindObserved, "Select for observed wind", "wind_observed");
        cy += fh(font) + 3;

        g.drawString(font, "TORNADO TAG:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, tornadoTag, "SELECT FOR TORNADO...POSSIBLE TAG", "tornado_tag");
        cy += fh(font) + 3;

        g.drawString(font, "ADDITIONAL REPORTS:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, additionalReports, "Select to include additional hail and/or wind reports", "additional_reports");
        cy += fh(font) + 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderLocationsSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "LOCATIONS IMPACTED (required to select one):", cx, cy, PANEL_TITLE, false);
        cy += fh(font) + 2;
        drawRadio(g, font, cx + SECTION_INDENT + 4, cy + 4, selectedLocations == 0, "Select for pathcast");
        cy += fh(font) + 1;
        drawRadio(g, font, cx + SECTION_INDENT + 4, cy + 4, selectedLocations == 1, "Select for a list of cities (selected by default)");
        cy += fh(font) + 1;
        drawRadio(g, font, cx + SECTION_INDENT + 4, cy + 4, selectedLocations == 2, "Special heads-up for large event/venue");
        cy += fh(font) + 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderCTASection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false);
        cy += fh(font) + 2;

        g.drawString(font, "(B) = Base  (E) = Elevated CTA Statements", cx + SECTION_INDENT, cy, TEXT_GRAY, false);
        cy += fh(font) + 2;

        String[] ctas = {
                "(B) Tor Watch In Effect or TOR ... POSSIBLE Tag",
                "(B) Generic threat - standard CTA (default option)",
                "(B) Large Hail and Deadly Lightning",
                "(B) Large Hail and Damaging Wind",
                "(B) This storm is producing large hail",
                "(B) This storm is producing widespread wind damage",
                "(E) This is a dangerous storm (Large DESTRUCTIVE Hail)",
                "(E) Winds in excess of 80 mph (Tor-like wind speeds)",
                "(E) This is a potentially deadly storm",
                "(E) This storm is producing widespread wind damage",
                "(E) This storm is producing destructive winds/large hail"
        };

        for (int i = 0; i < ctas.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 4, cy, selectedCTAs.contains(i), ctas[i], "cta_" + i);
            cy += fh(font) + 1;
        }

        drawCheckbox(g, font, cx + SECTION_INDENT + 4, cy, reportToLaw, "Report Svr Wx to Law Enforcement Agency", "report_law");
        cy += fh(font) + 3;

        g.drawString(font, "SPECIAL CASE CALLS TO ACTION:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;

        String[] specialCTAs = {
                "(B) Preceding svr gust front/outflow ... no rain/thunder expected",
                "(E) Thunderstorm lines can produce tornadoes (can use w/TOR ... POSSIBLE tag)",
                "(E) Supercells can produce all types of svr ... includes tornado",
                "(E) Wind driven hail indicated",
                "(E) Wind driven hail observed"
        };

        for (int i = 0; i < specialCTAs.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedSpecialCTAs.contains(i), specialCTAs[i], "special_cta_" + i);
            cy += fh(font) + 1;
        }

        cy += 2;
        g.drawString(font, "MISCELLANEOUS CALLS TO ACTION:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;

        String[] miscCTAs = { "Lightning in addition to hail/winds", "Over Lake - Boaters seek shelter", "Torrential rainfall" };
        for (int i = 0; i < miscCTAs.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedMiscCTAs.contains(i), miscCTAs[i], "misc_cta_" + i);
            cy += fh(font) + 1;
        }

        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private void renderBottomStatus(GuiGraphics g, Font font, int sw, int sh) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE,PANEL_SCALE,1f);
        String s="Interactive Warngen (Editable)";
        g.drawString(font,s,(int)((sw-4)/PANEL_SCALE)-font.width(s),(int)((sh-fh(font)-2)/PANEL_SCALE),WHITE,false);
        g.pose().popPose();
    }

    // ===== INPUT =====
    public boolean mouseClicked(Font font, double screenX, double screenY, double worldX, double worldY,
                                int button, int sw, int sh) {
        double wx = screenToWorldX(screenX);
        double wy = screenToWorldY(screenY);

        if (inRect(screenX,screenY,btnFirstX,btnFirstY,btnFirstW,btnFirstH)) { firstFrame(); return true; }
        if (inRect(screenX,screenY,btnPrevX, btnPrevY, btnPrevW, btnPrevH))  { prevFrame();  return true; }
        if (inRect(screenX,screenY,btnNextX, btnNextY, btnNextW, btnNextH))  { nextFrame();  return true; }
        if (inRect(screenX,screenY,btnLastX, btnLastY, btnLastW, btnLastH))  { lastFrame();  return true; }

        // Vertex add/delete
        if (button == 2 && polyCreated) {
            for (int i=0; i<polyVertexCount; i++) {
                if (Math.abs(worldX-polyXs[i])<=VERTEX_HIT_RADIUS && Math.abs(worldY-polyYs[i])<=VERTEX_HIT_RADIUS) {
                    if (polyVertexCount > 3) removeVertex(i);
                    return true;
                }
            }
            for (int i=0; i<polyVertexCount; i++) {
                int next=(i+1)%polyVertexCount;
                if (pointToSegDist(worldX,worldY,polyXs[i],polyYs[i],polyXs[next],polyYs[next])<=LINE_HIT_RADIUS
                        && polyVertexCount<MAX_POLY_VERTS) {
                    insertVertex(i+1,worldX,worldY); return true;
                }
            }
            return false;
        }

        // Vertex dragging detection
        if (button == 0 && polyCreated) {
            // We want a hit radius that matches your other vertex interactions
            double hitRadius = VERTEX_HIT_RADIUS / radarZoom;

            for (int i = 0; i < polyVertexCount; i++) {
                if (Math.abs(worldX - polyXs[i]) <= hitRadius && Math.abs(worldY - polyYs[i]) <= hitRadius) {
                    draggingVertex = i;
                    return true; // Consume the click
                }
            }
        }

        if (open) {
            // Check if click is over close button
            if (hitPanel(screenX,screenY,PANEL_W-13,2,10,10)) { open=false; return true; }
            // Check if click is over panel title bar (drag)
            if (hitPanel(screenX,screenY,0,0,PANEL_W-26,TITLE_H)) {
                draggingPanel=true; dragOffX=(int)(screenX-panelX); dragOffY=(int)(screenY-panelY); return true;
            }

            // Only consume clicks that are WITHIN the panel bounds
            if (hitPanel(screenX,screenY,0,0,PANEL_W,PANEL_H)) {
                // Handle checkbox/radio clicks within panel
                double panelLX = toPanelLX(screenX);
                double panelLY = toPanelLY(screenY);

                // Calculate absolute scaled coordinates for the checkboxes and apply the scroll offset
                double absScrolledLX = screenX / PANEL_SCALE;
                double absScrolledLY = (screenY / PANEL_SCALE) + scrollOffset;

                // Click on product type radio buttons (approximate)
                if (panelLX >= CONTENT_X && panelLX < CONTENT_X + 300 && panelLY >= 25 && panelLY < 75) {
                    int idx = (int)((panelLY - 25) / 11);
                    if (idx >= 0 && idx < 5) {
                        selectedProduct = idx;
                        return true;
                    }
                }

                // Check if any stored checkbox was clicked
                for (java.util.Map.Entry<String, int[]> entry : checkboxPositions.entrySet()) {
                    String id = entry.getKey();
                    int[] pos = entry.getValue();
                    int cbX = pos[0], cbY = pos[1], cbW = pos[2], cbH = pos[3];

                    // Check if click is on checkbox using absolute scrolled coordinates
                    if (absScrolledLX >= cbX && absScrolledLX < cbX + cbW + 200 && absScrolledLY >= cbY && absScrolledLY < cbY + cbH + 5) {
                        // Toggle checkbox based on ID
                        if (id.startsWith("wind_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            if (selectedThreats.contains(idx)) {
                                selectedThreats.remove(idx);
                            } else {
                                selectedThreats.add(idx);
                            }
                            return true;
                        }
                        if (id.equals("duration_dropdown_toggle")) {
                            durationDropdownOpen = !durationDropdownOpen;
                            return true;
                        }
                        if (id.startsWith("duration_opt_")) {
                            warningDurationMinutes = Integer.parseInt(id.substring(13));
                            durationDropdownOpen = false;
                            // If a polygon already exists, regenerate it with the new length multiplier!
                            if (phase >= 2) {
                                createPolygon();
                            }
                            return true;
                        }
                        if (id.startsWith("hail_")) {
                            int idx = 1000 + Integer.parseInt(id.substring(5));
                            if (selectedThreats.contains(idx)) {
                                selectedThreats.remove(idx);
                            } else {
                                selectedThreats.add(idx);
                            }
                            return true;
                        }
                        if (id.equals("tornado_tag")) {
                            tornadoTag = !tornadoTag;
                            return true;
                        }
                        if (id.equals("hail_observed")) {
                            severeHailObserved = !severeHailObserved;
                            return true;
                        }
                        if (id.equals("wind_observed")) {
                            severeWindObserved = !severeWindObserved;
                            return true;
                        }
                        if (id.equals("additional_reports")) {
                            additionalReports = !additionalReports;
                            return true;
                        }
                        if (id.startsWith("cta_")) {
                            int idx = Integer.parseInt(id.substring(4));
                            if (selectedCTAs.contains(idx)) {
                                selectedCTAs.remove(idx);
                            } else {
                                selectedCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.equals("report_law")) {
                            reportToLaw = !reportToLaw;
                            return true;
                        }
                        if (id.startsWith("special_cta_")) {
                            int idx = Integer.parseInt(id.substring(12));
                            if (selectedSpecialCTAs.contains(idx)) {
                                selectedSpecialCTAs.remove(idx);
                            } else {
                                selectedSpecialCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.startsWith("misc_cta_")) {
                            int idx = Integer.parseInt(id.substring(9));
                            if (selectedMiscCTAs.contains(idx)) {
                                selectedMiscCTAs.remove(idx);
                            } else {
                                selectedMiscCTAs.add(idx);
                            }
                            return true;
                        }
                        if (id.equals("warned_area")) {
                            warnedAreaVisible = !warnedAreaVisible;
                            return true;
                        }
                        if (id.equals("reset")) {
                            resetState();
                            return true;
                        }
                        if (id.equals("track_single")) {
                            selectedTrackType = 0;
                            return true;
                        }
                        if (id.equals("track_line")) {
                            selectedTrackType = 1;
                            return true;
                        }
                        if (id.equals("edit_box")) {
                            selectedEditMode = 0;
                            return true;
                        }
                        if (id.equals("edit_track")) {
                            selectedEditMode = 1;
                            return true;
                        }
                        if (id.equals("edit_both")) {
                            selectedEditMode = 2;
                            return true;
                        }
                        if (id.equals("redraw_box")) {
                            // Recreate polygon from current dot/vector
                            if (phase >= 2) createPolygon();
                            return true;
                        }
                        if (id.equals("track_btn")) {
                            // Same as redraw_box - regenerate polygon from vector
                            if (phase >= 2) createPolygon();
                            return true;
                        }
                        if (id.startsWith("basis_")) {
                            int idx = Integer.parseInt(id.substring(6));
                            // Basis selection handled here (only one can be selected)
                            return true;
                        }
                        if (id.equals("preset_threat")) {
                            // Preset threat area button action
                            return true;
                        }
                    }
                }

                return true;  // Panel consumed the click
            }
            // If click is outside panel but panel is open, DON'T consume it - let map panning work
        }

        // Dot drag - WORLD COORDINATES
        // Scale hit radius based on zoom so it's consistently clickable
        double hitRadius = 15 / radarZoom;  // Larger radius that scales with zoom
        if (Math.abs(worldX-activeDotX())<=hitRadius && Math.abs(worldY-activeDotY())<=hitRadius) {
            draggingDotIdx=0; return true;
        }

        // WarnGen toolbar button
        if (inRect(screenX,screenY,tbBtnX,tbBtnY,tbBtnW,tbBtnH)) { toggleOpen(); return true; }

        return false;
    }

    public boolean mouseDragged(Font font, double screenX, double screenY, int sw, int sh) {
        // Convert screen → world
        double wx = screenToWorldX(screenX);
        double wy = screenToWorldY(screenY);

        // Polygon vertex dragging
        if (draggingVertex >= 0) {
            polyXs[draggingVertex] = wx;
            polyYs[draggingVertex] = wy;
            return true;
        }

        // Dot dragging (phase logic)
        if (draggingDotIdx == 0) {
            switch (phase) {
                case 1 -> {
                    if (currentFrame != dotAFrame) {
                        dotBX = wx;
                        dotBY = wy;
                        dotBFrame = currentFrame;
                        updateVelocity();
                        phase = 2;
                    } else {
                        dotAX = wx;
                        dotAY = wy;
                    }
                }
                case 2 -> {
                    if (currentFrame == dotAFrame) {
                        dotAX = wx;
                        dotAY = wy;
                        updateVelocity();
                    } else {
                        dotBX = wx;
                        dotBY = wy;
                        dotBFrame = currentFrame;
                        updateVelocity();
                    }
                }
                default -> {
                    freeDotX = wx;
                    freeDotY = wy;
                }
            }
            return true;
        }

        return false;
    }

    public boolean mouseDraggedPanel(double screenX, double screenY, int sw, int sh) {
        if (draggingPanel) {
            panelX=(int)(screenX-dragOffX); panelY=(int)(screenY-dragOffY);
            panelX=Math.clamp(panelX,0,(int)(sw -PANEL_W*PANEL_SCALE));
            panelY=Math.clamp(panelY,0,(int)(sh-PANEL_H*PANEL_SCALE));
            return true;
        }
        return false;
    }

    public void mouseReleased() {
        if (draggingDotIdx==0 && phase==0) {
            dotAX=freeDotX; dotAY=freeDotY; dotAFrame=currentFrame; phase=1;
            prevFrame();
        } else if (draggingDotIdx==0 && phase==2) {
            dispVelX=velX; dispVelY=velY;
            dispDotAX=dotAX; dispDotAY=dotAY; dispDotAFrame=dotAFrame;
            if (!polyCreated) createPolygon();
            currentFrame = dotAFrame;
        }
        draggingPanel=false; draggingDotIdx=-1; draggingVertex=-1;
    }

    private void createPolygon() {
        if (velX == 0 && velY == 0) return;

        // Each minute is 2 frames (since FRAME_INTERVAL_SECONDS is 30.0)
        int framesUntilExpiry = warningDurationMinutes * 2;

        double velDist = Math.sqrt(velX * velX + velY * velY);
        double polyLength = velDist * framesUntilExpiry;
        double dist = Math.sqrt(velX * velX + velY * velY);
        double nx = velX / dist, ny = velY / dist;
        double perpX = -ny, perpY = nx;
        double pixelAhead = Math.max(velDist * 0.5, polyLength * 0.05);

        double sx = dotAX, sy = dotAY;
        double ex = dotAX + nx * (polyLength + pixelAhead), ey = dotAY + ny * (polyLength + pixelAhead);

        polyXs[0] = sx + perpX * POLY_HALF_W_START; polyYs[0] = sy + perpY * POLY_HALF_W_START;
        polyXs[1] = ex + perpX * POLY_HALF_W_END;   polyYs[1] = ey + perpY * POLY_HALF_W_END;
        polyXs[2] = ex - perpX * POLY_HALF_W_END;   polyYs[2] = ey - perpY * POLY_HALF_W_END;
        polyXs[3] = sx - perpX * POLY_HALF_W_START; polyYs[3] = sy - perpY * POLY_HALF_W_START;

        polyVertexCount = 4;
        polyCreated = true;
        dispVelX = velX;
        dispVelY = velY;
        dispDotAX = dotAX;
        dispDotAY = dotAY;
        dispDotAFrame = dotAFrame;
    }

    private void insertVertex(int idx, double x, double y) {
        for(int i=polyVertexCount;i>idx;i--){polyXs[i]=polyXs[i-1];polyYs[i]=polyYs[i-1];}
        polyXs[idx]=x; polyYs[idx]=y; polyVertexCount++;
    }

    private void removeVertex(int idx) {
        for(int i=idx;i<polyVertexCount-1;i++){polyXs[i]=polyXs[i+1];polyYs[i]=polyYs[i+1];}
        polyVertexCount--;
    }

    private boolean pointInPolygon(double px, double py) {
        boolean inside=false; int j=polyVertexCount-1;
        for(int i=0;i<polyVertexCount;i++){
            double xi=polyXs[i],yi=polyYs[i],xj=polyXs[j],yj=polyYs[j];
            if(((yi>py)!=(yj>py))&&(px<(long)(xj-xi)*(py-yi)/(yj-yi)+xi)) inside=!inside;
            j=i;
        }
        return inside;
    }

    private double pointToSegDist(double px, double py, double x1, double y1, double x2, double y2) {
        double dx=x2-x1,dy=y2-y1,lenSq=dx*dx+dy*dy;
        if(lenSq==0) return Math.hypot(px-x1,py-y1);
        double t=Math.max(0,Math.min(1,((px-x1)*dx+(py-y1)*dy)/lenSq));
        return Math.hypot(px-(x1+t*dx),py-(y1+t*dy));
    }

    private double dpX(int frame) { return dispDotAX+(frame-dispDotAFrame)*dispVelX; }
    private double dpY(int frame) { return dispDotAY+(frame-dispDotAFrame)*dispVelY; }

    private double activeDotX() { return switch(phase){case 0->freeDotX;case 1->dotAX;default->dotAX+(currentFrame-dotAFrame)*velX;}; }
    private double activeDotY() { return switch(phase){case 0->freeDotY;case 1->dotAY;default->dotAY+(currentFrame-dotAFrame)*velY;}; }

    private void updateVelocity() {
        int df=dotAFrame-dotBFrame; if(df==0) return;
        velX=(double)(dotAX-dotBX)/df; velY=(double)(dotAY-dotBY)/df;
    }

    private void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        int dx=Math.abs(x1-x0),sx=x0<x1?1:-1;
        int dy=Math.abs(y1-y0),sy=y0<y1?1:-1;
        int err=dx-dy,maxI=dx+dy+2;
        for(int i=0;i<=maxI;i++){
            g.fill(x0,y0,x0+1,y0+1,color);
            if(x0==x1&&y0==y1) break;
            int e2=2*err; if(e2>-dy){err-=dy;x0+=sx;} if(e2<dx){err+=dx;y0+=sy;}
        }
    }

    // ===== HELPERS =====
    private boolean inRect(double mx,double my,int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    private double toPanelLX(double screenX) {
        return (screenX - panelX) / PANEL_SCALE;
    }

    private double toPanelLY(double screenY) {
        return (screenY - panelY) / PANEL_SCALE;
    }
    private boolean hitPanel(double sx,double sy,int lx,int ly,int lw,int lh){
        return toPanelLX(sx)>=lx&&toPanelLX(sx)<lx+lw&&toPanelLY(sy)>=ly&&toPanelLY(sy)<ly+lh;
    }

    private void sep(GuiGraphics g,int ox,int cy){g.fill(ox+2,cy,ox+PANEL_W-2,cy+1,PANEL_SEP);}
    private void flatBtn(GuiGraphics g,Font font,int x,int y,int w,int h,String label){
        g.fill(x,y,x+w,y+h,PANEL_BG);
        g.fill(x,y,x+w,y+1,PANEL_BDR);g.fill(x,y,x+1,y+h,PANEL_BDR);
        g.fill(x+w-1,y,x+w,y+h,PANEL_BDR);g.fill(x,y+h-1,x+w,y+h,PANEL_BDR);
        g.drawString(font,label,x+3,y+(h-fh(font))/2,TEXT_NORMAL,false);
    }
    private void drawRadio(GuiGraphics g, Font font, int cx, int cy, boolean sel, String label, String id) {
        g.fill(cx-3,cy-3,cx+3,cy+3,PANEL_BDR);g.fill(cx-2,cy-2,cx+2,cy+2,WHITE);
        if(sel)g.fill(cx-1,cy-1,cx+1,cy+1,TEXT_NORMAL);
        g.drawString(font,label,cx+5,cy-fh(font)/2,TEXT_NORMAL,false);
        checkboxPositions.put(id, new int[]{cx-3, cy-3, 6, 6});
    }

    private void drawRadio(GuiGraphics g, Font font, int cx, int cy, boolean sel, String label) {
        g.fill(cx-3,cy-3,cx+3,cy+3,PANEL_BDR);g.fill(cx-2,cy-2,cx+2,cy+2,WHITE);
        if(sel)g.fill(cx-1,cy-1,cx+1,cy+1,TEXT_NORMAL);
        g.drawString(font,label,cx+5,cy-fh(font)/2,TEXT_NORMAL,false);
    }
    private void drawCheckbox(GuiGraphics g, Font font, int x, int y, boolean checked, String label) {
        drawCheckbox(g, font, x, y, checked, label, label.replaceAll("[^a-zA-Z0-9]", "_").toLowerCase());
    }

    private void drawCheckbox(GuiGraphics g, Font font, int x, int y, boolean checked, String label, String id) {
        g.fill(x,y,x+8,y+8,PANEL_BDR);g.fill(x+1,y+1,x+7,y+7,WHITE);
        if(checked)g.drawString(font,"\u2713",x+1,y,TEXT_NORMAL,false);
        g.drawString(font,label,x+11,y,TEXT_NORMAL,false);

        // Store checkbox position for click detection
        checkboxPositions.put(id, new int[]{x, y, 8, 8});
    }
    private int fh(Font font){return font.lineHeight;}
}