package com.cave.acp.caveui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class WarnGen {

    // ── Scales / colors ───────────────────────────────────
    private static final float  PANEL_SCALE   = 0.75f;
    private static final int    TEXT_NORMAL   = 0xFF000000;
    private static final int    TEXT_GRAY     = 0xFF888888;
    private static final int    PANEL_BG      = 0xFFF0F0F0;
    private static final int    PANEL_TITLE   = 0xFF1A538B;
    private static final int    PANEL_SEP     = 0xFFCCCCCC;
    private static final int    PANEL_BDR     = 0xFF999999;
    private static final int    LIST_SEL      = 0xFF3B78D4;
    private static final int    WHITE         = 0xFFFFFFFF;

    // ── Panel layout ──────────────────────────────────────
    private static final int PANEL_W   = 280;
    private static final int TITLE_H   = 14;
    private static final int TRACK_X   = 99;
    private static final int EDIT_X    = 185;
    private static final int CONTENT_X = 4;

    // ── Warning / frame timing ────────────────────────────
    private static final double FRAME_INTERVAL_SECONDS  = 30.0;

    // ── Polygon half-widths (pixels) ─────────────────────
    private static final double POLY_HALF_W_START = 12.0;
    private static final double POLY_HALF_W_END   = 35.0;

    // ── Panel content arrays ──────────────────────────────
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

    // // ── Time range dropdown options ──────────────────────────────
    private final String[] TIME_RANGES = {
            "1 min",
            "2 min",
            "3 min",
            "4 min",
            "5 min"
    };

    private int selectedTimeRange = 0;
    private boolean timeDropdownOpen = false;

    private int warningDurationMinutes = 1;

    private int plTimeButtonY;
    private int plTimeButtonX;
    private int plTimeButtonDrawY;

    // ── Frame state ───────────────────────────────────────
    private int currentFrame = 12;
    private int totalFrames  = 12;

    // ── Panel UI state ────────────────────────────────────
    private boolean open          = false;
    private int     panelX        = 10;
    private int     panelY        = 50;
    private boolean draggingPanel = false;
    private int     dragOffX, dragOffY;

    private int     trackType         = 0;
    private int     editType          = 2;
    private boolean warnedAreaVisible = true;
    private int     selectedBasis     = 0;
    private int     selectedProduct   = 1;

    // Stored layout Y positions for click detection
    private int plResetBtnY;
    private int plTrackY0, plTrackY1;
    private int plEditY0, plEditY1, plEditY2;
    private int plWarnedCheckY;
    private final int[] plProductY = new int[PRODUCT_TYPES.length];
    private int plBasisStartY;
    private int plCreateBtnY, plCloseBtnBottomY;

    // ── Dot / vector state ────────────────────────────────
    // Phase 0: no dot placed — free dot at screen centre
    // Phase 1: dotA placed, waiting for dotB on another frame
    // Phase 2: both placed — full vector + polygon shown
    private int phase = 0;

    private int freeDotX, freeDotY;   // pre-placement dot

    private int dotAX, dotAY;         // first placement
    private int dotAFrame = -1;

    private int dotBX, dotBY;         // second placement
    private int dotBFrame = -1;

    private double velX = 0, velY = 0; // pixels per frame

    // -1 = none, 0 = free/A, 1 = B
    private int draggingDotIdx = -1;

    // ── Toolbar WarnGen button bounds (screen coords) ─────
    private int tbBtnX, tbBtnY, tbBtnW, tbBtnH;

    // ── Frame nav button bounds (screen coords) ───────────
    // set by caveui after rendering toolbar
    // (We expose setters so caveui can register them)
    private int btnFirstX, btnFirstY, btnFirstW, btnFirstH;
    private int btnPrevX,  btnPrevY,  btnPrevW,  btnPrevH;
    private int btnNextX,  btnNextY,  btnNextW,  btnNextH;
    private int btnLastX,  btnLastY,  btnLastW,  btnLastH;

    // Lines of tstm
    private int lineStartX, lineStartY;
    private int lineEndX, lineEndY;

    // ─────────────────────────────────────────────────────
    //  PUBLIC API
    // ─────────────────────────────────────────────────────

    public void init(int screenWidth, int screenHeight, int topOffset) {
        freeDotX = screenWidth  / 2;
        freeDotY = (screenHeight + topOffset) / 2;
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

    // Called by caveui to register frame nav button bounds
    public void setFrameNavBounds(
            int fx, int fy, int fw, int fh,
            int px, int py, int pw, int ph,
            int nx, int ny, int nw, int nh,
            int lx, int ly, int lw, int lh) {
        btnFirstX=fx; btnFirstY=fy; btnFirstW=fw; btnFirstH=fh;
        btnPrevX=px;  btnPrevY=py;  btnPrevW=pw;  btnPrevH=ph;
        btnNextX=nx;  btnNextY=ny;  btnNextW=nw;  btnNextH=nh;
        btnLastX=lx;  btnLastY=ly;  btnLastW=lw;  btnLastH=lh;
    }

    // ─────────────────────────────────────────────────────
    //  RENDER
    // ─────────────────────────────────────────────────────

    public void render(GuiGraphics g, Font font,
                       int mouseX, int mouseY,
                       int screenWidth, int screenHeight) {
        if (open || phase >= 1) renderDot(g, font, screenWidth, screenHeight);
        if (phase == 2) renderVector(g, screenWidth, screenHeight);
        if (open)       renderPanel(g, font, mouseX, mouseY, screenWidth, screenHeight);
        if (hasStatus()) renderBottomStatus(g, font, screenWidth, screenHeight);
    }

    // ── WarnGen toolbar button ─────────────────────────
    public int renderToolbarButton(GuiGraphics g, Font font,
                                   int x, int y, int height,
                                   double mouseX, double mouseY,
                                   float toolbarScale) {
        int w  = font.width("WarnGen") + 8;
        int h  = height - 4;
        int by = y + 2;
        boolean hov = mouseX >= x && mouseX < x + w && mouseY >= by && mouseY < by + h;

        g.fill(x, by, x + w, by + h, 0xFFFFFF00);
        g.drawString(font, "WarnGen", x + 4, by + (h - fh(font)) / 2, 0xFF000000, false);
        if (hov) {
            g.fill(x-2, by-2, x+w+2, by-1,   0xFF00CCCC);
            g.fill(x-2, by+h+1, x+w+2, by+h+2, 0xFF00CCCC);
            g.fill(x-2, by-2, x-1, by+h+2,   0xFF00CCCC);
            g.fill(x+w+1, by-2, x+w+2, by+h+2, 0xFF00CCCC);
        }
        tbBtnX = (int)(x  * toolbarScale);
        tbBtnY = (int)(by * toolbarScale);
        tbBtnW = (int)(w  * toolbarScale);
        tbBtnH = (int)(h  * toolbarScale);
        return x + w + 6;
    }

    // ─────────────────────────────────────────────────────
    //  DOT RENDERING
    // ─────────────────────────────────────────────────────

    private void renderDot(GuiGraphics g, Font font, int sw, int sh) {
        int cx = activeDotX();
        int cy = activeDotY();

        // White filled square (approximates circle at small size)
        int r = 3;
        g.fill(cx-r, cy-r, cx+r, cy+r, WHITE);
        // Clip corners
        g.fill(cx-r, cy-r, cx-r+1, cy-r+1, 0x00000000);
        g.fill(cx+r-1, cy-r, cx+r, cy-r+1, 0x00000000);
        g.fill(cx-r, cy+r-1, cx-r+1, cy+r, 0x00000000);
        g.fill(cx+r-1, cy+r-1, cx+r, cy+r, 0x00000000);

        // Ring only when panel open
        if (open) {
            int rr = 7;
            g.fill(cx-rr, cy-rr, cx+rr, cy-rr+1, WHITE);
            g.fill(cx-rr, cy+rr-1, cx+rr, cy+rr, WHITE);
            g.fill(cx-rr, cy-rr, cx-rr+1, cy+rr, WHITE);
            g.fill(cx+rr-1, cy-rr, cx+rr, cy+rr, WHITE);
        }

        // Label
        String label = phase == 1
                ? "Drag me to storm again on another frame"
                : "Drag me to storm";

        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);
        int lx = (int)((cx + 10) / PANEL_SCALE);
        int ly = (int)((cy - fh(font) / 2f) / PANEL_SCALE);
        g.drawString(font, label, lx, ly, WHITE, false);
        g.pose().popPose();
    }

    // ─────────────────────────────────────────────────────
    //  VECTOR + POLYGON RENDERING
    // ─────────────────────────────────────────────────────

    private void renderVector(GuiGraphics g, int sw, int sh) {
    if (velX == 0 && velY == 0) return;

    int framesUntilExpiry =
        (int)(warningDurationMinutes * 60.0 / FRAME_INTERVAL_SECONDS);

        double dist = Math.sqrt(velX * velX + velY * velY);
        double nx = velX / dist; // unit direction
        double ny = velY / dist;
        double px = -ny;         // perpendicular
        double py = nx;

        int expFrame = dotAFrame + framesUntilExpiry;

        // ── Main vector line: frame 1 → expiration ────────
        int lineX0 = (int) posXAtFrame(1);
        int lineY0 = (int) posYAtFrame(1);
        int lineX1 = (int) posXAtFrame(expFrame);
        int lineY1 = (int) posYAtFrame(expFrame);
        drawLine(g, lineX0, lineY0, lineX1, lineY1, WHITE, sw, sh);

        // ── Hash marks at every frame ─────────────────────
        for (int f = 1; f <= expFrame; f++) {
            double hx = posXAtFrame(f);
            double hy = posYAtFrame(f);
            if (hx < -50 || hx > sw + 50 || hy < -50 || hy > sh + 50) continue;
            int hashLen = 5;
            drawLine(g,
                    (int) (hx - px * hashLen), (int) (hy - py * hashLen),
                    (int) (hx + px * hashLen), (int) (hy + py * hashLen),
                    WHITE, sw, sh);
        }

        // ── Arrowhead at expiration ───────────────────────
        int tipX = (int) posXAtFrame(expFrame);
        int tipY = (int) posYAtFrame(expFrame);
        double arrowLen = 10;
        double arrowWing = 6;
        double baseX = tipX - nx * arrowLen;
        double baseY = tipY - ny * arrowLen;
        drawLine(g, tipX, tipY, (int) (baseX + px * arrowWing), (int) (baseY + py * arrowWing), WHITE, sw, sh);
        drawLine(g, tipX, tipY, (int) (baseX - px * arrowWing), (int) (baseY - py * arrowWing), WHITE, sw, sh);
        drawLine(g, (int) (baseX + px * arrowWing), (int) (baseY + py * arrowWing),
            (int) (baseX - px * arrowWing), (int) (baseY - py * arrowWing), WHITE, sw, sh);

        // ── Polygon (cone) ────────────────────────────────
        int polyStartFrame = Math.max(dotAFrame - 1, 1);
        double sx = posXAtFrame(polyStartFrame), sy2 = posYAtFrame(polyStartFrame);
        double ex = posXAtFrame(expFrame), ey = posYAtFrame(expFrame);

        int[] xs = {
                (int) (sx + px * POLY_HALF_W_START),
                (int) (sx - px * POLY_HALF_W_START),
                (int) (ex - px * POLY_HALF_W_END),
                (int) (ex + px * POLY_HALF_W_END)
        };
        int[] ys = {
            (int) (sy2 + py * POLY_HALF_W_START),
            (int) (sy2 - py * POLY_HALF_W_START),
            (int) (ey - py * POLY_HALF_W_END),
            (int) (ey + py * POLY_HALF_W_END)
        };

        drawLine(g, xs[0], ys[0], xs[3], ys[3], WHITE, sw, sh);
        drawLine(g, xs[3], ys[3], xs[2], ys[2], WHITE, sw, sh);
        drawLine(g, xs[2], ys[2], xs[1], ys[1], WHITE, sw, sh);
        drawLine(g, xs[1], ys[1], xs[0], ys[0], WHITE, sw, sh);
    }

    // ─────────────────────────────────────────────────────
    //  INPUT
    // ─────────────────────────────────────────────────────

    public boolean mouseClicked(Font font, double mouseX, double mouseY,
                                int screenWidth, int screenHeight) {

        // ── Frame nav buttons ─────────────────────────────
        if (inRect(mouseX, mouseY, btnFirstX, btnFirstY, btnFirstW, btnFirstH)) { firstFrame(); return true; }
        if (inRect(mouseX, mouseY, btnPrevX,  btnPrevY,  btnPrevW,  btnPrevH))  { prevFrame();  return true; }
        if (inRect(mouseX, mouseY, btnNextX,  btnNextY,  btnNextW,  btnNextH))  { nextFrame();  return true; }
        if (inRect(mouseX, mouseY, btnLastX,  btnLastY,  btnLastW,  btnLastH))  { lastFrame();  return true; }

        // ── Panel interactions ────────────────────────────
        if (open) {
            if (hitPanel(mouseX, mouseY, CONTENT_X, plTimeButtonY, 55, 11)) {
                timeDropdownOpen = !timeDropdownOpen;
                return true;
            }

            if (timeDropdownOpen) {

                int itemY = plTimeButtonY + 11;

                for (int i = 0; i < TIME_RANGES.length; i++) {

                    if (hitPanel(mouseX, mouseY, CONTENT_X, itemY, 55, 11)) {

                        selectedTimeRange = i;
                        warningDurationMinutes =
                                Integer.parseInt(TIME_RANGES[i].replace(" min", ""));

                        timeDropdownOpen = false;
                        return true;
                    }

                    itemY += 11;
                }
            }
            if (hitPanel(mouseX, mouseY, 0, 0, PANEL_W - 26, TITLE_H)) {
                draggingPanel = true;
                dragOffX = (int)(mouseX - panelX);
                dragOffY = (int)(mouseY - panelY);
                return true;
            }
            if (hitPanel(mouseX, mouseY, PANEL_W - 13, 2, 10, 10)) { open = false; return true; }

            if (hitPanel(mouseX, mouseY, CONTENT_X, plResetBtnY, 40, 12)) { return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X+TRACK_X, plTrackY0-5, 100, fh(font)+4)) { trackType=0; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X+TRACK_X, plTrackY1-5, 100, fh(font)+4)) { trackType=1; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X+EDIT_X,  plEditY0-5,  80,  fh(font)+4)) { editType=0; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X+EDIT_X,  plEditY1-5,  80,  fh(font)+4)) { editType=1; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X+EDIT_X,  plEditY2-5,  80,  fh(font)+4)) { editType=2; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X, plWarnedCheckY, 120, fh(font)+2)) { warnedAreaVisible=!warnedAreaVisible; return true; }

            for (int i = 0; i < PRODUCT_TYPES.length; i++)
                if (hitPanel(mouseX, mouseY, CONTENT_X, plProductY[i]-5, PANEL_W-8, fh(font)+4)) { selectedProduct=i; return true; }

            int bih = fh(font) + 2;
            for (int i = 0; i < BASIS_ITEMS.length; i++)
                if (hitPanel(mouseX, mouseY, CONTENT_X, plBasisStartY+i*bih, PANEL_W-8, bih)) { selectedBasis=i; return true; }

            if (hitPanel(mouseX, mouseY, PANEL_W-font.width("Close")-12, plCloseBtnBottomY, font.width("Close")+8, 12)) { open=false; return true; }
            if (hitPanel(mouseX, mouseY, CONTENT_X, plCreateBtnY, font.width("Create Text")+8, 12)) { return true; }
            if (hitPanel(mouseX, mouseY, 0, 0, PANEL_W, currentPanelH(font))) return true;
        }

        // ── Dot dragging ──────────────────────────────────
        int cdx = activeDotX(), cdy = activeDotY();
        if (Math.abs(mouseX - cdx) <= 8 && Math.abs(mouseY - cdy) <= 8) {
            draggingDotIdx = 0;
            return true;
        }

        // ── WarnGen toolbar button ─────────────────────────
        if (inRect(mouseX, mouseY, tbBtnX, tbBtnY, tbBtnW, tbBtnH)) {
            toggleOpen();
            return true;
        }

        return false;
    }

    public boolean mouseDragged(Font font, double mouseX, double mouseY,
                                int screenWidth, int screenHeight) {
        if (draggingPanel) {
            panelX = (int)(mouseX - dragOffX);
            panelY = (int)(mouseY - dragOffY);
            panelX = Math.clamp(panelX, 0, (int)(screenWidth  - PANEL_W * PANEL_SCALE));
            panelY = Math.clamp(panelY, 0, (int)(screenHeight - currentPanelH(font) * PANEL_SCALE));
            return true;
        }

        if (draggingDotIdx == 0) {
            switch (phase) {
                case 1 -> {
                    // Phase 1: first dot placed. If different frame → becomes dotB
                    if (currentFrame != dotAFrame) {
                        dotBX = (int)mouseX; dotBY = (int)mouseY; dotBFrame = currentFrame;
                        updateVelocity();
                        phase = 2;
                    } else {
                        dotAX = (int)mouseX; dotAY = (int)mouseY;
                    }
                }
                case 2 -> {
                    // Phase 2: update whichever dot this frame corresponds to
                    if (currentFrame == dotAFrame) {
                        dotAX = (int)mouseX; dotAY = (int)mouseY; updateVelocity();
                    } else {
                        dotBX = (int)mouseX; dotBY = (int)mouseY; dotBFrame = currentFrame; updateVelocity();
                    }
                }
                default -> {
                    // Phase 0 / pre-placement: just move the free dot
                    freeDotX = (int)mouseX; freeDotY = (int)mouseY;
                }
            }
            return true;
        }

        return false;
    }

    public void mouseReleased() {
        if (draggingDotIdx == 0 && phase == 0) {
            // First drag released → place dotA
            dotAX = freeDotX; dotAY = freeDotY; dotAFrame = currentFrame;
            phase = 1;
        }
        draggingPanel  = false;
        draggingDotIdx = -1;
    }

    // ─────────────────────────────────────────────────────
    //  PANEL RENDERING (unchanged from sprinkle's version)
    // ─────────────────────────────────────────────────────

    private void renderPanel(GuiGraphics g, Font font,
                             int mouseX, int mouseY,
                             int screenWidth, int screenHeight) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);

        int ox = (int)(panelX / PANEL_SCALE);
        int oy = (int)(panelY / PANEL_SCALE);
        int ph = currentPanelH(font);

        g.fill(ox+2, oy+2, ox+PANEL_W+2, oy+ph+2, 0x55000000);
        g.fill(ox, oy, ox+PANEL_W, oy+ph, PANEL_BG);
        g.fill(ox, oy, ox+PANEL_W, oy+1, PANEL_BDR);
        g.fill(ox, oy, ox+1, oy+ph, PANEL_BDR);
        g.fill(ox+PANEL_W-1, oy, ox+PANEL_W, oy+ph, PANEL_BDR);
        g.fill(ox, oy+ph-1, ox+PANEL_W, oy+ph, PANEL_BDR);

        g.fill(ox+1, oy+1, ox+PANEL_W-1, oy+TITLE_H, PANEL_TITLE);
        g.drawString(font, "WarnGen", ox+5, oy+(TITLE_H-fh(font))/2, WHITE, false);

        int cbX=ox+PANEL_W-13, cbY=oy+2;
        g.fill(cbX, cbY, cbX+10, cbY+10, 0xFFCC2020);
        g.drawString(font, "\u00D7", cbX+2, cbY+1, WHITE, false);

        int mbX=cbX-12, mbY=oy+2;
        g.fill(mbX, mbY, mbX+10, mbY+10, 0xFF888888);
        g.drawString(font, "_", mbX+3, mbY+1, WHITE, false);

        int cx = ox + CONTENT_X;
        int cy = oy + TITLE_H + 3;

        g.drawString(font, "Reset Tracking", cx, cy, TEXT_NORMAL, false);
        g.drawString(font, "Track type",     cx+TRACK_X, cy, TEXT_NORMAL, false);
        g.drawString(font, "Edit",            cx+EDIT_X,  cy, TEXT_NORMAL, false);
        cy += fh(font)+2;

        plResetBtnY = cy-oy;
        flatBtn(g, font, cx, cy, 40, 12, "Reset");

        plTrackY0=cy+4-oy; drawRadio(g,font,cx+TRACK_X+4, cy+4, trackType==0, "Single Storm");
        cy += fh(font)+2;
        plTrackY1=cy+4-oy; drawRadio(g,font,cx+TRACK_X+4, cy+4, trackType==1, "Line of Storms");

        int eby=oy+TITLE_H+3+fh(font)+2;
        plEditY0=eby+4-oy;          drawRadio(g,font,cx+EDIT_X+4, eby+4,              editType==0,"Box");
        plEditY1=eby+fh(font)+2+4-oy;  drawRadio(g,font,cx+EDIT_X+4, eby+fh(font)+2+4,  editType==1,"Track");
        plEditY2=eby+(fh(font)+2)*2+4-oy; drawRadio(g,font,cx+EDIT_X+4, eby+(fh(font)+2)*2+4, editType==2,"Box and Track");

        cy += fh(font)+14;
        sep(g, ox, cy); cy+=4;

        g.drawString(font, "Instructions:", cx, cy, TEXT_NORMAL, false); cy+=fh(font)+1;
        g.drawString(font, "Move Centroid to Storm in any Frame", cx, cy, TEXT_GRAY, false); cy+=fh(font)+4;
        sep(g,ox,cy); cy+=4;

        g.drawString(font, "Redraw Box on Screen from:", cx, cy, TEXT_NORMAL, false); cy+=fh(font)+2;
        flatBtn(g,font,cx,cy,35,11,"Track");
        flatBtn(g,font,cx+39,cy,font.width("Warned/Hatched Area")+8,11,"Warned/Hatched Area");
        flatBtn(g,font,cx+39+font.width("Warned/Hatched Area")+12,cy,font.width("Preset Threat Area")+8,11,"Preset Threat Area");
        cy+=14;
        plWarnedCheckY=cy-oy; drawCheckbox(g,font,cx+2,cy,warnedAreaVisible,"Warned Area Visible"); cy+=fh(font)+4;
        sep(g,ox,cy); cy+=4;

        g.drawString(font, "Product type", cx, cy, TEXT_NORMAL, false);
        flatBtn(g,font,cx+PANEL_W-70,cy-1,66,11,"UPDATE LIST");
        cy+=fh(font)+2;
        for(int i=0;i<PRODUCT_TYPES.length;i++){
            plProductY[i]=cy+4-oy;
            drawRadio(g,font,cx+4,cy+4,selectedProduct==i,PRODUCT_TYPES[i]);
            cy+=fh(font)+1;
        }
        cy+=3; sep(g,ox,cy); cy+=4;

        g.drawString(font,"Time Range",cx,cy,TEXT_NORMAL,false);
        cy += fh(font)+2;

        plTimeButtonY = cy - oy;
        plTimeButtonX = cx;
        plTimeButtonDrawY = cy;

        flatBtn(
                g,
                font,
                plTimeButtonX,
                plTimeButtonDrawY,
                55,
                11,
                TIME_RANGES[selectedTimeRange] + " ▼"
        );
        cy+=14; sep(g,ox,cy); cy+=4;

        g.drawString(font,"***** BASIS FOR WARNING *****",cx,cy,TEXT_NORMAL,false); cy+=fh(font)+2;
        int listH=BASIS_ITEMS.length*(fh(font)+2)+2;
        g.fill(cx,cy,ox+PANEL_W-4,cy+listH,WHITE);
        g.fill(cx,cy,ox+PANEL_W-4,cy+1,PANEL_BDR);
        g.fill(cx,cy,cx+1,cy+listH,PANEL_BDR);
        g.fill(ox+PANEL_W-5,cy,ox+PANEL_W-4,cy+listH,PANEL_BDR);
        g.fill(cx,cy+listH-1,ox+PANEL_W-4,cy+listH,PANEL_BDR);
        plBasisStartY=cy+1-oy;
        for(int i=0;i<BASIS_ITEMS.length;i++){
            int iy=cy+1+i*(fh(font)+2);
            if(i==selectedBasis){
                g.fill(cx+1,iy,ox+PANEL_W-5,iy+fh(font)+2,LIST_SEL);
                g.drawString(font,BASIS_ITEMS[i],cx+3,iy+1,WHITE,false);
            } else {
                g.drawString(font,BASIS_ITEMS[i],cx+3,iy+1,TEXT_NORMAL,false);
            }
        }
        cy+=listH+4; sep(g,ox,cy); cy+=4;

        plCreateBtnY=cy-oy; plCloseBtnBottomY=cy-oy;
        flatBtn(g,font,cx,cy,font.width("Create Text")+8,12,"Create Text");
        flatBtn(g,font,ox+PANEL_W-font.width("Close")-12,cy,font.width("Close")+8,12,"Close");

        if (timeDropdownOpen) {

            int itemY = plTimeButtonDrawY + 13;

            for (int i = 0; i < TIME_RANGES.length; i++) {

                g.fill(plTimeButtonX, itemY, plTimeButtonX + 55, itemY + 11, WHITE);

                g.fill(plTimeButtonX, itemY, plTimeButtonX + 55, itemY + 1, PANEL_BDR);
                g.fill(plTimeButtonX, itemY, plTimeButtonX + 1, itemY + 11, PANEL_BDR);
                g.fill(plTimeButtonX + 54, itemY, plTimeButtonX + 55, itemY + 11, PANEL_BDR);
                g.fill(plTimeButtonX, itemY + 10, plTimeButtonX + 55, itemY + 11, PANEL_BDR);

                g.drawString(font, TIME_RANGES[i],
                        plTimeButtonX + 3,
                        itemY + 2,
                        TEXT_NORMAL,
                        false);

                itemY += 11;
            }
        }

        g.pose().popPose();
    }

    private void renderBottomStatus(GuiGraphics g, Font font, int sw, int sh) {
        g.pose().pushPose();
        g.pose().scale(PANEL_SCALE, PANEL_SCALE, 1f);
        String status = "Interactive Warngen (Editable)";
        int sx = (int)((sw-4)/PANEL_SCALE) - font.width(status);
        int sy = (int)((sh-fh(font)-2)/PANEL_SCALE);
        g.drawString(font, status, sx, sy, WHITE, false);
        g.pose().popPose();
    }

    // ─────────────────────────────────────────────────────
    //  HELPERS
    // ─────────────────────────────────────────────────────

    private int activeDotX() {
        return switch (phase) {
            case 0 -> freeDotX;
            case 1 -> dotAX;
            default -> (int)posXAtFrame(currentFrame);
        };
    }
    private int activeDotY() {
        return switch (phase) {
            case 0 -> freeDotY;
            case 1 -> dotAY;
            default -> (int)posYAtFrame(currentFrame);
        };
    }

    private double posXAtFrame(int frame) { return dotAX + (frame - dotAFrame) * velX; }
    private double posYAtFrame(int frame) { return dotAY + (frame - dotAFrame) * velY; }

    private void updateVelocity() {
        int df = dotAFrame - dotBFrame;
        if (df == 0) return;
        velX = (double)(dotAX - dotBX) / df;
        velY = (double)(dotAY - dotBY) / df;
    }

    /** Bresenham line with screen-bounds clipping */
    private void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color, int sw, int sh) {
        int dx = Math.abs(x1-x0), sx2 = x0<x1?1:-1;
        int dy = Math.abs(y1-y0), sy2 = y0<y1?1:-1;
        int err = dx-dy;
        int maxIter = dx+dy+2;
        for (int i=0; i<=maxIter; i++) {
            if (x0>=-4 && x0<sw+4 && y0>=-4 && y0<sh+4)
                g.fill(x0, y0, x0+1, y0+1, color);
            if (x0==x1 && y0==y1) break;
            int e2=2*err;
            if (e2>-dy){ err-=dy; x0+=sx2; }
            if (e2< dx){ err+=dx; y0+=sy2; }
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx>=x && mx<x+w && my>=y && my<y+h;
    }
    private double toPanelLX(double sx) { return (sx-panelX)/PANEL_SCALE; }
    private double toPanelLY(double sy) { return (sy-panelY)/PANEL_SCALE; }
    private boolean hitPanel(double sx, double sy, int lx, int ly, int lw, int lh) {
        return toPanelLX(sx)>=lx && toPanelLX(sx)<lx+lw && toPanelLY(sy)>=ly && toPanelLY(sy)<ly+lh;
    }

    private int currentPanelH(Font font) {
        int fh=font.lineHeight;
        return TITLE_H+3+(fh+2)*3+4+4+fh+1+fh+4+4+4+fh+2+14+fh+4+4
                +fh+2+(fh+1)*PRODUCT_TYPES.length+3+4+4+fh+2+14+4
                +4+fh+2+BASIS_ITEMS.length*(fh+2)+6+4+12+6;
    }

    private void sep(GuiGraphics g, int ox, int cy) {
        g.fill(ox+2, cy, ox+PANEL_W-2, cy+1, PANEL_SEP);
    }
    private void flatBtn(GuiGraphics g, Font font, int x, int y, int w, int h, String label) {
        g.fill(x,y,x+w,y+h,PANEL_BG);
        g.fill(x,y,x+w,y+1,PANEL_BDR); g.fill(x,y,x+1,y+h,PANEL_BDR);
        g.fill(x+w-1,y,x+w,y+h,PANEL_BDR); g.fill(x,y+h-1,x+w,y+h,PANEL_BDR);
        g.drawString(font,label,x+3,y+(h-fh(font))/2,TEXT_NORMAL,false);
    }
    private void drawRadio(GuiGraphics g, Font font, int cx, int cy, boolean sel, String label) {
        g.fill(cx-3,cy-3,cx+3,cy+3,PANEL_BDR); g.fill(cx-2,cy-2,cx+2,cy+2,WHITE);
        if(sel) g.fill(cx-1,cy-1,cx+1,cy+1,TEXT_NORMAL);
        g.drawString(font,label,cx+5,cy-fh(font)/2,TEXT_NORMAL,false);
    }
    private void drawCheckbox(GuiGraphics g, Font font, int x, int y, boolean checked, String label) {
        g.fill(x,y,x+8,y+8,PANEL_BDR); g.fill(x+1,y+1,x+7,y+7,WHITE);
        if(checked) g.drawString(font,"\u2713",x+1,y,TEXT_NORMAL,false);
        g.drawString(font,label,x+11,y,TEXT_NORMAL,false);
    }
    private int fh(Font font) { return font.lineHeight; }
}