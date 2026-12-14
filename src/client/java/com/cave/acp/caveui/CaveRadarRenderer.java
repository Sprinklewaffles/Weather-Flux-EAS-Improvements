package com.cave.acp.caveui;

import com.cave.acp.AwipsCavePlugin;
import com.mojang.blaze3d.platform.NativeImage;
import com.weatherflux.client.ClientWeatherState;
import com.weatherflux.client.radar.CycloneWarnings;
import com.weatherflux.client.radar.RadarField;
import com.weatherflux.client.radar.RadarMode;
import com.weatherflux.client.radar.RadarWarnings;
import com.weatherflux.config.WeatherConfig;
import com.weatherflux.network.CycloneSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import java.util.List;

public final class CaveRadarRenderer {

    private static final int STEP = 2;
    private static final float MARGIN = 1.5f;
    private static final long UPDATE_INTERVAL = 300L;
    private static final float MAX_ZOOM = 16.0f;

    private static final Identifier RADAR_TEX_ID = AwipsCavePlugin.id("cave_radar_sweep_tex");
    private DynamicTexture radarTex;
    private int texCols = 0;
    private int texRows = 0;

    private long lastScan = -1L;
    private float cacheScale = -1f;

    private float zoom = 1.0f;
    double panX = 0.0;
    double panY = 0.0;

    private double cachePanX = 0;
    private double cachePanY = 0;
    private int cacheRadX = 0;
    private int cacheRadY = 0;
    private int cacheScanRadX = 0;
    private int cacheScanRadY = 0;
    private RadarMode cacheMode = null;

    public long getLastScan() {
        return lastScan;
    }

    public void setZoom(float zoom) {
        this.zoom = Math.min(zoom, MAX_ZOOM);
    }

    public void setPan(double panX, double panY) {
        this.panX = panX;
        this.panY = panY;
    }

    public void render(GuiGraphics g,
                       int mapX, int mapY, int mapW, int mapH,
                       RadarMode mode,
                       boolean showWarnings,
                       long gameTime) {

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !WeatherConfig.weatherIn((Level) mc.level)) return;

        int cx = mapX + mapW / 2;
        int cy = mapY + mapH / 2;

        float exactRadY = mapH / 2.0f;
        int radX = (mapW / 2) + STEP;
        int radY = (mapH / 2) + STEP;

        int currentWorldRange = Math.round(WeatherConfig.radarDefaultRange() * zoom);
        float currentScale = exactRadY / (float) currentWorldRange;

        int maxWorldRange = Math.round(WeatherConfig.radarDefaultRange() * MAX_ZOOM);
        float maxScale = exactRadY / (float) maxWorldRange;

        g.fill(mapX, mapY, mapX + mapW, mapY + mapH, 0xCC000000);

        double px = mc.player != null ? mc.player.getX() : 0.0;
        double pz = mc.player != null ? mc.player.getZ() : 0.0;
        double centerX = px + panX;
        double centerZ = pz + panY;

        int scanRadX = (int) (radX * MARGIN);
        int scanRadY = (int) (radY * MARGIN);

        boolean timeElapsed = (gameTime - lastScan >= UPDATE_INTERVAL);
        boolean configChanged = cacheMode != mode || cacheRadX != radX || cacheRadY != radY;

        if (radarTex == null || timeElapsed || configChanged) {
            cachePanX = panX;
            cachePanY = panY;
            cacheRadX = radX;
            cacheRadY = radY;
            cacheScanRadX = scanRadX;
            cacheScanRadY = scanRadY;
            cacheMode = mode;
            cacheScale = maxScale;

            if (timeElapsed || lastScan == -1L) {
                lastScan = gameTime;
            }

            rescanToTexture(mc, scanRadX, scanRadY, maxScale, centerX, centerZ, px, pz, gameTime, mode);
        }

