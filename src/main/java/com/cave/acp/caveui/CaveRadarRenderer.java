package com.cave.acp.caveui;

import com.weatherflux.client.radar.RadarMode;
import com.weatherflux.client.radar.RadarField;
import com.weatherflux.client.radar.RadarWarnings;
import com.weatherflux.client.radar.CycloneWarnings;
import com.weatherflux.client.ClientWeatherState;
import com.weatherflux.config.WeatherConfig;
import com.weatherflux.network.CycloneSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.Level;

import java.util.List;

public final class CaveRadarRenderer {

    private static final int STEP = 1;
    private static final float MARGIN = 1.5f;
    private static final long UPDATE_INTERVAL = 300L;
    private static final float MAX_ZOOM = 16.0f;

    private int[] cache;
    private int cacheRows;
    private long lastScan = -1L;

    private float cacheScale = -1f;

    private float zoom = 1.0f;
    double panX = 0.0;
    double panY = 0.0;

    private double cachePanX = 0;
    private double cachePanY = 0;
    private int cacheRadX = 0;
    private int cacheRadY = 0;
    private RadarMode cacheMode = null;

    public long getLastScan() {
        return lastScan;
    }

    public void setZoom(float zoom) {
        this.zoom = Math.min(zoom, MAX_ZOOM);
    }

    public void setPan(double panX, double panY) { this.panX = panX; this.panY = panY; }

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

        if (cache == null || timeElapsed || configChanged) {
            cachePanX = panX;
            cachePanY = panY;
            cacheRadX = radX;
            cacheRadY = radY;
            cacheMode = mode;
            cacheScale = maxScale;

            if (timeElapsed || lastScan == -1L) {
                lastScan = gameTime;
            }

            rescan(scanRadX, scanRadY, maxScale, centerX, centerZ, gameTime, mode);
        }

        float factor = currentScale / cacheScale;
        double offsetX = (cachePanX - panX) * currentScale;
        double offsetY = (cachePanY - panY) * currentScale;

        int rows = cacheRows;

        for (int sx = -scanRadX; sx < scanRadX; sx += STEP) {
            for (int sy = -scanRadY; sy < scanRadY; sy += STEP) {
                int i = (sx + scanRadX) / STEP;
                int j = (sy + scanRadY) / STEP;
                int color = cache[i * rows + j];

                if ((color >>> 24) >= 8) {
                    double x0 = cx + sx * factor + offsetX;
                    double y0 = cy + sy * factor + offsetY;
                    double x1 = cx + (sx + STEP) * factor + offsetX;
                    double y1 = cy + (sy + STEP) * factor + offsetY;

                    int ix0 = (int) Math.floor(x0);
                    int iy0 = (int) Math.floor(y0);
                    int ix1 = (int) Math.ceil(x1);
                    int iy1 = (int) Math.ceil(y1);

                    if (ix1 >= mapX && ix0 <= mapX + mapW &&
                            iy1 >= mapY && iy0 <= mapY + mapH) {

                        int drawX0 = Math.max(mapX, ix0);
                        int drawY0 = Math.max(mapY, iy0);
                        int drawX1 = Math.min(mapX + mapW, ix1);
                        int drawY1 = Math.min(mapY + mapH, iy1);

                        if (drawX1 > drawX0 && drawY1 > drawY0) {
                            g.fill(drawX0, drawY0, drawX1, drawY1, color);
                        }
                    }
                }
            }
        }

        if (showWarnings) {
            drawWarnings(g, cx, cy, radX, radY, currentScale, centerX, centerZ, gameTime);
        }
    }

    private void rescan(int radX, int radY, float scale, double px, double pz, long now, RadarMode mode) {
        int cols = 2 * radX / STEP + 2;
        int rows = 2 * radY / STEP + 2;
        cacheRows = rows;

        if (cache == null || cache.length != cols * rows) {
            cache = new int[cols * rows];
        }

        float invScale = 1.0f / scale;

        for (int sx = -radX; sx < radX; sx += STEP) {
            for (int sy = -radY; sy < radY; sy += STEP) {
                double wx = px + sx * invScale;
                double wz = pz + sy * invScale;
                int i = (sx + radX) / STEP;
                int j = (sy + radY) / STEP;
                cache[i * rows + j] = RadarField.sampleColor(mode, px, pz, wx, wz, now);
            }
        }
    }

    private void drawWarnings(GuiGraphics g, int cx, int cy, int radX, int radY,
                              float scale, double centerX, double centerZ, long now) {

        drawCycloneWarnings(g, cx, cy, radX, radY, scale, centerX, centerZ, now);
        int maxRad = Math.max(radX, radY);

        for (RadarWarnings.WarnPoly wp : RadarWarnings.get(ClientWeatherState.cells(), ClientWeatherState.tornadoes, ClientWeatherState.windDir, now)) {
            float[] sx = new float[4];
            float[] sy = new float[4];

            for (int k = 0; k < 4; ++k) {
                sx[k] = (float) ((wp.xs()[k] - centerX) * scale);
                sy[k] = (float) ((wp.zs()[k] - centerZ) * scale);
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
                float[][] clippedBox = { {cx0, cz0}, {cx1, cz0}, {cx1, cz1}, {cx0, cz1} };
                fillPoly(g, clippedBox, cx, cy, cell.argb() & 0xFFFFFF | 0x38000000);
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

    private static void fillPoly(GuiGraphics g, float[][] poly, float ox, float oy, int argb) {
        var mc = Minecraft.getInstance();
        var vc = mc.renderBuffers().bufferSource().getBuffer(net.minecraft.client.renderer.RenderType.gui());
        var m = g.pose().last().pose();

        int a = argb >>> 24 & 255;
        int r = argb >> 16 & 255;
        int gr = argb >> 8 & 255;
        int b = argb & 255;

        float[] xs = poly[0];
        float[] ys = poly[1];
        int n = xs.length;
        float area2 = 0.0f;

        for (int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            area2 += xs[i] * ys[j] - xs[j] * ys[i];
        }

        boolean flip = area2 > 0.0f;

        for (int i = 1; i + 1 < n; ++i) {
            int ib = flip ? i + 1 : i;
            int ic = flip ? i : i + 1;
            vc.addVertex(m, ox + xs[0], oy + ys[0], 0.0f).setColor(r, gr, b, a);
            vc.addVertex(m, ox + xs[ib], oy + ys[ib], 0.0f).setColor(r, gr, b, a);
            vc.addVertex(m, ox + xs[ic], oy + ys[ic], 0.0f).setColor(r, gr, b, a);
            vc.addVertex(m, ox + xs[ic], oy + ys[ic], 0.0f).setColor(r, gr, b, a);
        }
    }

    private void drawLine(GuiGraphics g, float x0, float y0, float x1, float y1, float thick, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1.0e-4f) return;

        int t = Math.max(1, Math.round(thick));
        g.pose().pushPose();
        g.pose().translate(x0, y0, 0.0f);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        g.fill(0, -t / 2, Math.round(len), t / 2 + 1, color);
        g.pose().popPose();
    }
}