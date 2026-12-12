package com.cave.acp.caveui;

import com.cave.acp.AwipsCavePlugin;
import com.cave.acp.BroadcasterAwipsClientNetwork;
import com.cave.acp.BroadcasterAwipsData;
import com.cave.acp.ServerActiveWarnings;
import com.cave.acp.WorldCanvasData;
import com.cave.acp.network.BroadcasterAwipsNetwork.CancelWarningPayload;
import com.cave.acp.network.BroadcasterAwipsNetwork.RequestBroadcasterAwipsPayload;
import com.mojang.blaze3d.platform.NativeImage;
import com.weatherflux.client.radar.RadarMode;
import com.weatherflux.config.WeatherConfig;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class CaveUI extends Screen {
    public static double lastMouseX = 0;
    public static double lastMouseY = 0;

    private RadarMode radarMode = RadarMode.REFLECTIVITY;
    private boolean radarWarnings = true;
    private boolean showCounties = true;
    private boolean showTowns = true;
    private final CaveRadarRenderer radarRenderer = new CaveRadarRenderer();

    private static final Identifier GIS_OVERLAY_TEX_ID = AwipsCavePlugin.id("cave_gis_overlay_tex");
    private DynamicTexture gisOverlayTex;
    private int gisTexW = 0;
    private int gisTexH = 0;

    private double lastGisCenterX = Double.NaN;
    private double lastGisCenterZ = Double.NaN;
    private double lastGisScale = Double.NaN;
    private boolean lastShowCounties = true;
    private boolean lastShowTowns = true;
    private int lastGisDataHash = 0;
    private int lastWatchSelectionHash = 0;

    private record LabelEntry(String text, int x, int y, int color, boolean drawDot, int dotColor) {}
    private final List<LabelEntry> cachedLabels = new ArrayList<>();
    private final List<Double> scanlineNodes = new ArrayList<>(64);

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
            { "Reflectivity", "Velocity", "Wind Speed", "Cloud Coverage", "CAPE", "0-6 km Shear", "0-1 km Helicity", "Significant Tornado Parameter" },
            { "Political", "County", "States", "Highways", "Cities" }
    };

    private int openMenu = -1;
    private final WarnGen warnGen = new WarnGen();

    private double mapZoom = 1.0;
    private double mapPanX = 0;
    private double mapPanY = 0;

    private IssuedWarning contextWarning = null;
    private int contextMenuX = 0;
    private int contextMenuY = 0;

    private IssuedWarning viewingWarningText = null;
    private int textScrollOffset = 0;

    public CaveUI() {
        super(Component.literal("Cave UI"));
    }

    private int menuBarH()       { return this.font.lineHeight + 4; }
    private int menuBarHScreen() { return (int)(menuBarH() * MENU_SCALE); }
    private int toolbarH()       { return this.font.lineHeight + 8; }
    private int toolbarHScreen() { return (int)(toolbarH() * TOOLBAR_SCALE); }
    private int mapAreaY()       { return menuBarHScreen() + toolbarHScreen(); }
    private int fh()             { return this.font.lineHeight; }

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

        if (WorldMapTerrainCache.getClientCounties().isEmpty() && WorldMapTerrainCache.getClientTowns().isEmpty()) {
            ClientPlayNetworking.send(new RequestBroadcasterAwipsPayload(BlockPos.ZERO));
        }
        this.lastGisDataHash = 0;
        this.lastWatchSelectionHash = 0;
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
        super.render(g, mouseX, mouseY, partialTick);
        renderMenuBar(g, mouseX, mouseY);
        renderToolbar(g, mouseX, mouseY);

        int mapY = mapAreaY();
        int mapH = Math.max(1, this.height - mapY);
        int mapW = Math.max(1, this.width);

        g.enableScissor(0, mapY, mapW, this.height);

        g.pose().pushMatrix();

        radarRenderer.setZoom((float)mapZoom);
        radarRenderer.setPan(mapPanX, mapPanY);

        long levelGameTime = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getGameTime() : 0L;

        radarRenderer.render(
                g, 0, mapY, mapW, mapH,
                radarMode, radarWarnings,
                levelGameTime
        );

        double px = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getX() : 0.0;
        double pz = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getZ() : 0.0;

        float exactRadY = mapH / 2.0f;
        int worldRange = Math.round(WeatherConfig.radarDefaultRange() * (float)mapZoom);
        double trueRadarScale = exactRadY / (double) worldRange;

        double viewCenterX = px + mapPanX;
        double viewCenterZ = pz + mapPanY;

        renderCachedGisOverlay(g, viewCenterX, viewCenterZ, trueRadarScale, mapW, mapH, mapY);

        warnGen.setRadarTransform(viewCenterX, viewCenterZ, trueRadarScale, mapW, mapH, mapY, radarRenderer.getLastScan());

        warnGen.renderMapElements(g, this.font);

        double laptopScreenX = (mapW / 2.0) - (mapPanX * trueRadarScale);
        double laptopScreenY = mapY + (mapH / 2.0) - (mapPanY * trueRadarScale);
        drawLaptopMarker(g, laptopScreenX, laptopScreenY);

        g.pose().popMatrix();
        g.disableScissor();

        warnGen.renderUIElements(g, this.font, mouseX, mouseY, this.width, this.height);
        warnGen.renderWarningTextScreen(g, mouseX, mouseY);

        renderWarningContextMenu(g, mouseX, mouseY);
        renderWarningTextViewer(g, mouseX, mouseY);
        renderDropdown(g, mouseX, mouseY);
    }

    private boolean canCancelWarning(IssuedWarning w) {
        if (w == null || w.isExpired()) return false;
        int mode = BroadcasterAwipsClientNetwork.getLocalPermissionMode();
        if (w.isWatch()) {
            return mode == BroadcasterAwipsData.MODE_SPC;
        }
        return mode == BroadcasterAwipsData.MODE_WARN;
    }

    private boolean isPointInAnyClientCounty(double wx, double wz) {
        for (WorldCanvasData.County county : WorldMapTerrainCache.getClientCounties()) {
            if (county.vertices.size() < 3) continue;
            int n = county.vertices.size();
            double[] cxs = new double[n];
            double[] czs = new double[n];
            for (int i = 0; i < n; i++) {
                cxs[i] = county.vertices.get(i).x();
                czs[i] = county.vertices.get(i).z();
            }
            if (ServerActiveWarnings.isPointInPolygon(wx, wz, cxs, czs)) {
                return true;
            }
        }
        return false;
    }

    private IssuedWarning findWarningAtWorld(double wx, double wz) {
        List<IssuedWarning> active = IssuedWarningsManager.getInstance().getActiveWarnings();
        IssuedWarning best = null;
        int bestPriority = Integer.MIN_VALUE;
        for (int i = 0; i < active.size(); i++) {
            IssuedWarning w = active.get(i);
            if ((w.getProductType() == 14 || w.getProductType() == 15) && isPointInAnyClientCounty(wx, wz)) {
                continue;
            }
            if (ServerActiveWarnings.isPointInPolygon(wx, wz, w.getPolygonXs(), w.getPolygonYs())) {
                int prio = w.getSelectionPriority();
                if (prio >= bestPriority) {
                    bestPriority = prio;
                    best = w;
                }
            }
        }
        return best;
    }

    private void renderWarningContextMenu(GuiGraphics g, int mouseX, int mouseY) {
        if (this.contextWarning == null) return;
        if (this.contextWarning.isExpired()
                || IssuedWarningsManager.getInstance().getWarningById(this.contextWarning.getWarningId()) == null) {
            this.contextWarning = null;
            return;
        }

        boolean canModify = canCancelWarning(this.contextWarning);
        int menuW = 112;
        int rowH = 16;
        int rowCount = canModify ? 3 : 1;
        int menuH = rowCount * rowH + 4;
        int x = Math.min(this.contextMenuX, this.width - menuW - 4);
        int y = Math.min(this.contextMenuY, this.height - menuH - 4);

        g.fill(x + 2, y + 2, x + menuW + 2, y + menuH + 2, 0x88000000);
        g.fill(x, y, x + menuW, y + menuH, 0xFFECECEC);
        g.renderOutline(x, y, menuW, menuH, 0xFF555555);

        int y0 = y + 2;
        boolean hovText = mouseX >= x && mouseX < x + menuW && mouseY >= y0 && mouseY < y0 + rowH;
        if (hovText) {
            g.fill(x + 1, y0, x + menuW - 1, y0 + rowH, HOVER_BLUE);
        }
        g.drawString(this.font, "Text", x + 6, y0 + 4, 0xFF000000, false);

        if (canModify) {
            int yEdit = y0 + rowH;
            g.fill(x + 3, yEdit, x + menuW - 3, yEdit + 1, 0xFFCCCCCC);
            boolean hovEdit = mouseX >= x && mouseX < x + menuW && mouseY >= yEdit && mouseY < yEdit + rowH;
            if (hovEdit) {
                g.fill(x + 1, yEdit + 1, x + menuW - 1, yEdit + rowH, HOVER_BLUE);
            }
            String editLabel = this.contextWarning.isWatch() ? "Edit Watch" : "Edit Warning";
            g.drawString(this.font, editLabel, x + 6, yEdit + 4, 0xFF0F172A, false);

            int yCancel = yEdit + rowH;
            g.fill(x + 3, yCancel, x + menuW - 3, yCancel + 1, 0xFFCCCCCC);
            boolean hovCancel = mouseX >= x && mouseX < x + menuW && mouseY >= yCancel && mouseY < yCancel + rowH;
            if (hovCancel) {
                g.fill(x + 1, yCancel + 1, x + menuW - 1, yCancel + rowH, 0xFFF8D7DA);
            }
            String cancelLabel = this.contextWarning.isWatch() ? "Cancel Watch" : "Cancel Warning";
            g.drawString(this.font, cancelLabel, x + 6, yCancel + 4, 0xFF991B1B, false);
        }
    }

    private void renderWarningTextViewer(GuiGraphics g, int mouseX, int mouseY) {
        if (this.viewingWarningText == null) return;

        int winW = Math.min(360, this.width - 24);
        int winH = Math.min(230, this.height - 32);
        int wx = (this.width - winW) / 2;
        int wy = (this.height - winH) / 2;

        g.fill(wx + 3, wy + 3, wx + winW + 3, wy + winH + 3, 0x99000000);
        g.fill(wx, wy, wx + winW, wy + winH, 0xFF1E222A);
        g.renderOutline(wx, wy, winW, winH, 0xFF64748B);

        int headerH = 20;
        g.fill(wx + 1, wy + 1, wx + winW - 1, wy + headerH, 0xFF0F172A);
        g.drawString(this.font, "Issued Product Text", wx + 8, wy + 6, 0xFF38BDF8, true);

        int closeX = wx + winW - 18;
        int closeY = wy + 3;
        boolean hovClose = mouseX >= closeX && mouseX < closeX + 14 && mouseY >= closeY && mouseY < closeY + 14;
        g.fill(closeX, closeY, closeX + 14, closeY + 14, hovClose ? 0xFFDC2626 : 0xFF334155);
        g.drawCenteredString(this.font, "X", closeX + 7, closeY + 3, 0xFFFFFFFF);

        String rawText = this.viewingWarningText.getWarningText();
        if (rawText == null || rawText.isBlank()) {
            rawText = "(No bulletin text available)";
        }

        List<String> lines = new ArrayList<>();
        int maxTextW = winW - 20;
        for (String paragraph : rawText.split("\n")) {
            if (paragraph.isEmpty()) {
                lines.add("");
                continue;
            }
            String remaining = paragraph;
            while (!remaining.isEmpty()) {
                String fit = this.font.plainSubstrByWidth(remaining, maxTextW);
                if (fit.isEmpty()) break;
                lines.add(fit);
                remaining = remaining.substring(fit.length());
            }
        }

        int bodyY = wy + headerH + 6;
        int bodyH = winH - headerH - 12;
        int lineStep = this.font.lineHeight + 2;
        int visibleLines = Math.max(1, bodyH / lineStep);
        int maxScroll = Math.max(0, lines.size() - visibleLines);
        this.textScrollOffset = Math.clamp(this.textScrollOffset, 0, maxScroll);

        g.enableScissor(wx + 6, bodyY, wx + winW - 6, bodyY + bodyH);
        for (int i = 0; i < visibleLines && (i + this.textScrollOffset) < lines.size(); i++) {
            g.drawString(this.font, lines.get(i + this.textScrollOffset), wx + 10, bodyY + i * lineStep, 0xFFE2E8F0, false);
        }
        g.disableScissor();
    }

    private void renderCachedGisOverlay(
            GuiGraphics g,
            double viewCenterX,
            double viewCenterZ,
            double scale,
            int mapW,
            int mapH,
            int mapY
    ) {
        if (this.minecraft == null) return;

        List<WorldCanvasData.County> counties = this.showCounties ? WorldMapTerrainCache.getClientCounties() : List.of();
        List<WorldCanvasData.Town> towns = this.showTowns ? WorldMapTerrainCache.getClientTowns() : List.of();

        if (counties.isEmpty() && towns.isEmpty()) {
            return;
        }

        int targetTexW = Math.max(1, mapW / 2);
        int targetTexH = Math.max(1, mapH / 2);

        if (this.gisOverlayTex == null || this.gisTexW != targetTexW || this.gisTexH != targetTexH) {
            if (this.gisOverlayTex != null) {
                this.gisOverlayTex.close();
            }
            this.gisTexW = targetTexW;
            this.gisTexH = targetTexH;
            this.gisOverlayTex = new DynamicTexture(() -> "CaveGisOverlayTex", targetTexW, targetTexH, false);
            this.minecraft.getTextureManager().register(GIS_OVERLAY_TEX_ID, this.gisOverlayTex);
            this.lastGisDataHash = 0;
        }

        Set<String> watchCountyIds = new java.util.HashSet<>(this.warnGen.getSelectedWatchCountyIds());
        watchCountyIds.addAll(this.warnGen.getSelectedWfoCountyIds());
        int dataHash = counties.hashCode() * 31 + towns.hashCode();
        int watchHash = watchCountyIds.hashCode();
        boolean dirty = dataHash != this.lastGisDataHash
                || watchHash != this.lastWatchSelectionHash
                || this.showCounties != this.lastShowCounties
                || this.showTowns != this.lastShowTowns
                || Math.abs(viewCenterX - this.lastGisCenterX) > 0.05
                || Math.abs(viewCenterZ - this.lastGisCenterZ) > 0.05
                || Math.abs(scale - this.lastGisScale) > 1e-6;

        if (dirty) {
            this.lastGisDataHash = dataHash;
            this.lastWatchSelectionHash = watchHash;
            this.lastShowCounties = this.showCounties;
            this.lastShowTowns = this.showTowns;
            this.lastGisCenterX = viewCenterX;
            this.lastGisCenterZ = viewCenterZ;
            this.lastGisScale = scale;

            rebakeGisTexture(counties, towns, watchCountyIds, viewCenterX, viewCenterZ, scale, mapW, mapH, mapY);
        }

        g.blit(
                RenderPipelines.GUI_TEXTURED,
                GIS_OVERLAY_TEX_ID,
                0,
                mapY,
                0.0f,
                0.0f,
                mapW,
                mapH,
                mapW,
                mapH
        );

        for (LabelEntry lbl : this.cachedLabels) {
            if (lbl.drawDot) {
                g.fill(lbl.x - 2, lbl.y - 2, lbl.x + 3, lbl.y + 3, 0xFF000000);
                g.fill(lbl.x - 1, lbl.y - 1, lbl.x + 2, lbl.y + 2, lbl.dotColor);
                g.drawCenteredString(this.font, lbl.text, lbl.x, lbl.y - 11, lbl.color);
            } else {
                g.drawCenteredString(this.font, lbl.text, lbl.x, lbl.y - 4, lbl.color);
            }
        }
    }

    private void rebakeGisTexture(
            List<WorldCanvasData.County> counties,
            List<WorldCanvasData.Town> towns,
            Set<String> watchCountyIds,
            double viewCenterX,
            double viewCenterZ,
            double scale,
            int mapW,
            int mapH,
            int mapY
    ) {
        NativeImage img = this.gisOverlayTex.getPixels();
        if (img == null) return;

        img.fillRect(0, 0, this.gisTexW, this.gisTexH, 0x00000000);
        this.cachedLabels.clear();

        double texScale = scale * 0.5;
        double texCenterX = this.gisTexW / 2.0;
        double texCenterY = this.gisTexH / 2.0;
        double screenCenterX = mapW / 2.0;
        double screenCenterY = mapY + (mapH / 2.0);

        for (WorldCanvasData.County c : counties) {
            boolean inWatch = watchCountyIds.contains(c.id);
            int countyColor = inWatch ? 0xFFFFB703 : c.color;
            int fillAlpha = inWatch ? 0x55 : 0x26;
            int labelColor = inWatch ? 0xFFFFE169 : 0xFFD8E2EC;

            rasterizePolygonToImage(
                    img,
                    c.vertices,
                    countyColor,
                    fillAlpha,
                    c.name,
                    labelColor,
                    false,
                    viewCenterX,
                    viewCenterZ,
                    texScale,
                    texCenterX,
                    texCenterY,
                    scale,
                    screenCenterX,
                    screenCenterY,
                    mapY
            );
        }

        for (WorldCanvasData.Town t : towns) {
            rasterizePolygonToImage(
                    img,
                    t.vertices,
                    t.color,
                    0x3C,
                    t.name,
                    0xFFFFE699,
                    true,
                    viewCenterX,
                    viewCenterZ,
                    texScale,
                    texCenterX,
                    texCenterY,
                    scale,
                    screenCenterX,
                    screenCenterY,
                    mapY
            );
        }

        this.gisOverlayTex.upload();
    }

    private void rasterizePolygonToImage(
            NativeImage img,
            List<WorldCanvasData.Vertex> verts,
            int baseColor,
            int fillAlpha,
            String label,
            int labelColor,
            boolean drawCenterDot,
            double viewCenterX,
            double viewCenterZ,
            double texScale,
            double texCenterX,
            double texCenterY,
            double screenScale,
            double screenCenterX,
            double screenCenterY,
            int mapY
    ) {
        int n = verts.size();
        if (n < 3) return;

        double[] tx = new double[n];
        double[] ty = new double[n];
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double sumWorldX = 0.0;
        double sumWorldZ = 0.0;

        for (int i = 0; i < n; i++) {
            int wx = verts.get(i).x();
            int wz = verts.get(i).z();
            tx[i] = texCenterX + (wx - viewCenterX) * texScale;
            ty[i] = texCenterY + (wz - viewCenterZ) * texScale;
            if (tx[i] < minX) minX = tx[i];
            if (tx[i] > maxX) maxX = tx[i];
            if (ty[i] < minY) minY = ty[i];
            if (ty[i] > maxY) maxY = ty[i];
            sumWorldX += wx;
            sumWorldZ += wz;
        }

        if (maxX < 0 || minX >= this.gisTexW || maxY < 0 || minY >= this.gisTexH) {
            return;
        }

        int screenCx = (int) Math.round(screenCenterX + ((sumWorldX / n) - viewCenterX) * screenScale);
        int screenCy = (int) Math.round(screenCenterY + ((sumWorldZ / n) - viewCenterZ) * screenScale);
        int borderColor = (0xDD << 24) | (baseColor & 0x00FFFFFF);

        double polyScreenW = (maxX - minX) * 2.0;
        double polyScreenH = (maxY - minY) * 2.0;

        if (polyScreenW < 5.0 && polyScreenH < 5.0) {
            if (drawCenterDot && screenCx >= 0 && screenCx < this.width && screenCy >= mapY && screenCy < this.height) {
                this.cachedLabels.add(new LabelEntry(label, screenCx, screenCy, labelColor, true, borderColor));
            }
            return;
        }

        int fillColor = (fillAlpha << 24) | (baseColor & 0x00FFFFFF);
        int startY = Math.max(0, (int) Math.floor(minY));
        int endY = Math.min(this.gisTexH - 1, (int) Math.ceil(maxY));

        for (int py = startY; py <= endY; py++) {
            this.scanlineNodes.clear();
            double scanY = py + 0.5;
            int j = n - 1;
            for (int i = 0; i < n; i++) {
                if ((ty[i] < scanY && ty[j] >= scanY) || (ty[j] < scanY && ty[i] >= scanY)) {
                    double ix = tx[i] + (scanY - ty[i]) / (ty[j] - ty[i]) * (tx[j] - tx[i]);
                    this.scanlineNodes.add(ix);
                }
                j = i;
            }
            Collections.sort(this.scanlineNodes);
            for (int i = 0; i + 1 < this.scanlineNodes.size(); i += 2) {
                int x1 = Math.max(0, (int) Math.round(this.scanlineNodes.get(i)));
                int x2 = Math.min(this.gisTexW, (int) Math.round(this.scanlineNodes.get(i + 1)));
                if (x2 > x1) {
                    img.fillRect(x1, py, x2 - x1, 1, fillColor);
                }
            }
        }

        for (int i = 0; i < n; i++) {
            int next = (i + 1) % n;
            drawImageLine(img, tx[i], ty[i], tx[next], ty[next], borderColor);
        }

        if (screenCx >= 0 && screenCx < this.width && screenCy >= mapY && screenCy < this.height) {
            if (drawCenterDot || polyScreenW >= this.font.width(label) * 0.55) {
                this.cachedLabels.add(new LabelEntry(label, screenCx, screenCy, labelColor, drawCenterDot, borderColor));
            }
        }
    }

    private void drawImageLine(NativeImage img, double x1, double y1, double x2, double y2, int color) {
        int ix1 = (int) Math.round(x1);
        int iy1 = (int) Math.round(y1);
        int ix2 = (int) Math.round(x2);
        int iy2 = (int) Math.round(y2);

        if ((ix1 < -16 && ix2 < -16) || (ix1 > this.gisTexW + 16 && ix2 > this.gisTexW + 16)
                || (iy1 < -16 && iy2 < -16) || (iy1 > this.gisTexH + 16 && iy2 > this.gisTexH + 16)) {
            return;
        }

        int dx = Math.abs(ix2 - ix1);
        int dy = Math.abs(iy2 - iy1);
        int sx = ix1 < ix2 ? 1 : -1;
        int sy = iy1 < iy2 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            if (ix1 >= 0 && ix1 < this.gisTexW && iy1 >= 0 && iy1 < this.gisTexH) {
                img.setPixel(ix1, iy1, color);
            }
            if (ix1 == ix2 && iy1 == iy2) break;
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                ix1 += sx;
            }
            if (e2 < dx) {
                err += dx;
                iy1 += sy;
            }
        }
    }

    private void drawLaptopMarker(GuiGraphics g, double lx, double ly) {
        int x = (int) Math.round(lx);
        int y = (int) Math.round(ly);

        g.fill(x - 3, y - 4, x + 4, y + 5, 0xFF000000);
        g.fill(x - 4, y - 3, x + 5, y + 4, 0xFF000000);

        g.fill(x - 2, y - 3, x + 3, y + 4, 0xFFFFFFFF);
        g.fill(x - 3, y - 2, x + 4, y + 3, 0xFFFFFFFF);

        g.fill(x - 1, y - 2, x + 2, y + 3, 0xFF50B4FF);
        g.fill(x - 2, y - 1, x + 3, y + 2, 0xFF50B4FF);

        g.fill(x, y, x + 1, y + 1, 0xFFFFFFFF);
    }

    private void renderMenuBar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toMenuSX(mouseX), my = toMenuSY(mouseY);
        int bh = menuBarH(), sw = (int)(this.width / MENU_SCALE) + 1;

        g.pose().pushMatrix();
        g.pose().scale(MENU_SCALE, MENU_SCALE);
        g.fill(0, 0, sw, bh, BAR_BG);
        g.fill(0, bh-1, sw, bh, BAR_BORDER);
        for (int i = 0; i < MENU_LABELS.length; i++) {
            int lx = menuX(i), lw = menuW(i);
            boolean isOpen  = openMenu == i;
            boolean hovered = my >= 0 && my < bh && mx >= lx && mx < lx + lw;
            if (isOpen || hovered) g.fill(lx, 0, lx+lw, bh, HOVER_GRAY);
            g.drawString(this.font, MENU_LABELS[i], lx+MENU_PADDING, 2, TEXT_NORMAL, false);
        }
        g.pose().popMatrix();
    }

    private void renderDropdown(GuiGraphics g, int mouseX, int mouseY) {
        if (openMenu < 0) return;
        double mx = toMenuSX(mouseX), my = toMenuSY(mouseY);
        int bh = menuBarH();

        g.pose().pushMatrix();
        g.pose().scale(MENU_SCALE, MENU_SCALE);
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
        g.pose().popMatrix();
    }

    private void renderToolbar(GuiGraphics g, int mouseX, int mouseY) {
        double mx = toToolbarSX(mouseX), my = toToolbarSY(mouseY);
        int th  = toolbarH();
        int tbY = (int)(menuBarHScreen() / TOOLBAR_SCALE);
        int sw  = (int)(this.width / TOOLBAR_SCALE) + 1;
        int ty  = tbY + (th - fh()) / 2;

        g.pose().pushMatrix();
        g.pose().scale(TOOLBAR_SCALE, TOOLBAR_SCALE);
        g.fill(0, tbY, sw, tbY+th, BAR_BG);
        g.fill(0, tbY+th-1, sw, tbY+th, BAR_BORDER);

        int tx = 4;
        tx = drawToolbarBtn(g,"WORLD \u25BE",tx,tbY,th,ty,mx,my); tx+=4;
        divider(g,tx,tbY,th); tx+=6;
        g.drawString(this.font,"Live Scan (15s)",tx,ty,TEXT_GRAY,false);
        tx+=this.font.width("Live Scan (15s)")+8;
        divider(g,tx,tbY,th); tx+=6;
        tx=drawToolbarBtn(g,"\u00B7 Clear",tx,tbY,th,ty,mx,my); tx+=6;
        divider(g,tx,tbY,th); tx+=6;

        tx = drawToolbarBtn(g,"Mag: " + String.format("%.1f", mapZoom),tx,tbY,th,ty,mx,my); tx+=8;
        divider(g,tx,tbY,th); tx+=6;

        tx = warnGen.renderToolbarButton(g,this.font,tx,tbY,th,mx,my,TOOLBAR_SCALE);
        divider(g,tx,tbY,th); tx+=6;
        tx = drawToolbarBtn(g,"\u226B Nsharp",tx,tbY,th,ty,mx,my); tx+=6;
        divider(g,tx,tbY,th); tx+=6;
        drawToolbarBtn(g,"+ Browser",tx,tbY,th,ty,mx,my);

        g.pose().popMatrix();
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();

        if (this.viewingWarningText != null) {
            int winW = Math.min(360, this.width - 24);
            int winH = Math.min(230, this.height - 32);
            int wx = (this.width - winW) / 2;
            int wy = (this.height - winH) / 2;
            int closeX = wx + winW - 18;
            int closeY = wy + 3;

            if ((mouseX >= closeX && mouseX < closeX + 14 && mouseY >= closeY && mouseY < closeY + 14)
                    || mouseX < wx || mouseX > wx + winW || mouseY < wy || mouseY > wy + winH) {
                this.viewingWarningText = null;
            }
            return true;
        }

        if (this.contextWarning != null) {
            boolean canModify = canCancelWarning(this.contextWarning);
            int menuW = 112;
            int rowH = 16;
            int rowCount = canModify ? 3 : 1;
            int menuH = rowCount * rowH + 4;
            int x = Math.min(this.contextMenuX, this.width - menuW - 4);
            int y = Math.min(this.contextMenuY, this.height - menuH - 4);

            if (button == 0 && mouseX >= x && mouseX < x + menuW && mouseY >= y && mouseY < y + menuH) {
                int y0 = y + 2;
                if (mouseY < y0 + rowH) {
                    this.viewingWarningText = this.contextWarning;
                    this.textScrollOffset = 0;
                    this.contextWarning = null;
                    return true;
                } else if (canModify && mouseY < y0 + rowH * 2) {
                    String serverId = IssuedWarningsManager.getInstance()
                            .getServerIdForLocalWarning(this.contextWarning.getWarningId());
                    if (serverId != null && !serverId.isEmpty()) {
                        this.warnGen.beginEditingWarning(this.contextWarning, serverId);
                    }
                    this.contextWarning = null;
                    return true;
                } else if (canModify) {
                    String serverId = IssuedWarningsManager.getInstance()
                            .getServerIdForLocalWarning(this.contextWarning.getWarningId());
                    if (serverId != null && !serverId.isEmpty()) {
                        ClientPlayNetworking.send(new CancelWarningPayload(
                                BroadcasterAwipsClientNetwork.getBoundBroadcasterPos(),
                                serverId
                        ));
                    }
                    IssuedWarningsManager.getInstance().removeWarning(this.contextWarning.getWarningId());
                    this.contextWarning = null;
                    return true;
                }
            }
            this.contextWarning = null;
            if (button == 0) {
                return true;
            }
        }

        double worldX = warnGen.screenToWorldX(mouseX);
        double worldY = warnGen.screenToWorldY(mouseY);

        if (warnGen.mouseClicked(this.font, mouseX, mouseY, worldX, worldY, button, this.width, this.height))
            return true;

        if (warnGen.warningTextMouseClicked(mouseX, mouseY, button)) return true;

        if (button == 1 && mouseY >= mapAreaY()) {
            IssuedWarning clickedWarn = findWarningAtWorld(worldX, worldY);
            if (clickedWarn != null) {
                this.contextWarning = clickedWarn;
                this.contextMenuX = (int) Math.round(mouseX);
                this.contextMenuY = (int) Math.round(mouseY);
                return true;
            }
        }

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
        return super.mouseClicked(event, doubled);
    }

    private void handleMenuItem(String item) {
        assert minecraft != null;

        if (openMenu == 0) {
            switch (item) {
                case "About CAVE" -> minecraft.setScreen(new AboutScreen(minecraft.screen));
                case "Exit" -> minecraft.setScreen(new ConfirmExitScreen(minecraft.screen));
            }
            return;
        }

        if (openMenu == 4 && item.equals("WarnGen")) {
            warnGen.toggleOpen();
            return;
        }

        if (openMenu == 6) {
            switch (item) {
                case "Reflectivity" -> radarMode = RadarMode.REFLECTIVITY;
                case "Velocity"     -> radarMode = RadarMode.VELOCITY;
                case "Wind Speed"   -> radarMode = RadarMode.WIND_SPEED;
                case "Cloud Coverage" -> radarMode = RadarMode.CLOUD_COVERAGE;
                case "CAPE"         -> radarMode = RadarMode.CAPE;
                case "0-6 km Shear" -> radarMode = RadarMode.SHEAR;
                case "0-1 km Helicity" -> radarMode = RadarMode.HELICITY;
                case "Significant Tornado Parameter" -> radarMode = RadarMode.STP;
            }
            return;
        }

        if (openMenu == 7) {
            switch (item) {
                case "County" -> showCounties = !showCounties;
                case "Cities" -> showTowns = !showTowns;
                default -> minecraft.setScreen(new ComingSoonScreen(minecraft.screen));
            }
            return;
        }

        minecraft.setScreen(new ComingSoonScreen(minecraft.screen));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (this.viewingWarningText != null) return true;

        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();

        if (warnGen.warningTextMouseDragged(mouseX, mouseY, button, deltaX, deltaY)) return true;

        if (warnGen.mouseDraggedPanel(mouseX, mouseY, this.width, this.height)) return true;

        if (warnGen.mouseDragged(this.font, mouseX, mouseY, this.width, this.height)) {
            return true;
        }

        int mapY = mapAreaY();
        if (mouseY >= mapY) {
            int mapH = this.height - mapY;
            float exactRadY = mapH / 2.0f;
            int worldRange = Math.round(WeatherConfig.radarDefaultRange() * (float)mapZoom);
            double trueRadarScale = exactRadY / (double) worldRange;

            mapPanX -= deltaX / trueRadarScale;
            mapPanY -= deltaY / trueRadarScale;
            return true;
        }

        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        warnGen.mouseReleased();
        warnGen.warningTextMouseReleased(mouseX, mouseY, button);
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.viewingWarningText != null) {
            this.textScrollOffset += (scrollY > 0 ? -1 : 1);
            return true;
        }

        int mapY = mapAreaY();

        if (warnGen.warningTextMouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;

        if (mouseY < mapY || mouseY > this.height) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        if (warnGen.mouseScrolled(scrollY)) return true;

        double factor = scrollY > 0 ? (1.0 / 1.4) : 1.4;
        mapZoom = Math.clamp(mapZoom * factor, 0.05, 16.0);

        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.warnGen.warningTextKeyPressed(event.key(), event.scancode(), event.modifiers())) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        String s = event.codepointAsString();
        if (!s.isEmpty() && this.warnGen.warningTextCharTyped(s.charAt(0), event.modifiers())) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void removed() {
        if (this.gisOverlayTex != null) {
            this.gisOverlayTex.close();
            this.gisOverlayTex = null;
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}