        if (radarTex != null && texCols > 0 && texRows > 0) {
            float factor = currentScale / cacheScale;
            double offsetX = (cachePanX - panX) * currentScale;
            double offsetY = (cachePanY - panY) * currentScale;

            int drawX0 = (int) Math.floor(cx - cacheScanRadX * factor + offsetX);
            int drawY0 = (int) Math.floor(cy - cacheScanRadY * factor + offsetY);
            int drawW = Math.max(1, (int) Math.ceil((texCols * STEP) * factor));
            int drawH = Math.max(1, (int) Math.ceil((texRows * STEP) * factor));

            g.blit(
                    RenderPipelines.GUI_TEXTURED,
                    RADAR_TEX_ID,
                    drawX0,
                    drawY0,
                    0.0f,
                    0.0f,
                    drawW,
                    drawH,
                    drawW,
                    drawH
            );
        }

        if (showWarnings) {
            drawWarnings(g, cx, cy, radX, radY, currentScale, centerX, centerZ, gameTime);
        }
    }

    private void rescanToTexture(Minecraft mc, int radX, int radY, float scale, double centerX, double centerZ, double playerX, double playerZ, long now, RadarMode mode) {
        int cols = (2 * radX) / STEP + 1;
        int rows = (2 * radY) / STEP + 1;

        if (radarTex == null || texCols != cols || texRows != rows) {
            if (radarTex != null) {
                radarTex.close();
            }
            texCols = cols;
            texRows = rows;
            radarTex = new DynamicTexture(() -> "CaveRadarSweepTex", cols, rows, false);
            mc.getTextureManager().register(RADAR_TEX_ID, radarTex);
        }

        NativeImage pixels = radarTex.getPixels();
        if (pixels == null) return;

        float invScale = 1.0f / scale;

        for (int j = 0; j < rows; j++) {
            int sy = -radY + j * STEP;
            double wz = centerZ + sy * invScale;
            for (int i = 0; i < cols; i++) {
                int sx = -radX + i * STEP;
                double wx = centerX + sx * invScale;
                int color = RadarField.sampleColor(mode, playerX, playerZ, wx, wz, now);
                pixels.setPixel(i, j, (color >>> 24) >= 8 ? color : 0x00000000);
            }
        }

        radarTex.upload();
    }

    private void drawWarnings(GuiGraphics g, int cx, int cy, int radX, int radY,
                              float scale, double centerX, double centerZ, long now) {

        drawCycloneWarnings(g, cx, cy, radX, radY, scale, centerX, centerZ, now);
        int maxRad = Math.max(radX, radY);

        for (RadarWarnings.WarnPoly wp : RadarWarnings.get(ClientWeatherState.cells(), ClientWeatherState.tornadoes, ClientWeatherState.windDir, now)) {
            double[] wxs = wp.xs();
            double[] wzs = wp.zs();

            if (wxs[1] == wxs[2] && wzs[1] == wzs[2] && wxs[0] == wxs[3] && wzs[0] == wzs[3]) {
                float sx0 = (float) ((wxs[0] - centerX) * scale);
                float sy0 = (float) ((wzs[0] - centerZ) * scale);
                float sx1 = (float) ((wxs[1] - centerX) * scale);
                float sy1 = (float) ((wzs[1] - centerZ) * scale);
                float[] c = RadarWarnings.clip(sx0, sy0, sx1, sy1, -maxRad, maxRad);
                if (c != null) {
                    drawLine(g, cx + c[0], cy + c[1], cx + c[2], cy + c[3], 2.0f, wp.argb());
                }
                continue;
            }

            float[] sx = new float[4];
            float[] sy = new float[4];

            for (int k = 0; k < 4; ++k) {
                sx[k] = (float) ((wxs[k] - centerX) * scale);
                sy[k] = (float) ((wzs[k] - centerZ) * scale);
            }

            for (int k = 0; k < 4; ++k) {
                int n = (k + 1) % 4;
                float[] c = RadarWarnings.clip(sx[k], sy[k], sx[n], sy[n], -maxRad, maxRad);
                if (c != null) {
                    drawLine(g, cx + c[0], cy + c[1], cx + c[2], cy + c[3], 2.0f, wp.argb());
                }
            }
        }
    }

    private void drawCycloneWarnings(GuiGraphics g, int cx, int cy, int radX, int radY,
                                     float scale, double px, double pz, long now) {

        List<CycloneSnapshot> cyclones = ClientWeatherState.cyclones();
        if (cyclones.isEmpty()) return;

        int maxRad = Math.max(radX, radY);

        for (CycloneWarnings.Cell cell : CycloneWarnings.cells(cyclones, now)) {
            float sx0 = (float) ((cell.x0() - px) * scale);
            float sz0 = (float) ((cell.z0() - pz) * scale);
            float sx1 = (float) ((cell.x1() - px) * scale);
            float sz1 = (float) ((cell.z1() - pz) * scale);

            float cx0 = Math.max(sx0, -maxRad);
            float cz0 = Math.max(sz0, -maxRad);
            float cx1 = Math.min(sx1, maxRad);
            float cz1 = Math.min(sz1, maxRad);

            if (cx0 < cx1 && cz0 < cz1) {
                int x0 = Math.round(cx + cx0);
                int y0 = Math.round(cy + cz0);
                int x1 = Math.round(cx + cx1);
                int y1 = Math.round(cy + cz1);
                g.fill(x0, y0, x1, y1, (cell.argb() & 0xFFFFFF) | 0x38000000);
            }

            int edges = cell.strongEdges();
            if (edges > 0) {
                float[][] edgeLines = {
                        {sx0, sz0, sx0, sz1, 1},
                        {sx1, sz0, sx1, sz1, 2},
                        {sx0, sz0, sx1, sz0, 4},
                        {sx0, sz1, sx1, sz1, 8}
                };

                for (float[] edge : edgeLines) {
                    if ((edges & (int) edge[4]) != 0) {
                        float[] c = RadarWarnings.clip(edge[0], edge[1], edge[2], edge[3], -maxRad, maxRad);
                        if (c != null) {
                            drawLine(g, cx + c[0], cy + c[1], cx + c[2], cy + c[3], 2.0f, cell.argb());
                        }
                    }
                }
            }
        }
    }

    private static void drawLine(GuiGraphics g, float x0, float y0, float x1, float y1, float thickness, int color) {
        int ix0 = Math.round(x0);
        int iy0 = Math.round(y0);
        int ix1 = Math.round(x1);
        int iy1 = Math.round(y1);

        if (iy0 == iy1) {
            g.fill(Math.min(ix0, ix1), iy0, Math.max(ix0, ix1) + 1, iy0 + 1, color);
            return;
        }
        if (ix0 == ix1) {
            g.fill(ix0, Math.min(iy0, iy1), ix0 + 1, Math.max(iy0, iy1) + 1, color);
            return;
        }

        int dx = Math.abs(ix1 - ix0);
        int dy = Math.abs(iy1 - iy0);
        int sx = ix0 < ix1 ? 1 : -1;
        int sy = iy0 < iy1 ? 1 : -1;
        int err = dx - dy;

        int runY = iy0;
        int runMinX = ix0;
        int runMaxX = ix0;

        while (true) {
            if (iy0 == runY) {
                if (ix0 < runMinX) runMinX = ix0;
                if (ix0 > runMaxX) runMaxX = ix0;
            } else {
                g.fill(runMinX, runY, runMaxX + 1, runY + 1, color);
                runY = iy0;
                runMinX = ix0;
                runMaxX = ix0;
            }
            if (ix0 == ix1 && iy0 == iy1) {
                g.fill(runMinX, runY, runMaxX + 1, runY + 1, color);
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; ix0 += sx; }
            if (e2 < dx)  { err += dx; iy0 += sy; }
        }
    }
}