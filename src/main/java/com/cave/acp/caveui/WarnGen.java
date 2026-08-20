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

    private int panelW = 400;
    private int panelH = 500;

    private boolean resizingPanel = false;
    private int resizeMode = 0; // 1 = right edge, 2 = bottom edge, 3 = bottom-right corner
    private static final int RESIZE_MARGIN = 8;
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
    private int selectedLocations = 1;
    private Set<Integer> selectedCTAs = new HashSet<>();
    private Set<Integer> selectedSpecialCTAs = new HashSet<>();
    private Set<Integer> selectedMiscCTAs = new HashSet<>();
    private boolean reportToLaw = false;
    private int selectedBasis = 1;
    private int selectedWind = 0;
    private int selectedHail = 0;
    private boolean hazardTornado = false;
    private boolean hazardDamage = false;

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

    private double lineHalfWidth = POLY_HALF_W_START;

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

        // Proportional Sizing
        panelW = (int) Math.max(400, (screenWidth * 0.3) / PANEL_SCALE);
        panelH = (int) Math.max(500, (screenHeight * 0.6) / PANEL_SCALE);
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
        if (mx < 0 || mx >= panelW * PANEL_SCALE || my < 0 || my >= panelH * PANEL_SCALE) {
            return false;  // Mouse not over panel, don't consume scroll
        }

        scrollOffset -= (int)(scrollY * 15);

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
        double worldX = activeDotX();
        double worldY = activeDotY();
        double sx = worldToScreenX(worldX);
        double sy = worldToScreenY(worldY);

        int ix = (int)sx, iy = (int)sy;
        int r = 3;

        g.fill(ix-r, iy-r, ix+r, iy+r, WHITE);
        g.fill(ix-r, iy-r, ix-r+1, iy-r+1, 0); g.fill(ix+r-1, iy-r, ix+r, iy-r+1, 0);
        g.fill(ix-r, iy+r-1, ix-r+1, iy+r, 0); g.fill(ix+r-1, iy+r-1, ix+r, iy+r, 0);

        // Remove the ring if in "Box" edit mode (0)
        if (open && selectedEditMode != 0) {
            int rr = 7;
            g.fill(ix-rr, iy-rr, ix+rr, iy-rr+1, WHITE); g.fill(ix-rr, iy+rr-1, ix+rr, iy+rr, WHITE);
            g.fill(ix-rr, iy-rr, ix-rr+1, iy+rr, WHITE); g.fill(ix+rr-1, iy-rr, ix+rr, iy+rr, WHITE);
        }

        if (phase < 3) {
            String lbl = phase == 0 ? "Drag me to storm" :
                    (phase == 3 ? "Drag me to the width of the storm" :
                     (currentFrame == dotAFrame ? "Drag me to storm again on another frame" : "Drag me to storm again"));
            g.drawString(font, lbl, ix + 10, iy - fh(font)/2, WHITE, false);
        }
    }

    private void drawVertexTriangle(GuiGraphics g, int cx, int cy) {
        // Shrink triangles to size 2 if in "Track" mode (1), otherwise 5
        int s = (selectedEditMode == 1) ? 2 : 5;
        drawLine(g, cx-s, cy+s, cx+s, cy+s, WHITE);
        drawLine(g, cx+s, cy+s, cx,   cy-s, WHITE);
        drawLine(g, cx,   cy-s, cx-s, cy+s, WHITE);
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

        g.fill(ox+2,oy+2,ox+panelW+2,oy+panelH+2,0x55000000);
        g.fill(ox,oy,ox+panelW,oy+panelH,PANEL_BG);
        g.fill(ox,oy,ox+panelW,oy+1,PANEL_BDR); g.fill(ox,oy,ox+1,oy+panelH,PANEL_BDR);
        g.fill(ox+panelW-1,oy,ox+panelW,oy+panelH,PANEL_BDR); g.fill(ox,oy+panelH-1,ox+panelW,oy+panelH,PANEL_BDR);
        g.fill(ox+1,oy+1,ox+panelW-1,oy+TITLE_H,PANEL_TITLE);
        g.drawString(font,"WarnGen",ox+5,oy+(TITLE_H-fh(font))/2,WHITE,false);

        int cbX=ox+panelW-13,cbY=oy+2;
        g.fill(cbX,cbY,cbX+10,cbY+10,0xFFCC2020); g.drawString(font,"\u00D7",cbX+2,cbY+1,WHITE,false);

        // Clip and render scrollable content - use SCREEN SPACE (unscaled) for scissor
        int contentLeft = (int)(panelX + CONTENT_X * PANEL_SCALE);
        int contentTop = (int)(panelY + TITLE_H * PANEL_SCALE);
        int contentW = (int)(panelW * PANEL_SCALE - 20);
        int contentH = (int)((panelH - TITLE_H - 20) * PANEL_SCALE);
        int contentRight = contentLeft + contentW;
        int contentBottom = contentTop + contentH;

        g.enableScissor(contentLeft, contentTop, contentRight, contentBottom);
        g.pose().pushPose();
        g.pose().translate(0, -scrollOffset, 0);

        int cy = (int)(contentTop / PANEL_SCALE) + 4;

        // Top sections (in order per Image 1)
        cy = renderTopToolsSection(g, font, ox, cy, panelW);
        cy = renderInstructionsSection(g, font, ox, cy, panelW); // Keep your existing instructions method!
        cy = renderRedrawSection(g, font, ox, cy, panelW);

        // Product type
        cy = renderProductTypeSection(g, font, ox, cy, panelW);

        // Time range
        cy = renderTimeRangeSection(g, font, ox, cy, panelW);

        // Unified dynamic options section
        cy = drawRightOptions(g, font, ox, cy, panelW);

        maxScroll = Math.max(0, cy - contentBottom);

        g.pose().popPose();
        g.disableScissor();

        // Scrollbar
        if (maxScroll > 0) {
            // 1. Define the track boundaries in local coordinates so it stays out of the header
            int trackTop = oy + TITLE_H;
            int trackBottom = oy + panelH - 20; // 20px padding so it doesn't hit the bottom buttons
            int trackHeight = trackBottom - trackTop;

            // 2. Calculate the height of the grey thumb
            int totalContentHeight = cy - trackTop;
            int scrollBarH = Math.max(10, (int)(((float)trackHeight / totalContentHeight) * trackHeight));

            // 3. Map the scroll offset to the track position
            float scrollPercentage = (float)scrollOffset / maxScroll;
            int scrollBarY = trackTop + (int)(scrollPercentage * (trackHeight - scrollBarH));

            // 4. Draw it!
            g.fill(ox + panelW - 8, scrollBarY, ox + panelW - 2, scrollBarY + scrollBarH, 0xFF888888);
        }

        // Bottom buttons (not scrolled)
        int btnY = oy + panelH - 16;
        flatBtn(g, font, ox+CONTENT_X, btnY, font.width("Create Text")+8, 12, "Create Text");
        flatBtn(g, font, ox+panelW-font.width("Close")-12, btnY, font.width("Close")+8, 12, "Close");

        g.pose().popPose();
    }

    private boolean flatBtnClick(GuiGraphics g, Font font, int x, int y, int w, int h, String label) {
        flatBtn(g, font, x, y, w, h, label);
        return false;  // Click handling happens in mouseClicked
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

    private void flatBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label, String id) {
        g.fill(x,y,x+w,y+h,PANEL_BG);
        g.fill(x,y,x+w,y+1,PANEL_BDR);g.fill(x,y,x+1,y+h,PANEL_BDR);
        g.fill(x+w-1,y,x+w,y+h,PANEL_BDR);g.fill(x,y+h-1,x+w,y+h,PANEL_BDR);
        g.drawString(font,label,x+3,y+(h-fh(font))/2,TEXT_NORMAL,false);
        checkboxPositions.put(id, new int[]{x, y, w, h});
    }

    private int renderTopToolsSection(GuiGraphics g, Font font, int ox, int cy, int panelW) {
        int cx = ox + CONTENT_X;

        // Define our three columns for the top row
        int col1 = cx;
        int col2 = cx + 100;
        int col3 = cx + 220;

        // Draw Headers
        g.drawString(font, "Reset Tracking", col1, cy, TEXT_NORMAL, false);
        g.drawString(font, "Track type", col2, cy, TEXT_NORMAL, false);
        g.drawString(font, "Edit", col3, cy, TEXT_NORMAL, false);

        int rowY = cy + fh(font) + 4;

        // The Reset button goes here
        flatBtn(g, font, col1, rowY, 60, 14, "Reset", "reset_tracking");

        // Column 2: Track Type Checkboxes
        drawCheckbox(g, font, col2, rowY, selectedTrackType == 0, "Single Storm", "track_0");
        drawCheckbox(g, font, col2, rowY + 14, selectedTrackType == 1, "Line of Storms", "track_1");

        // Column 3: Edit Mode Checkboxes
        drawCheckbox(g, font, col3, rowY, selectedEditMode == 0, "Box", "edit_0");
        drawCheckbox(g, font, col3, rowY + 14, selectedEditMode == 1, "Track", "edit_1");
        drawCheckbox(g, font, col3, rowY + 28, selectedEditMode == 2, "Box and Track", "edit_2");

        // Push Y coordinate down past the tallest column (Edit column is 3 items tall)
        cy = rowY + 42 + 8;
        sep(g, ox, cy);
        return cy + 4;
    }
    private int renderRedrawSection(GuiGraphics g, Font font, int ox, int cy, int panelW) {
        int cx = ox + CONTENT_X;

        // Header and right-aligned checkbox
        g.drawString(font, "Redraw Box on Screen from:", cx, cy, TEXT_NORMAL, false);
        drawCheckbox(g, font, ox + panelW - 140, cy, warnedAreaVisible, "Warned Area Visible", "warned_visible");

        cy += fh(font) + 6;

        // Calculate button widths dynamically based on text
        int b1w = font.width("Track") + 12;
        int b2w = font.width("Warned/Hatched Area") + 12;
        int b3w = font.width("Preset Threat Area") + 12;

        // Draw the 3 buttons horizontally using the updated code with IDs
        flatBtn(g, font, cx, cy, b1w, 14, "Track", "redraw_track");
        flatBtn(g, font, cx + b1w + 4, cy, b2w, 14, "Warned/Hatched Area", "redraw_hatched");
        flatBtnDisabled(g, font, cx + b1w + b2w + 8, cy, b3w, 14, "Preset Threat Area");

        cy += 18 + 4;
        sep(g, ox, cy);
        return cy + 4;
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

    private int renderProductTypeSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "Product type", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        String[] products = { "Tornado", "Severe Thunderstorm", "Special Weather Statement", "Flash Flood Warning", "Other:" };
        for (int i = 0; i < products.length; i++) {
            // Pass an ID here so it registers into checkboxPositions
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, products[i], "product_" + i);
            cy += fh(font) + 1;
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private void drawListOption(GuiGraphics g, Font font, int x, int y, int width, boolean selected, String text, String id) {
        int bgColor = selected ? LIST_SEL : PANEL_BG;
        int textColor = selected ? WHITE : TEXT_NORMAL;

        g.fill(x, y, x + width, y + fh(font) + 2, bgColor);
        g.drawString(font, text, x + 4, y, textColor, false);
        checkboxPositions.put(id, new int[]{x, y, width, fh(font) + 2});
    }

    private int drawRightOptions(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        int listWidth = pw - CONTENT_X - 10;
        int indentWidth = listWidth - SECTION_INDENT;

        if (selectedProduct == 0) {
            // ==========================================
            // TORNADO WARNING OPTIONS
            // ==========================================
            g.drawString(font, "BASIS FOR WARNING (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 0, "Radar indicated rotation", "basis_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedBasis == 1, "Observed tornado", "basis_1"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "TORNADO DAMAGE THREAT (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWind == 0, "Considerable", "wind_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedWind == 1, "Catastrophic (Tornado Emergency)", "wind_1"); cy += fh(font) + 2;

            cy += 4;
            g.drawString(font, "MAX HAIL SIZE (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 0, "Quarter (1\")", "hail_0"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 1, "Golf Ball (1 3/4\")", "hail_1"); cy += fh(font) + 2;
            drawListOption(g, font, cx, cy, listWidth, selectedHail == 2, "Baseball (2 3/4\")", "hail_2"); cy += fh(font) + 2;

        } else if (selectedProduct == 1) {
            // ==========================================
            // SEVERE THUNDERSTORM WARNING OPTIONS
            // ==========================================
            g.drawString(font, "BASIS FOR WARNING (CHOOSE 1)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;
            String[] basisOptions = { "Doppler radar indicated", "Trained spotters reported", "Law Enforcement Reported", "Emergency Management Reported", "Broadcast Media Reported", "Public reported" };
            for (int i = 0; i < basisOptions.length; i++) {
                drawListOption(g, font, cx, cy, listWidth, selectedBasis == i, basisOptions[i], "basis_" + i); cy += fh(font) + 2;
            }

            cy += 4;
            g.drawString(font, "THREAT (CHOOSE UP TO 1 EACH WIND/HAIL)", cx, cy, PANEL_TITLE, false);
            cy += fh(font) + 2;

            String[] winds = { "60 mph", "70 mph", "80 mph", "90 mph", "100 mph" };
            g.drawString(font, "Wind:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false); cy += fh(font) + 1;
            for (int i = 0; i < winds.length; i++) {
                drawListOption(g, font, cx + SECTION_INDENT + 12, cy, indentWidth - 12, selectedWind == i, winds[i], "wind_" + i); cy += fh(font) + 2;
            }

            cy += 2;
            String[] hail = { "Penny (1/2\")", "Nickel (7/8\")", "Quarter (1\")", "Half Dollar (1 1/4\")", "Ping Pong (1 1/2\")", "Golf Ball (1 3/4\")", "Two Inch", "Tennis Ball (2 1/2\")", "Baseball (2 3/4\")", "Three Inch", "Softball (3 3/4\")", "Grapefruit (4 1/2\")", "DVD Size (5\")" };
            g.drawString(font, "Hail:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false); cy += fh(font) + 1;
            for (int i = 0; i < hail.length; i++) {
                drawListOption(g, font, cx + SECTION_INDENT + 12, cy, indentWidth - 12, selectedHail == i, hail[i], "hail_" + i); cy += fh(font) + 2;
            }
        }

        // ==========================================
        // SHARED SECTIONS (Shown for both)
        // ==========================================
        cy += 4; sep(g, ox, cy); cy += 4;

        g.drawString(font, "SELECT FROM BELOW IF EITHER", cx, cy, PANEL_TITLE, false); cy += fh(font) + 3;
        g.drawString(font, "SEVERE HAIL OR WIND OBSERVED:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false); cy += fh(font) + 1;
        drawListOption(g, font, cx + SECTION_INDENT + 12, cy, indentWidth - 12, severeHailObserved, "Select for observed hail", "hail_observed"); cy += fh(font) + 2;
        drawListOption(g, font, cx + SECTION_INDENT + 12, cy, indentWidth - 12, severeWindObserved, "Select for observed wind", "wind_observed"); cy += fh(font) + 3;

        g.drawString(font, "TORNADO TAG:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false); cy += fh(font) + 1;
        drawListOption(g, font, cx + SECTION_INDENT + 12, cy, indentWidth - 12, tornadoTag, "SELECT FOR TORNADO...POSSIBLE TAG", "tornado_tag"); cy += fh(font) + 3;

        g.drawString(font, "ADDITIONAL REPORTS:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false); cy += fh(font) + 1;
        drawListOption(g, font, cx + SECTION_INDENT + 12, cy, indentWidth - 12, additionalReports, "Select to include additional hail and/or wind reports", "additional_reports"); cy += fh(font) + 3;

        sep(g, ox, cy); cy += 4;

        g.drawString(font, "LOCATIONS IMPACTED:", cx, cy, PANEL_TITLE, false); cy += fh(font) + 2;
        drawListOption(g, font, cx + SECTION_INDENT, cy, indentWidth, selectedLocations == 0, "Select for pathcast", "loc_0"); cy += fh(font) + 2;
        drawListOption(g, font, cx + SECTION_INDENT, cy, indentWidth, selectedLocations == 1, "Select for a list of cities", "loc_1"); cy += fh(font) + 2;
        drawListOption(g, font, cx + SECTION_INDENT, cy, indentWidth, selectedLocations == 2, "Special heads-up for large event/venue", "loc_2"); cy += fh(font) + 2;

        sep(g, ox, cy); cy += 4;

        g.drawString(font, "CALLS TO ACTION (CHOOSE 1 OR MORE)", cx, cy, PANEL_TITLE, false); cy += fh(font) + 2;
        String[] ctas = { "(B) Generic threat - standard CTA", "(B) Large Hail and Deadly Lightning", "(E) This is a dangerous storm (Large DESTRUCTIVE Hail)" }; // Keep your full list here
        for (int i = 0; i < ctas.length; i++) {
            // Notice this uses selectedCTAs.contains(i) so you can still multi-select them!
            drawListOption(g, font, cx + SECTION_INDENT, cy, indentWidth, selectedCTAs.contains(i), ctas[i], "cta_" + i); cy += fh(font) + 2;
        }

        cy += 4; sep(g, ox, cy); cy += 4;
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
        if (button == 2 && polyCreated && selectedEditMode != 1) {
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
        if (button == 0 && polyCreated && selectedEditMode != 1) {
            double hitRadius = VERTEX_HIT_RADIUS / radarZoom;
            for (int i = 0; i < polyVertexCount; i++) {
                if (Math.abs(worldX - polyXs[i]) <= hitRadius && Math.abs(worldY - polyYs[i]) <= hitRadius) {
                    draggingVertex = i;
                    return true;
                }
            }
        }

        if (open) {
            // Check if click is over close button
            if (hitPanel(screenX,screenY,panelW-13,2,10,10)) { open=false; return true; }

            double panelLX = toPanelLX(screenX);
            double panelLY = toPanelLY(screenY);

            // --- NEW RESIZE DETECTION ---
            if (panelLX >= panelW - RESIZE_MARGIN && panelLY >= panelH - RESIZE_MARGIN && panelLX <= panelW && panelLY <= panelH) {
                resizingPanel = true; resizeMode = 3; return true; // Bottom-Right Corner
            } else if (panelLX >= panelW - RESIZE_MARGIN && panelLX <= panelW && panelLY >= 0 && panelLY <= panelH) {
                resizingPanel = true; resizeMode = 1; return true; // Right Edge
            } else if (panelLY >= panelH - RESIZE_MARGIN && panelLY <= panelH && panelLX >= 0 && panelLX <= panelW) {
                resizingPanel = true; resizeMode = 2; return true; // Bottom Edge
            }

            // Check if click is over panel title bar (drag)
            if (hitPanel(screenX,screenY,0,0,panelW-26,TITLE_H)) {
                draggingPanel=true; dragOffX=(int)(screenX-panelX); dragOffY=(int)(screenY-panelY); return true;
            }

            // Only consume clicks that are WITHIN the panel bounds
            if (hitPanel(screenX,screenY,0,0,panelW,panelH)) {
                double absScrolledLX = screenX / PANEL_SCALE;
                double absScrolledLY = (screenY / PANEL_SCALE) + scrollOffset;

                for (java.util.Map.Entry<String, int[]> entry : checkboxPositions.entrySet()) {
                    String id = entry.getKey();
                    int[] pos = entry.getValue();
                    int cbX = pos[0], cbY = pos[1], cbW = pos[2], cbH = pos[3];

                    if (absScrolledLX >= cbX && absScrolledLX < cbX + cbW + 200 && absScrolledLY >= cbY && absScrolledLY < cbY + cbH + 5) {
                        if (id.startsWith("product_")) {
                            selectedProduct = Integer.parseInt(id.substring(8));
                            return true;
                        }

                        if (id.startsWith("basis_")) {
                            selectedBasis = Integer.parseInt(id.substring(6));
                            return true;
                        }
                        if (id.startsWith("wind_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            selectedWind = (selectedWind == idx) ? -1 : idx; // Click again to unselect
                            return true;
                        }
                        if (id.startsWith("hail_")) {
                            int idx = Integer.parseInt(id.substring(5));
                            selectedHail = (selectedHail == idx) ? -1 : idx;
                            return true;
                        }
                        if (id.startsWith("loc_")) {
                            selectedLocations = Integer.parseInt(id.substring(4));
                            return true;
                        }
                        if (id.equals("duration_dropdown_toggle")) {
                            durationDropdownOpen = !durationDropdownOpen; return true;
                        }
                        if (id.startsWith("duration_opt_")) {
                            warningDurationMinutes = Integer.parseInt(id.substring(13));
                            durationDropdownOpen = false;
                            if (phase >= 2) createPolygon();
                            return true;
                        }

                        if (id.equals("tornado_tag")) { tornadoTag = !tornadoTag; return true; }
                        if (id.equals("hail_observed")) { severeHailObserved = !severeHailObserved; return true; }
                        if (id.equals("wind_observed")) { severeWindObserved = !severeWindObserved; return true; }
                        if (id.equals("additional_reports")) { additionalReports = !additionalReports; return true; }
                        if (id.startsWith("cta_")) {
                            int idx = Integer.parseInt(id.substring(4));
                            if (selectedCTAs.contains(idx)) selectedCTAs.remove(idx);
                            else selectedCTAs.add(idx);
                            return true;
                        }
                        if (id.equals("report_law")) { reportToLaw = !reportToLaw; return true; }
                        if (id.startsWith("special_cta_")) {
                            int idx = Integer.parseInt(id.substring(12));
                            if (selectedSpecialCTAs.contains(idx)) selectedSpecialCTAs.remove(idx);
                            else selectedSpecialCTAs.add(idx);
                            return true;
                        }
                        if (id.startsWith("misc_cta_")) {
                            int idx = Integer.parseInt(id.substring(9));
                            if (selectedMiscCTAs.contains(idx)) selectedMiscCTAs.remove(idx);
                            else selectedMiscCTAs.add(idx);
                            return true;
                        }
                        if (id.equals("warned_area")) { warnedAreaVisible = !warnedAreaVisible; return true; }
                        if (id.equals("reset")) { resetState(); return true; }
                        if (id.equals("track_single")) { selectedTrackType = 0; return true; }
                        if (id.equals("track_line")) { selectedTrackType = 1; return true; }
                        if (id.equals("edit_box")) { selectedEditMode = 0; return true; }
                        if (id.equals("edit_track")) { selectedEditMode = 1; return true; }
                        if (id.equals("edit_both")) { selectedEditMode = 2; return true; }
                        if (id.equals("redraw_box")) { if (phase >= 2) createPolygon(); return true; }
                        if (id.equals("track_btn")) { if (phase >= 2) createPolygon(); return true; }
                        if (id.equals("preset_threat")) { return true; }
                    }
                }
                return true;
            }
        }

        // Dot drag - WORLD COORDINATES
        double hitRadius = 15 / radarZoom;
        if (selectedEditMode != 0 && Math.abs(worldX - activeDotX()) <= hitRadius && Math.abs(worldY - activeDotY()) <= hitRadius) {
            draggingDotIdx = 0;
            return true;
        }

        // WarnGen toolbar button
        if (inRect(screenX,screenY,tbBtnX,tbBtnY,tbBtnW,tbBtnH)) { toggleOpen(); return true; }

        return false;
    }

    public boolean mouseDraggedPanel(double screenX, double screenY, int sw, int sh) {
        if (resizingPanel) {
            double panelLX = toPanelLX(screenX);
            double panelLY = toPanelLY(screenY);

            // Apply limits so the panel doesn't invert or become completely unusable
            if (resizeMode == 1 || resizeMode == 3) {
                panelW = (int) Math.max(300, panelLX);
            }
            if (resizeMode == 2 || resizeMode == 3) {
                panelH = (int) Math.max(400, panelLY);
            }
            return true;
        }

        if (draggingPanel) {
            panelX=(int)(screenX-dragOffX); panelY=(int)(screenY-dragOffY);
            panelX=Math.clamp(panelX,0,(int)(sw - panelW*PANEL_SCALE));
            panelY=Math.clamp(panelY,0,(int)(sh - panelH*PANEL_SCALE));
            return true;
        }
        return false;
    }

    public boolean mouseDragged(Font font, double screenX, double screenY, int sw, int sh) {
        double wx = screenToWorldX(screenX);
        double wy = screenToWorldY(screenY);

        // --- STEP 3: SCROLLBAR DRAGGING ---
        // 1. Convert screen coordinates to the panel's scaled coordinate space
        int lx = (int)(screenX / PANEL_SCALE);
        int ly = (int)(screenY / PANEL_SCALE);
        int ox = (int)(panelX / PANEL_SCALE);
        int oy = (int)(panelY / PANEL_SCALE);

        // 2. Define the scrollbar hitbox (made slightly wider than 6px so it's easier to grab)
        // 2. Define the scrollbar hitbox
        int scrollbarLeft = ox + panelW - 14;
        int scrollbarRight = ox + panelW - 4;
        int trackTop = oy + TITLE_H;
        int trackBottom = oy + panelH - 20;

        // 3. Check if we are interacting with the scrollbar
        if (lx >= scrollbarLeft && lx <= scrollbarRight && ly >= trackTop && ly <= trackBottom) {
            int trackHeight = trackBottom - trackTop;

            // Calculate percentage based on mouse Y position
            float dragPercentage = (float) (ly - trackTop) / trackHeight;

            // Clamp it between 0.0 (top) and 1.0 (bottom)
            dragPercentage = Math.max(0.0f, Math.min(1.0f, dragPercentage));

            // Update the scroll offset
            scrollOffset = (int) (dragPercentage * maxScroll);
            return true; // Stop processing other drags
        }
        // -----------------------------------

        // Let the panel dragging/resizing handle it first (if not grabbing scrollbar)
        if (mouseDraggedPanel(screenX, screenY, sw, sh)) {
            return true;
        }

        // Polygon vertex dragging
        if (draggingVertex >= 0 && polyCreated) {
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

    public void mouseReleased() {
        if (draggingDotIdx==0 && phase==0) {
            dotAX=freeDotX; dotAY=freeDotY; dotAFrame=currentFrame; phase=1;
            prevFrame();
        } else if (draggingDotIdx==0 && phase==2) {
            dispVelX=velX; dispVelY=velY;
            dispDotAX=dotAX; dispDotAY=dotAY; dispDotAFrame=dotAFrame;

            if (selectedTrackType == 1 && !polyCreated) {
                phase = 3; // Line of storms width setting
                freeDotX = dotAX + POLY_HALF_W_START;
                freeDotY = dotAY;
                currentFrame = dotAFrame;
            } else {
                if (!polyCreated) createPolygon();
                currentFrame = dotAFrame;
            }
        } else if (draggingDotIdx==0 && phase==3) {
            lineHalfWidth = Math.hypot(freeDotX - dotAX, freeDotY - dotAY);
            createPolygon();
            phase = 4; // Done
        }
        draggingPanel=false; draggingDotIdx=-1; draggingVertex=-1;
        resizingPanel = false;
    }

    private void createPolygon() {
        if (velX == 0 && velY == 0) return;
        int framesUntilExpiry = warningDurationMinutes * 2;
        double velDist = Math.sqrt(velX * velX + velY * velY);
        double polyLength = velDist * framesUntilExpiry;
        double dist = Math.sqrt(velX * velX + velY * velY);
        double nx = velX / dist, ny = velY / dist;
        double perpX = -ny, perpY = nx;
        double pixelAhead = Math.max(velDist * 0.5, polyLength * 0.05);

        double sx = dotAX, sy = dotAY;
        double ex = dotAX + nx * (polyLength + pixelAhead), ey = dotAY + ny * (polyLength + pixelAhead);

        // Apply custom width if Line of Storms, else default
        double startWidth = (selectedTrackType == 1) ? lineHalfWidth : POLY_HALF_W_START;

        polyXs[0] = sx + perpX * startWidth; polyYs[0] = sy + perpY * startWidth;
        polyXs[1] = ex + perpX * POLY_HALF_W_END;   polyYs[1] = ey + perpY * POLY_HALF_W_END;
        polyXs[2] = ex - perpX * POLY_HALF_W_END;   polyYs[2] = ey - perpY * POLY_HALF_W_END;
        polyXs[3] = sx - perpX * startWidth; polyYs[3] = sy - perpY * startWidth;

        polyVertexCount = 4;
        polyCreated = true;
        dispVelX = velX; dispVelY = velY;
        dispDotAX = dotAX; dispDotAY = dotAY; dispDotAFrame = dotAFrame;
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

    private void sep(GuiGraphics g,int ox,int cy){g.fill(ox+2,cy,ox+panelW-2,cy+1,PANEL_SEP);}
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

    private void flatBtnDisabled(GuiGraphics g, Font font, int x, int y, int w, int h, String label) {
        g.fill(x,y,x+w,y+h,PANEL_BG);
        g.fill(x,y,x+w,y+1,PANEL_BDR);g.fill(x,y,x+1,y+h,PANEL_BDR);
        g.fill(x+w-1,y,x+w,y+h,PANEL_BDR);g.fill(x,y+h-1,x+w,y+h,PANEL_BDR);
        g.drawString(font,label,x+3,y+(h-fh(font))/2,TEXT_GRAY,false);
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