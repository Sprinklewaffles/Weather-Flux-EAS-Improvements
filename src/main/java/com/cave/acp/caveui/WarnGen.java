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
    private static final double POLY_HALF_W_START      = 15.0;
    private static final double POLY_HALF_W_END        = 28.0;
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
    private int     warningDurationMinutes = 1;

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

    public void init(int screenWidth, int screenHeight, int topOffset) {
        initW = screenWidth; initH = screenHeight; initTopOffset = topOffset;
        freeDotX = 0;
        freeDotY = 0;
        panelY   = topOffset + 4;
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
        double cx = activeDotX(), cy = activeDotY();
        int r = 3;
        int ix = (int)cx, iy = (int)cy;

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
        int framesUntilExpiry = (int)(warningDurationMinutes * 60.0 / FRAME_INTERVAL_SECONDS);
        double dist = Math.sqrt(dispVelX*dispVelX + dispVelY*dispVelY);
        double nx = dispVelX/dist, ny = dispVelY/dist;
        double perpX = -ny, perpY = nx;
        int expFrame = dispDotAFrame + framesUntilExpiry;

        drawLine(g, (int)dpX(1), (int)dpY(1), (int)dpX(expFrame), (int)dpY(expFrame), WHITE);

        for (int f = 1; f <= expFrame; f++) {
            double hx = dpX(f), hy = dpY(f);
            if (Math.abs(hx) > 20000 || Math.abs(hy) > 20000) continue;
            drawLine(g, (int)(hx-perpX*5), (int)(hy-perpY*5), (int)(hx+perpX*5), (int)(hy+perpY*5), WHITE);
        }

        int tipX=(int)dpX(expFrame), tipY=(int)dpY(expFrame);
        double bx=tipX-nx*10, by2=tipY-ny*10;
        drawLine(g, tipX, tipY, (int)(bx+perpX*6), (int)(by2+perpY*6), WHITE);
        drawLine(g, tipX, tipY, (int)(bx-perpX*6), (int)(by2-perpY*6), WHITE);
        drawLine(g, (int)(bx+perpX*6), (int)(by2+perpY*6), (int)(bx-perpX*6), (int)(by2-perpY*6), WHITE);

        if (polyCreated) {
            if (warnedAreaVisible) renderPolygonDots(g);
            for (int i=0; i<polyVertexCount; i++) {
                int next=(i+1)%polyVertexCount;
                drawLine(g, (int)polyXs[i], (int)polyYs[i], (int)polyXs[next], (int)polyYs[next], WHITE);
            }
            for (int i=0; i<polyVertexCount; i++) drawVertexTriangle(g, (int)polyXs[i], (int)polyYs[i]);
        }
    }

    private void renderPolygonDots(GuiGraphics g) {
        int minX=(int)Integer.MAX_VALUE, maxX=(int)Integer.MIN_VALUE;
        int minY=(int)Integer.MAX_VALUE, maxY=(int)Integer.MIN_VALUE;
        for (int i=0; i<polyVertexCount; i++) {
            minX=(int)Math.min(minX,(int)polyXs[i]); maxX=(int)Math.max(maxX,(int)polyXs[i]);
            minY=(int)Math.min(minY,(int)polyYs[i]); maxY=(int)Math.max(maxY,(int)polyYs[i]);
        }
        for (int y=minY; y<=maxY; y+=DOT_SPACING)
            for (int x=minX; x<=maxX; x+=DOT_SPACING)
                if (pointInPolygon(x, y)) g.fill(x, y, x+1, y+1, WHITE);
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

        // Clip and render scrollable content
        int contentTop = oy + TITLE_H;
        int contentH = PANEL_H - TITLE_H - 20;
        int contentBottom = contentTop + contentH;

        g.enableScissor((ox)*2, (contentTop)*2, (ox+PANEL_W)*2, (contentBottom)*2);
        g.pose().pushPose();
        g.pose().translate(0, -scrollOffset, 0);

        int cy = contentTop + 4;
        cy = renderProductTypeSection(g, font, ox, cy, PANEL_W);
        if (selectedProduct == 0) { // Tornado
            cy = renderTypeofWarningSection0(g, font, ox, cy, PANEL_W);
            cy = renderBasisForWarningSection0(g, font, ox, cy, PANEL_W);
            cy = renderSelectHailSection(g, font, ox, cy, PANEL_W);
            cy = renderLocationsSection(g, font, ox, cy, PANEL_W);
            cy = renderCTASection(g, font, ox, cy, PANEL_W);
        }
        if (selectedProduct == 1) { // Severe Thunderstorm
            cy = renderBasisForWarningSection1(g, font, ox, cy, PANEL_W);
            cy = renderThreatSection(g, font, ox, cy, PANEL_W);
            cy = renderSelectBelowSection(g, font, ox, cy, PANEL_W);
            cy = renderLocationsSection(g, font, ox, cy, PANEL_W);
            cy = renderCTASection(g, font, ox, cy, PANEL_W);
        }
        if (selectedProduct == 2) { // Special Weather Statement
            cy = renderThreatSection(g, font, ox, cy, PANEL_W);
            cy = renderBasisForWarningSection2(g, font, ox, cy, PANEL_W);
            cy = renderSelectBelowSection(g, font, ox, cy, PANEL_W);
            cy = renderLocationsSection(g, font, ox, cy, PANEL_W);
            cy = renderCTASection(g, font, ox, cy, PANEL_W);
        }
        if (selectedProduct == 3) { // Flash Flood
            cy = renderTypeofWarningSection3(g, font, ox, cy, PANEL_W);
            cy = renderSelectBelowSection(g, font, ox, cy, PANEL_W);
            cy = renderLocationsSection(g, font, ox, cy, PANEL_W);
            cy = renderCTASection(g, font, ox, cy, PANEL_W);
        }
        if (selectedProduct == 4) { // Other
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

    private int renderSelectHailSection(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "SELECT HAIL THREAT", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        cy += 2;
        String[] hail = { "NO HAIL", "Small", "Quarter (1\")", "Half Dollar (1 1/4\")",
                "Ping Pong (1 1/2\")", "Golf Ball (1 3/4\")", "Two Inch", "Tennis Ball (2 1/2\")",
                "Baseball (2 3/4\")", "Three Inch", "Softball (3 3/4\")", "Grapefruit (4 1/2\")", "DVD (5\")" };
        g.drawString(font, "Hail:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        for (int i = 0; i < hail.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedThreats.contains(1000 + i), hail[i]);
            cy += fh(font) + 1;
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderBasisForWarningSection0(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "BASIS FOR WARNING", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        String[] basis = { "Doppler radar indicated", "Squall line w/ embedded tornadoes", "Radar confirmed tornado (TDS sig - OBSERVED Tag)", "Trained weather spotters reported a tornado", "Law enforcement reported a tornado", "Emergency management reported a tornado", "Broadcast Media reported a tornado", "Public reported a tornado", "Waterspout moving onshore", "Spotters reported a funnel cloud" };
        for (int i = 0; i < basis.length; i++) {
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, basis[i]);
            cy += fh(font) + 1;
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderBasisForWarningSection1(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "BASIS FOR WARNING", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        String[] basis = { "Doppler radar indicated", "Trained spotters reported", "Law Enforcement Reported", "Emergency Management Reported", "Broadcast Media Reported", "Public reported" };
        for (int i = 0; i < basis.length; i++) {
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, basis[i]);
            cy += fh(font) + 1;
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderBasisForWarningSection2(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "BASIS FOR WARNING", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        String[] basis = { "Doppler radar indicated", "Trained spotters reported", "Law Enforcement Reported", "Emergency Management Reported", "Broadcast Media Reported", "Public reported", "Amateur Radio Operators Reported" };
        for (int i = 0; i < basis.length; i++) {
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, basis[i]);
            cy += fh(font) + 1;
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderBasisForWarningSection3(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "SOURCE", cx, cy, TEXT_NORMAL, false);
        cy += fh(font) + 2;
        String[] basis = { "Doppler radar indicated", "Doppler radar and automated gauges", "Trained spotters reported", "Law Enforcement Reported", "Emergency Management Reported", "Satellite estimates", "Satellite estimates and automated gauges", "Gauge reports" };
        for (int i = 0; i < basis.length; i++) {
            drawRadio(g, font, cx + 4, cy + 4, selectedProduct == i, basis[i]);
            cy += fh(font) + 1;
        }
        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderTypeofWarningSection0(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "TYPE OF WARNING", cx, cy, PANEL_TITLE, false);
        cy += fh(font) + 3;

        String[] warningType = { "TORNADO EMERGENCY! With approved usage through shift supervisor.", "PDS TORNADO TAG", "BASE TORNADO WARNING", "LANDSPOUT/VERY WEAK TORNADO" };
        cy += fh(font) + 1;
        for (int i = 0; i < warningType.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedThreats.contains(i), warningType[i]);
            cy += fh(font) + 1;
        }

        cy += 3;
        sep(g, ox, cy);
        cy += 4;
        return cy;
    }

    private int renderTypeofWarningSection3(GuiGraphics g, Font font, int ox, int cy, int pw) {
        int cx = ox + CONTENT_X;
        g.drawString(font, "TYPE OF WARNING", cx, cy, PANEL_TITLE, false);
        cy += fh(font) + 3;

        String[] warningType = { "FLASH FLOOD EMERGENCY/CATASTROPHIC FLOODING", "CONSIDERABLE FLASH FLOODING", "Base flash flooding" };
        cy += fh(font) + 1;
        for (int i = 0; i < warningType.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedThreats.contains(i), warningType[i]);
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
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedThreats.contains(i), winds[i]);
            cy += fh(font) + 1;
        }

        cy += 2;
        String[] hail = { "Penny (1/2\")", "Nickel (7/8\")", "Quarter (1\")", "Half Dollar (1 1/4\")",
                "Ping Pong (1 1/2\")", "Golf Ball (1 3/4\")", "Two Inch", "Tennis Ball (2 1/2\")",
                "Baseball (2 3/4\")", "Three Inch", "Softball (3 3/4\")", "Grapefruit (4 1/2\")", "DVD Size (5\")" };
        g.drawString(font, "Hail:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        for (int i = 0; i < hail.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedThreats.contains(1000 + i), hail[i]);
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
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, severeHailObserved, "Select for observed hail");
        cy += fh(font) + 1;
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, severeWindObserved, "Select for observed wind");
        cy += fh(font) + 3;

        g.drawString(font, "TORNADO TAG:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, tornadoTag, "SELECT FOR TORNADO...POSSIBLE TAG");
        cy += fh(font) + 3;

        g.drawString(font, "ADDITIONAL REPORTS:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;
        drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, additionalReports, "Select to include additional hail and/or wind reports");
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
            drawCheckbox(g, font, cx + SECTION_INDENT + 4, cy, selectedCTAs.contains(i), ctas[i]);
            cy += fh(font) + 1;
        }

        drawCheckbox(g, font, cx + SECTION_INDENT + 4, cy, reportToLaw, "Report Svr Wx to Law Enforcement Agency");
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
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedSpecialCTAs.contains(i), specialCTAs[i]);
            cy += fh(font) + 1;
        }

        cy += 2;
        g.drawString(font, "MISCELLANEOUS CALLS TO ACTION:", cx + SECTION_INDENT, cy, TEXT_NORMAL, false);
        cy += fh(font) + 1;

        String[] miscCTAs = { "Lightning in addition to hail/winds", "Over Lake - Boaters seek shelter", "Torrential rainfall" };
        for (int i = 0; i < miscCTAs.length; i++) {
            drawCheckbox(g, font, cx + SECTION_INDENT + 12, cy, selectedMiscCTAs.contains(i), miscCTAs[i]);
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
        String s="Warngen";
        g.drawString(font,s,(int)((sw-4)/PANEL_SCALE)-font.width(s),(int)((sh-fh(font)-2)/PANEL_SCALE),WHITE,false);
        g.pose().popPose();
    }

    // ===== INPUT =====
    public boolean mouseClicked(Font font, double screenX, double screenY, double worldX, double worldY,
                                int button, int sw, int sh) {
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

        if (open) {
            // Check if click is over close button
            if (hitPanel(screenX,screenY,PANEL_W-13,2,10,10)) { open=false; return true; }
            // Check if click is over panel title bar (drag)
            if (hitPanel(screenX,screenY,0,0,PANEL_W-26,TITLE_H)) {
                draggingPanel=true; dragOffX=(int)(screenX-panelX); dragOffY=(int)(screenY-panelY); return true;
            }
            // Consume all clicks within panel bounds
            if (hitPanel(screenX,screenY,0,0,PANEL_W,PANEL_H)) return true;
        }

        // Polygon vertex drag
        if (polyCreated) {
            for (int i=0;i<polyVertexCount;i++) {
                if (Math.abs(worldX-polyXs[i])<=VERTEX_HIT_RADIUS && Math.abs(worldY-polyYs[i])<=VERTEX_HIT_RADIUS) {
                    draggingVertex=i; return true;
                }
            }
        }

        // Dot drag - WORLD COORDINATES
        if (Math.abs(worldX-activeDotX())<=10 && Math.abs(worldY-activeDotY())<=10) {
            draggingDotIdx=0; return true;
        }

        // WarnGen toolbar button
        if (inRect(screenX,screenY,tbBtnX,tbBtnY,tbBtnW,tbBtnH)) { toggleOpen(); return true; }

        return false;
    }

    public boolean mouseDragged(Font font, double worldX, double worldY, int sw, int sh) {
        if (draggingVertex >= 0) {
            polyXs[draggingVertex]=worldX; polyYs[draggingVertex]=worldY; return true;
        }
        if (draggingDotIdx == 0) {
            switch (phase) {
                case 1 -> {
                    if (currentFrame != dotAFrame) {
                        dotBX=worldX; dotBY=worldY; dotBFrame=currentFrame; updateVelocity(); phase=2;
                    } else { dotAX=worldX; dotAY=worldY; }
                }
                case 2 -> {
                    if (currentFrame==dotAFrame) { dotAX=worldX; dotAY=worldY; updateVelocity(); }
                    else { dotBX=worldX; dotBY=worldY; dotBFrame=currentFrame; updateVelocity(); }
                }
                default -> { freeDotX=worldX; freeDotY=worldY; }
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
        if (velX==0&&velY==0) return;
        int framesUntilExpiry=(int)(warningDurationMinutes*60.0/FRAME_INTERVAL_SECONDS);
        double velDist=Math.sqrt(velX*velX+velY*velY);
        double polyLength=velDist*framesUntilExpiry;
        double dist=Math.sqrt(velX*velX+velY*velY);
        double nx=velX/dist, ny=velY/dist;
        double perpX=-ny, perpY=nx;
        double pixelAhead = Math.max(velDist*0.5, polyLength*0.05);
        double sx = dotAX, sy = dotAY;
        double ex = dotAX + nx*(polyLength+pixelAhead), ey = dotAY + ny*(polyLength+pixelAhead);
        polyXs[0]=sx+perpX*POLY_HALF_W_START; polyYs[0]=sy+perpY*POLY_HALF_W_START;
        polyXs[1]=ex+perpX*POLY_HALF_W_END;   polyYs[1]=ey+perpY*POLY_HALF_W_END;
        polyXs[2]=ex-perpX*POLY_HALF_W_END;   polyYs[2]=ey-perpY*POLY_HALF_W_END;
        polyXs[3]=sx-perpX*POLY_HALF_W_START; polyYs[3]=sy-perpY*POLY_HALF_W_START;
        polyVertexCount=4; polyCreated=true;
        dispVelX=velX; dispVelY=velY; dispDotAX=dotAX; dispDotAY=dotAY; dispDotAFrame=dotAFrame;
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
    private double toPanelLX(double sx){return (sx-panelX)/PANEL_SCALE;}
    private double toPanelLY(double sy){return (sy-panelY)/PANEL_SCALE;}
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
    private void drawRadio(GuiGraphics g,Font font,int cx,int cy,boolean sel,String label){
        g.fill(cx-3,cy-3,cx+3,cy+3,PANEL_BDR);g.fill(cx-2,cy-2,cx+2,cy+2,WHITE);
        if(sel)g.fill(cx-1,cy-1,cx+1,cy+1,TEXT_NORMAL);
        g.drawString(font,label,cx+5,cy-fh(font)/2,TEXT_NORMAL,false);
    }
    private void drawCheckbox(GuiGraphics g,Font font,int x,int y,boolean checked,String label){
        g.fill(x,y,x+8,y+8,PANEL_BDR);g.fill(x+1,y+1,x+7,y+7,WHITE);
        if(checked)g.drawString(font,"\u2713",x+1,y,TEXT_NORMAL,false);
        g.drawString(font,label,x+11,y,TEXT_NORMAL,false);
    }
    private int fh(Font font){return font.lineHeight;}
}